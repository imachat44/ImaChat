import {
  getRedirectResult,
  GoogleAuthProvider,
  signInWithCustomToken,
  signInWithEmailAndPassword,
  signInWithPopup,
  signInWithRedirect,
  signOut,
  type Auth,
} from "firebase/auth";
import {
  doc,
  getDoc,
  onSnapshot,
  serverTimestamp,
  setDoc,
  Timestamp,
  updateDoc,
  type Firestore,
  type Unsubscribe,
} from "firebase/firestore";
import { getDefaultQrAuthEndpoint, QR_AUTH_ENDPOINT } from "../firebase";
import type { LinkedDevice, WebLinkSession } from "../types";
import {
  detectClientDevice,
  generatePairingCode,
  generateSessionId,
  getOrCreateDeviceId,
} from "../utils/media";

function normalizeUsername(raw: string): string {
  return raw.trim().replace(/^@/, "").trim().toLowerCase().replace(/\u0307/g, "");
}

function extractErrorCode(err: unknown): string {
  if (err && typeof err === "object" && "code" in err && typeof (err as { code?: unknown }).code === "string") {
    return (err as { code: string }).code;
  }
  return "";
}

export async function resolveEmailForUsername(
  db: Firestore,
  rawUsername: string
): Promise<string | null> {
  const cleaned = rawUsername.trim().replace(/^@/, "").trim();
  const candidates = Array.from(
    new Set([
      normalizeUsername(cleaned),
      cleaned.toLocaleLowerCase("tr-TR").replace(/\u0307/g, ""),
      cleaned.toLowerCase(),
      cleaned,
    ])
  ).filter((c) => c.length >= 3 && c.length <= 60 && /^[\p{L}\p{M}\p{N}_.]+$/u.test(c) && !/^__.*__$/.test(c));

  if (candidates.length === 0) return null;

  let lastError: unknown = null;
  let anySucceeded = false;

  for (const key of candidates) {
    try {
      const snap = await getDoc(doc(db, "usernames", key));
      anySucceeded = true;
      if (snap.exists()) {
        const email = snap.data().email;
        if (typeof email === "string" && email.includes("@")) {
          return email.trim();
        }
      }
    } catch (err) {
      lastError = err;
    }
  }

  if (!anySucceeded && lastError) {
    throw lastError;
  }
  return null;
}

export async function signInWithIdentifier(
  auth: Auth,
  db: Firestore,
  identifier: string,
  password: string,
  linkMethod: "PASSWORD" | "QR" | "PAIRING_CODE" = "PASSWORD",
  sessionId?: string
): Promise<void> {
  const trimmed = identifier.trim();
  if (!trimmed || !password) {
    throw new Error("Lütfen e-posta/kullanıcı adı ve şifrenizi girin.");
  }

  let resolvedEmail = trimmed;
  if (trimmed.startsWith("@") || !trimmed.includes("@")) {
    const found = await resolveEmailForUsername(db, trimmed);
    if (!found) {
      throw new Error("Bu kullanıcı adına ait bir hesap bulunamadı. E-posta adresinizle giriş yapmayı deneyebilirsiniz.");
    }
    resolvedEmail = found;
  } else {
    resolvedEmail = trimmed.replace(/\s+/g, "");
  }

  const cred = await signInWithEmailAndPassword(auth, resolvedEmail, password);
  await registerCurrentWebDevice(db, cred.user.uid, linkMethod, sessionId).catch(() => {});
  await updatePresence(db, cred.user.uid, true).catch(() => {});
}

const PENDING_QR_SESSION_KEY = "imachat_pending_qr_session_id";

