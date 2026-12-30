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
import { QR_AUTH_ENDPOINT } from "../firebase";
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

export async function resolveEmailForUsername(
  db: Firestore,
  rawUsername: string
): Promise<string | null> {
  const cleaned = rawUsername.trim().replace(/^@/, "").trim();
  const candidates = Array.from(
    new Set([
      normalizeUsername(cleaned),
      cleaned.toLowerCase(),
      cleaned,
    ])
  ).filter((c) => c.length >= 3 && c.length <= 60);

  for (const key of candidates) {
    const snap = await getDoc(doc(db, "usernames", key));
    if (snap.exists()) {
      const email = snap.data().email;
      if (typeof email === "string" && email.includes("@")) {
        return email.trim();
      }
    }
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
      throw new Error("Bu kullanıcı adına ait bir hesap bulunamadı.");
    }
    resolvedEmail = found;
  }

  const cred = await signInWithEmailAndPassword(auth, resolvedEmail, password);
  await registerCurrentWebDevice(db, cred.user.uid, linkMethod, sessionId);
  await updatePresence(db, cred.user.uid, true);
}

export async function signInWithGoogle(
  auth: Auth,
  db: Firestore
): Promise<boolean> {
  const provider = new GoogleAuthProvider();
  provider.setCustomParameters({ prompt: "select_account" });
  try {
    const cred = await signInWithPopup(auth, provider);
    await registerCurrentWebDevice(db, cred.user.uid, "PASSWORD").catch(() => {});
    await updatePresence(db, cred.user.uid, true).catch(() => {});
    return true;
  } catch (err) {
    const code = err instanceof Error ? err.message : "";
    if (code.includes("popup-blocked") || code.includes("operation-not-supported-in-this-environment")) {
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
      await registerCurrentWebDevice(db, cred.user.uid, "PASSWORD").catch(() => {});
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
  const payload: Record<string, unknown> = {
    deviceId,
    uid,
    deviceName: info.deviceName,
    browser: info.browser,
    os: info.os,
    platform: info.platform,
    linkMethod,
    revoked: false,
    createdAt: serverTimestamp(),
    lastActiveAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  if (sessionId) payload.sessionId = sessionId;
  await setDoc(doc(db, "users", uid, "linked_devices", deviceId), payload);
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

  await setDoc(doc(db, "web_link_sessions", sessionId), {
    sessionId,
    pairingCode,
    deviceName: info.deviceName,
    browser: info.browser,
    os: info.os,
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
    deviceName: info.deviceName,
    browser: info.browser,
    os: info.os,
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
  onChange: (session: WebLinkSession | null) => void
): Unsubscribe {
  return onSnapshot(doc(db, "web_link_sessions", sessionId), (snap) => {
    if (!snap.exists()) {
      onChange(null);
      return;
    }
    onChange(snap.data() as WebLinkSession);
  });
}

export type TokenExchangeResult =
  | { ok: true; uid: string }
  | { ok: false; reason: "NOT_CONFIGURED" | "FAILED"; message: string };

export async function tryCompleteQrSignIn(
  auth: Auth,
  sessionId: string,
  pairingCode: string
): Promise<TokenExchangeResult> {
  const endpoint = QR_AUTH_ENDPOINT;
  if (!endpoint) {
    return {
      ok: false,
      reason: "NOT_CONFIGURED",
      message:
        "Telefon onayladı! Şifresiz QR oturum açma sunucu uç noktası (VITE_QR_AUTH_ENDPOINT) henüz ayarlanmadığı için bu oturumu kullanıcı adı/şifrenizle tamamlayabilirsiniz.",
    };
  }

  try {
    const res = await fetch(endpoint, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ sessionId, pairingCode }),
    });
    if (res.status === 503) {
      return {
        ok: false,
        reason: "NOT_CONFIGURED",
        message:
          "Telefon onayladı! Token servisi henüz yapılandırılmadığı için şifrenizle devam edebilirsiniz.",
      };
    }
    if (!res.ok) {
      return {
        ok: false,
        reason: "FAILED",
        message: "QR oturum doğrulaması tamamlanamadı. Lütfen şifreyle giriş yapın.",
      };
    }
    const data = (await res.json()) as { customToken?: string; uid?: string };
    if (!data.customToken) {
      return { ok: false, reason: "FAILED", message: "Geçersiz sunucu yanıtı." };
    }
    const cred = await signInWithCustomToken(auth, data.customToken);
    return { ok: true, uid: cred.user.uid };
  } catch {
    return {
      ok: false,
      reason: "NOT_CONFIGURED",
      message:
        "Telefon onayladı! Şifresiz token servisine ulaşılamadığından şifrenizle giriş yaparak devam edebilirsiniz.",
    };
  }
}

export function mapAuthError(err: unknown): string {
  const message = err instanceof Error ? err.message : "";
  if (message.includes("invalid-credential") || message.includes("wrong-password")) {
    return "E-posta/kullanıcı adı veya şifre hatalı.";
  }
  if (message.includes("user-not-found")) {
    return "Bu bilgilere sahip bir hesap bulunamadı.";
  }
  if (message.includes("too-many-requests")) {
    return "Çok fazla deneme yaptınız. Lütfen biraz bekleyin.";
  }
  if (message.includes("unauthorized-domain")) {
    return `Bu alan adı (${window.location.hostname}) Firebase Yetkili Alan Adları listesinde değil. Firebase Console → Authentication → Settings → Authorized domains bölümüne ekleyin.`;
  }
  if (message.includes("popup-closed-by-user")) {
    return "Google giriş penceresi kapatıldı.";
  }
  if (message.includes("operation-not-allowed")) {
    return "Bu giriş yöntemi Firebase Authentication ayarlarında henüz etkin değil.";
  }
  if (message.includes("network-request-failed")) {
    return "İnternet bağlantısı hatası.";
  }
  return message || "Giriş yapılırken bir hata oluştu.";
}
