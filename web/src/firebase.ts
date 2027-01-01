import { getApp, getApps, initializeApp, type FirebaseApp, type FirebaseOptions } from "firebase/app";
import { getAuth, type Auth } from "firebase/auth";
import { getFirestore, type Firestore } from "firebase/firestore";

export const DEFAULT_PROJECT_ID = "gen-lang-client-0491992153";
export const DEFAULT_DATABASE_ID =
  "ai-studio-android-imachat-8124eef1-3768-4ffa-906e-6b52ec438267";

const CUSTOM_CONFIG_STORAGE_KEY = "imachat_web_custom_firebase_config";

export const ICE_SERVERS: RTCIceServer[] = [
  { urls: "stun:stun.l.google.com:19302" },
  { urls: "stun:stun1.l.google.com:19302" },
  { urls: "stun:stun2.l.google.com:19302" },
  { urls: "stun:stun3.l.google.com:19302" },
  { urls: "stun:stun.cloudflare.com:3478" },
];

export const QR_AUTH_ENDPOINT =
  (import.meta.env.VITE_QR_AUTH_ENDPOINT as string | undefined)?.trim() || "";

export function getDefaultQrAuthEndpoint(projectId = DEFAULT_PROJECT_ID): string {
  return `https://europe-west1-${projectId}.cloudfunctions.net/exchangeWebLinkToken`;
}

export interface FirebaseBundle {
  app: FirebaseApp;
  auth: Auth;
  db: Firestore;
  databaseId: string;
  projectId: string;
}

let cachedBundle: FirebaseBundle | null = null;
let pendingBundlePromise: Promise<FirebaseBundle> | null = null;

function sanitizeOptions(raw: Partial<FirebaseOptions> | null | undefined): FirebaseOptions | null {
  const apiKey = typeof raw?.apiKey === "string" ? raw.apiKey.trim() : "";
  if (!apiKey) return null;
  const projectId =
    (typeof raw?.projectId === "string" ? raw.projectId.trim() : "") || DEFAULT_PROJECT_ID;
  const out: FirebaseOptions = {
    apiKey,
    authDomain:
      (typeof raw?.authDomain === "string" ? raw.authDomain.trim() : "") ||
      `${projectId}.firebaseapp.com`,
    projectId,
    storageBucket:
      (typeof raw?.storageBucket === "string" ? raw.storageBucket.trim() : "") ||
      `${projectId}.firebasestorage.app`,
  };
  const senderId =
    (typeof raw?.messagingSenderId === "string" ? raw.messagingSenderId.trim() : "") ||
    "140458221589";
  if (senderId) out.messagingSenderId = senderId;
  if (typeof raw?.appId === "string" && raw.appId.trim()) out.appId = raw.appId.trim();
  return out;
}

function readEnvOptions(): FirebaseOptions | null {
  return sanitizeOptions({
    apiKey: import.meta.env.VITE_FIREBASE_API_KEY as string | undefined,
    authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN as string | undefined,
    projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID as string | undefined,
    storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET as string | undefined,
    messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID as string | undefined,
    appId: import.meta.env.VITE_FIREBASE_APP_ID as string | undefined,
  });
}

function readBuildTimeOptions(): FirebaseOptions | null {
  if (typeof __IMACHAT_PUBLIC_FIREBASE_CONFIG__ === "undefined") return null;
  return sanitizeOptions(__IMACHAT_PUBLIC_FIREBASE_CONFIG__);
}

function readSavedCustomOptions(): FirebaseOptions | null {
  try {
    const raw = localStorage.getItem(CUSTOM_CONFIG_STORAGE_KEY);
    if (!raw) return null;
    return sanitizeOptions(JSON.parse(raw) as Partial<FirebaseOptions>);
  } catch {
    return null;
  }
}

export function hasSavedCustomFirebaseOptions(): boolean {
  try {
    return Boolean(localStorage.getItem(CUSTOM_CONFIG_STORAGE_KEY));
  } catch {
    return false;
  }
}

export function resetCustomFirebaseOptions() {
  try {
    localStorage.removeItem(CUSTOM_CONFIG_STORAGE_KEY);
  } catch {
    // ignore storage errors
  }
  cachedBundle = null;
  pendingBundlePromise = null;
}

export function saveCustomFirebaseOptions(apiKey: string, projectId: string, authDomain?: string) {
  const cleanKey = apiKey.trim();
  const cleanProj = projectId.trim() || DEFAULT_PROJECT_ID;
  const payload: FirebaseOptions = {
    apiKey: cleanKey,
    projectId: cleanProj,
    authDomain: authDomain?.trim() || `${cleanProj}.firebaseapp.com`,
    storageBucket: `${cleanProj}.firebasestorage.app`,
    messagingSenderId: "140458221589",
  };
  localStorage.setItem(CUSTOM_CONFIG_STORAGE_KEY, JSON.stringify(payload));
  cachedBundle = null;
  pendingBundlePromise = null;
}

async function fetchHostingOptions(): Promise<FirebaseOptions | null> {
  try {
    const res = await fetch("/__/firebase/init.json", { cache: "no-store" });
    if (!res.ok) return null;
    const json = (await res.json()) as Partial<FirebaseOptions>;
    return sanitizeOptions(json);
  } catch {
    return null;
  }
}

export async function initializeFirebaseBundle(): Promise<FirebaseBundle> {
  if (cachedBundle) return cachedBundle;
  if (pendingBundlePromise) return pendingBundlePromise;

  pendingBundlePromise = (async () => {
    const options =
      readEnvOptions() ||
      readSavedCustomOptions() ||
      readBuildTimeOptions() ||
      (await fetchHostingOptions());
    if (!options) {
      throw new Error("FIREBASE_CONFIG_MISSING");
    }

    const databaseId =
      (import.meta.env.VITE_FIRESTORE_DATABASE_ID as string | undefined)?.trim() ||
      DEFAULT_DATABASE_ID;

    const app = getApps().length > 0 ? getApp() : initializeApp(options);
    const auth = getAuth(app);
    const db = getFirestore(app, databaseId);

    const resolvedProjectId = options.projectId || DEFAULT_PROJECT_ID;
    const bundle: FirebaseBundle = { app, auth, db, databaseId, projectId: resolvedProjectId };
    cachedBundle = bundle;
    return bundle;
  })();

  try {
    return await pendingBundlePromise;
  } catch (err) {
    pendingBundlePromise = null;
    throw err;
  }
}
