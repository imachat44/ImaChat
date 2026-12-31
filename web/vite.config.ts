import fs from "node:fs";
import path from "node:path";
import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

interface GoogleServicesJson {
  project_info?: {
    project_id?: string;
    project_number?: string;
    storage_bucket?: string;
  };
  client?: Array<{
    api_key?: Array<{ current_key?: string }>;
  }>;
}

function loadPublicFirebaseConfigFromRepo(): Record<string, string> | null {
  try {
    const gsPath = path.resolve(__dirname, "../app/google-services.json");
    if (!fs.existsSync(gsPath)) return null;
    const raw = fs.readFileSync(gsPath, "utf8");
    const parsed = JSON.parse(raw) as GoogleServicesJson;
    const projectId = parsed.project_info?.project_id?.trim();
    const apiKey = parsed.client?.find((c) => c.api_key?.[0]?.current_key)?.api_key?.[0]?.current_key?.trim();
    if (!projectId || !apiKey) return null;
    return {
      apiKey,
      projectId,
      authDomain: `${projectId}.firebaseapp.com`,
      storageBucket: parsed.project_info?.storage_bucket?.trim() || `${projectId}.firebasestorage.app`,
      messagingSenderId: parsed.project_info?.project_number?.trim() || "",
      appId: "1:140458221589:web:735d64296e1eaedb592e1c",
    };
  } catch {
    return null;
  }
}

export default defineConfig({
  base: "./",
  plugins: [react()],
  define: {
    __IMACHAT_PUBLIC_FIREBASE_CONFIG__: JSON.stringify(loadPublicFirebaseConfigFromRepo()),
  },
  server: {
    port: 5173,
    host: true,
  },
  build: {
    outDir: "dist",
    sourcemap: false,
    rollupOptions: {
      output: {
        manualChunks: {
          firebase: ["firebase/app", "firebase/auth", "firebase/firestore"],
          react: ["react", "react-dom"],
        },
      },
    },
  },
});
