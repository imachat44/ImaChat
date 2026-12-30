/// <reference types="vite/client" />

interface PublicFirebaseConfig {
  apiKey?: string;
  authDomain?: string;
  projectId?: string;
  storageBucket?: string;
  messagingSenderId?: string;
  appId?: string;
}

declare const __IMACHAT_PUBLIC_FIREBASE_CONFIG__: PublicFirebaseConfig | null;