export async function signInWithGoogle(
  auth: Auth,
  db: Firestore,
  linkMethod: "PASSWORD" | "QR" | "PAIRING_CODE" = "PASSWORD",
  sessionId?: string
): Promise<boolean> {
  const provider = new GoogleAuthProvider();
  provider.setCustomParameters({ prompt: "select_account" });
  try {
    const cred = await signInWithPopup(auth, provider);
    await registerCurrentWebDevice(db, cred.user.uid, linkMethod, sessionId).catch(() => {});
    await updatePresence(db, cred.user.uid, true).catch(() => {});
    return true;
  } catch (err) {
    const code = extractErrorCode(err);
    const msg = err instanceof Error ? err.message : "";
    const combined = `${code} ${msg}`;
    if (
      combined.includes("popup-blocked") ||
      combined.includes("operation-not-supported-in-this-environment")
    ) {
      if (linkMethod === "QR" && sessionId) {
        try {
          sessionStorage.setItem(PENDING_QR_SESSION_KEY, sessionId);
        } catch {
          // ignore storage errors
        }
      }
      await signInWithRedirect(auth, provider);
      return false;
    }
    throw err;
  }
}

export async function completePendingGoogleRedirect(
  auth: Auth,
  db: Firestore
): Promise<void> {
  try {
    const cred = await getRedirectResult(auth);
    if (cred?.user?.uid) {
      let pendingSid: string | undefined;
      try {
        const stored = sessionStorage.getItem(PENDING_QR_SESSION_KEY);
        if (stored) {
          pendingSid = stored;
          sessionStorage.removeItem(PENDING_QR_SESSION_KEY);
        }
      } catch {
        // ignore storage errors
      }
      await registerCurrentWebDevice(
        db,
        cred.user.uid,
        pendingSid ? "QR" : "PASSWORD",
        pendingSid
      ).catch(() => {});
      await updatePresence(db, cred.user.uid, true).catch(() => {});
    }
  } catch {
    // Ignore stale redirect errors on normal page load
  }
}

