import { initializeApp, type FirebaseApp, type FirebaseOptions } from "firebase/app";
import { getAuth, type Auth } from "firebase/auth";
import { getFirestore, type Firestore } from "firebase/firestore";

export const DEFAULT_PROJECT_ID = "gen-lang-client-0491992153";
export const DEFAULT_DATABASE_ID =
  "ai-studio-android-imachat-8124eef1-3768-4ffa-906e-6b52ec438267";

export const ICE_SERVERS: RTCIceServer[] = [
  { urls: "stun:stun.l.google.com:19302" },
  { urls: "stun:stun1.l.google.com:19302" },
  { urls: "stun:stun2.l.google.com:19302" },
  { urls: "stun:stun3.l.google.com:19302" },
  { urls: "stun:stun.cloudflare.com:3478" },
];

export const QR_AUTH_ENDPOINT =
  (import.meta.env.VITE_QR_AUTH_ENDPOINT as string | undefined)?.trim() || "";

export interface FirebaseBundle {
  app: FirebaseApp;
  auth: Auth;
  db: Firestore;
  databaseId: string;
}

let cachedBundle: FirebaseBundle | null = null;

function readEnvOptions(): FirebaseOptions | null {
  const apiKey = (import.meta.env.VITE_FIREBASE_API_KEY as string | undefined)?.trim();
  if (!apiKey) return null;
  return {
    apiKey,
    authDomain:
      (import.meta.env.VITE_FIREBASE_AUTH_DOMAIN as string | undefined)?.trim() ||
      `${DEFAULT_PROJECT_ID}.firebaseapp.com`,
    projectId:
      (import.meta.env.VITE_FIREBASE_PROJECT_ID as string | undefined)?.trim() ||
      DEFAULT_PROJECT_ID,
    storageBucket:
      (import.meta.env.VITE_FIREBASE_STORAGE_BUCKET as string | undefined)?.trim() ||
      `${DEFAULT_PROJECT_ID}.firebasestorage.app`,
    messagingSenderId:
      (import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID as string | undefined)?.trim() ||
      "140458221589",
    appId: (import.meta.env.VITE_FIREBASE_APP_ID as string | undefined)?.trim() || undefined,
  };
}

async function fetchHostingOptions(): Promise<FirebaseOptions | null> {
  try {
    const res = await fetch("/__/firebase/init.json", { cache: "no-store" });
    if (!res.ok) return null;
    const json = (await res.json()) as FirebaseOptions;
    if (!json || typeof json.apiKey !== "string" || !json.apiKey) return null;
    return json;
  } catch {
    return null;
  }
}

export async function initializeFirebaseBundle(): Promise<FirebaseBundle> {
  if (cachedBundle) return cachedBundle;

  const options = readEnvOptions() || (await fetchHostingOptions());
  if (!options) {
    throw new Error("FIREBASE_CONFIG_MISSING");
  }

  const databaseId =
    (import.meta.env.VITE_FIRESTORE_DATABASE_ID as string | undefined)?.trim() ||
    DEFAULT_DATABASE_ID;

  const app = initializeApp(options);
  const auth = getAuth(app);
  const db = getFirestore(app, databaseId);

  cachedBundle = { app, auth, db, databaseId };
  return cachedBundle;
}