export async function registerCurrentWebDevice(
  db: Firestore,
  uid: string,
  linkMethod: "PASSWORD" | "QR" | "PAIRING_CODE" = "PASSWORD",
  sessionId?: string
): Promise<string> {
  const deviceId = getOrCreateDeviceId();
  const info = detectClientDevice();
  const deviceRef = doc(db, "users", uid, "linked_devices", deviceId);
  const deviceName = (info.deviceName || "Web Tarayıcı").slice(0, 80);
  const browser = (info.browser || "Tarayıcı").slice(0, 60);
  const os = (info.os || "Web").slice(0, 60);

  // Try updateDoc first so immutable createdAt is never overwritten if the doc already exists.
  const updatePayload: Record<string, unknown> = {
    deviceName,
    browser,
    os,
    platform: info.platform,
    linkMethod,
    revoked: false,
    lastActiveAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  if (sessionId) updatePayload.sessionId = sessionId.slice(0, 64);

  try {
    await updateDoc(deviceRef, updatePayload);
    return deviceId;
  } catch (err) {
    const code = extractErrorCode(err);
    const msg = err instanceof Error ? err.message : "";
    if (!code.includes("not-found") && !msg.includes("No document to update")) {
      throw err;
    }
  }

  const createPayload: Record<string, unknown> = {
    deviceId,
    uid,
    deviceName,
    browser,
    os,
    platform: info.platform,
    linkMethod,
    revoked: false,
    createdAt: serverTimestamp(),
    lastActiveAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  if (sessionId) createPayload.sessionId = sessionId.slice(0, 64);
  await setDoc(deviceRef, createPayload);
  return deviceId;
}

export async function heartbeatWebDevice(db: Firestore, uid: string): Promise<void> {
  const deviceId = getOrCreateDeviceId();
  await updateDoc(doc(db, "users", uid, "linked_devices", deviceId), {
    lastActiveAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  }).catch(() => {});
}

export function observeOwnDeviceRevocation(
  db: Firestore,
  uid: string,
  onRevoked: () => void
): Unsubscribe {
  const deviceId = getOrCreateDeviceId();
  let initialized = false;
  return onSnapshot(
    doc(db, "users", uid, "linked_devices", deviceId),
    (snap) => {
      if (!snap.exists()) {
        if (initialized) onRevoked();
        return;
      }
      initialized = true;
      const data = snap.data() as LinkedDevice;
      if (data.revoked) {
        onRevoked();
      }
    },
    () => {}
  );
}

export async function updatePresence(
  db: Firestore,
  uid: string,
  onlineNow: boolean
): Promise<void> {
  const update = {
    onlineNow,
    lastSeen: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  await Promise.allSettled([
    updateDoc(doc(db, "users", uid), update),
    updateDoc(doc(db, "public_profiles", uid), update),
  ]);
}

export async function signOutWeb(auth: Auth, db: Firestore): Promise<void> {
  const uid = auth.currentUser?.uid;
  if (uid) {
    await updatePresence(db, uid, false);
    const deviceId = getOrCreateDeviceId();
    await updateDoc(doc(db, "users", uid, "linked_devices", deviceId), {
      revoked: true,
      updatedAt: serverTimestamp(),
    }).catch(() => {});
  }
  await signOut(auth);
}

export async function createWebLinkSession(db: Firestore): Promise<WebLinkSession> {
  const sessionId = generateSessionId();
  const pairingCode = generatePairingCode();
  const deviceId = getOrCreateDeviceId();
  const info = detectClientDevice();
  const expiresAtDate = new Date(Date.now() + 5 * 60 * 1000);
  const deviceName = (info.deviceName || "Web Tarayıcı").slice(0, 80);
  const browser = (info.browser || "Tarayıcı").slice(0, 60);
  const os = (info.os || "Web").slice(0, 60);

  await setDoc(doc(db, "web_link_sessions", sessionId), {
    sessionId,
    pairingCode,
    deviceName,
    browser,
    os,
    platform: info.platform,
    status: "PENDING",
    approvedByUid: "",
    deviceId,
    createdAt: serverTimestamp(),
    expiresAt: Timestamp.fromDate(expiresAtDate),
    updatedAt: serverTimestamp(),
  });

  return {
    sessionId,
    pairingCode,
    deviceName,
    browser,
    os,
    platform: info.platform,
    status: "PENDING",
    approvedByUid: "",
    deviceId,
    expiresAt: Timestamp.fromDate(expiresAtDate),
  };
}

export function observeWebLinkSession(
  db: Firestore,
  sessionId: string,
  onChange: (session: WebLinkSession | null) => void,
  onError?: (err: Error) => void
): Unsubscribe {
  return onSnapshot(
    doc(db, "web_link_sessions", sessionId),
    (snap) => {
      if (!snap.exists()) {
        onChange(null);
        return;
      }
      onChange(snap.data() as WebLinkSession);
    },
    (err) => {
      if (onError) onError(err);
    }
  );
}

export type TokenExchangeResult =
  | { ok: true; uid: string }
  | { ok: false; reason: "NOT_CONFIGURED" | "FAILED"; message: string };

function resolveQrAuthEndpoints(projectId?: string): string[] {
  const endpoints: string[] = [];
  if (QR_AUTH_ENDPOINT) {
    endpoints.push(QR_AUTH_ENDPOINT);
  }
  const host = typeof window !== "undefined" ? window.location.hostname.toLowerCase() : "";
  const isStaticGhPages = host.endsWith("github.io");
  if (!isStaticGhPages && !endpoints.includes("/api/exchange-link-token")) {
    endpoints.push("/api/exchange-link-token");
  }
  const cloudFnUrl = getDefaultQrAuthEndpoint(projectId);
  if (cloudFnUrl && !endpoints.includes(cloudFnUrl)) {
    endpoints.push(cloudFnUrl);
  }
  return endpoints;
}

export async function tryCompleteQrSignIn(
  auth: Auth,
  sessionId: string,
  pairingCode: string,
  projectId?: string
): Promise<TokenExchangeResult> {
  const endpoints = resolveQrAuthEndpoints(projectId);
  if (endpoints.length === 0) {
    return {
      ok: false,
      reason: "NOT_CONFIGURED",
      message:
        "Onay alındı. İlk bağlantıyı güvenli şekilde tamamlamak için Google veya şifrenizle bir kez giriş yapın.",
    };
  }

  let sawConfigMissing = false;
  let sawRealFailure = false;
  for (const endpoint of endpoints) {
    try {
      const controller = new AbortController();
      const timeoutId = window.setTimeout(() => controller.abort(), 8000);
      const res = await fetch(endpoint, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ sessionId, pairingCode }),
        signal: controller.signal,
      }).finally(() => window.clearTimeout(timeoutId));

      if (res.status === 404 || res.status === 405 || res.status === 503) {
        sawConfigMissing = true;
        continue;
      }
      if (!res.ok) {
        sawRealFailure = true;
        continue;
      }
      const contentType = res.headers.get("content-type") || "";
      if (!contentType.includes("application/json")) {
        sawConfigMissing = true;
        continue;
      }
      const data = (await res.json()) as { customToken?: string; uid?: string };
      if (!data.customToken) {
        sawRealFailure = true;
        continue;
      }
      const cred = await signInWithCustomToken(auth, data.customToken);
      return { ok: true, uid: cred.user.uid };
    } catch {
      sawConfigMissing = true;
    }
  }

  if (sawRealFailure && !sawConfigMissing) {
    return {
      ok: false,
      reason: "FAILED",
      message:
        "Onay süresi doldu veya oturum doğrulanamadı. Lütfen Google ya da şifrenizle giriş yapın.",
    };
  }

  return {
    ok: false,
    reason: "NOT_CONFIGURED",
    message:
      "Onay alındı. Bu tarayıcıyı hesabınıza bağlamak için Google veya şifrenizle bir kez doğrulayın.",
  };
}

export function mapAuthError(err: unknown): string {
  const code = extractErrorCode(err);
  const message = err instanceof Error ? err.message : "";
  const combined = `${code} ${message}`;

  if (
    combined.includes("invalid-credential") ||
    combined.includes("wrong-password") ||
    combined.includes("invalid-login-credentials")
  ) {
    return "E-posta/kullanıcı adı veya şifre hatalı.";
  }
  if (combined.includes("invalid-email")) {
    return "Geçersiz e-posta adresi biçimi.";
  }
  if (combined.includes("user-not-found")) {
    return "Bu bilgilere sahip bir hesap bulunamadı.";
  }
  if (combined.includes("user-disabled")) {
    return "Bu hesap devre dışı bırakılmış.";
  }
  if (combined.includes("too-many-requests")) {
    return "Çok fazla deneme yaptınız. Lütfen biraz bekleyin.";
  }
  if (combined.includes("unauthorized-domain")) {
    return `Bu alan adı (${window.location.hostname}) web girişi için yetkilendirilmemiş. Firebase Authentication > Authorized domains listesine ekleyin.`;
  }
  if (combined.includes("popup-closed-by-user") || combined.includes("cancelled-popup-request")) {
    return "Google giriş penceresi kapatıldı.";
  }
  if (combined.includes("popup-blocked")) {
    return "Tarayıcı açılır pencereyi engelledi. Lütfen açılır pencerelere izin verip tekrar deneyin.";
  }
  if (combined.includes("operation-not-allowed") || combined.includes("configuration-not-found")) {
    return "Bu giriş yöntemi Firebase konsolunda henüz etkinleştirilmemiş.";
  }
  if (
    combined.includes("invalid-api-key") ||
    combined.includes("api-key-not-valid") ||
    combined.includes("requests-from-referer")
  ) {
    return "Web erişim anahtarı geçersiz veya bu alan adı için kısıtlanmış. Lütfen geçerli bir Web API anahtarı yapılandırın.";
  }
  if (combined.includes("network-request-failed") || combined.includes("unavailable")) {
    return "İnternet bağlantısı hatası. Bağlantınızı kontrol edip tekrar deneyin.";
  }
  if (combined.includes("permission-denied")) {
    return "Erişim reddedildi. Lütfen bilgilerinizi ve cihaz saatinizi kontrol edip tekrar deneyin.";
  }
  if (combined.includes("deadline-exceeded")) {
    return "Sunucu yanıt vermedi. Lütfen tekrar deneyin.";
  }
  if (!message || /firebase|firestore/i.test(message)) {
    return code
      ? `Giriş yapılırken bir hata oluştu (${code}).`
      : "Giriş yapılırken bir hata oluştu.";
  }
  return message;
}
