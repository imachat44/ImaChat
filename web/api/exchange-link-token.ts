import type { IncomingMessage, ServerResponse } from "node:http";
import { initializeApp, cert, getApps } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getFirestore, FieldValue } from "firebase-admin/firestore";

const DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-imachat-8124eef1-3768-4ffa-906e-6b52ec438267";

const ALLOWED_ORIGINS = (process.env.ALLOWED_ORIGINS || "")
  .split(",")
  .map((o) => o.trim())
  .filter(Boolean);

function initAdmin() {
  if (getApps().length > 0) return true;
  const raw = process.env.FIREBASE_SERVICE_ACCOUNT_JSON;
  if (!raw) return false;
  const parsed = JSON.parse(raw);
  initializeApp({ credential: cert(parsed) });
  return true;
}

function sendJson(res: ServerResponse, code: number, body: Record<string, unknown>) {
  res.statusCode = code;
  res.setHeader("Content-Type", "application/json; charset=utf-8");
  res.end(JSON.stringify(body));
}

function readJsonBody(req: IncomingMessage): Promise<Record<string, unknown>> {
  return new Promise((resolve, reject) => {
    const chunks: Buffer[] = [];
    let size = 0;
    req.on("data", (chunk: Buffer) => {
      size += chunk.length;
      if (size > 8192) {
        reject(new Error("BODY_TOO_LARGE"));
        return;
      }
      chunks.push(chunk);
    });
    req.on("end", () => {
      try {
        const text = Buffer.concat(chunks).toString("utf8");
        resolve(text ? JSON.parse(text) : {});
      } catch (e) {
        reject(e);
      }
    });
    req.on("error", reject);
  });
}

export default async function handler(req: IncomingMessage, res: ServerResponse) {
  const origin = String(req.headers.origin || "");
  if (
    origin &&
    (ALLOWED_ORIGINS.length === 0 || ALLOWED_ORIGINS.includes(origin))
  ) {
    res.setHeader("Access-Control-Allow-Origin", origin);
    res.setHeader("Vary", "Origin");
  }
  res.setHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
  res.setHeader("Access-Control-Allow-Headers", "Content-Type");

  if (req.method === "OPTIONS") {
    res.statusCode = 204;
    res.end();
    return;
  }
  if (req.method !== "POST") {
    sendJson(res, 405, { error: "METHOD_NOT_ALLOWED" });
    return;
  }

  let ready = false;
  try {
    ready = initAdmin();
  } catch {
    sendJson(res, 500, { error: "SERVER_MISCONFIGURED" });
    return;
  }
  if (!ready) {
    sendJson(res, 503, { error: "TOKEN_EXCHANGE_NOT_CONFIGURED" });
    return;
  }

  let body: Record<string, unknown>;
  try {
    body = await readJsonBody(req);
  } catch {
    sendJson(res, 400, { error: "INVALID_JSON" });
    return;
  }

  const sessionId = typeof body.sessionId === "string" ? body.sessionId : "";
  const pairingCode = typeof body.pairingCode === "string" ? body.pairingCode : "";

  if (
    sessionId.length < 20 ||
    sessionId.length > 64 ||
    !/^[a-zA-Z0-9_-]+$/.test(sessionId) ||
    !/^[A-Z2-9]{8}$/.test(pairingCode)
  ) {
    sendJson(res, 400, { error: "INVALID_REQUEST" });
    return;
  }

  try {
    const db = getFirestore(DATABASE_ID);
    const ref = db.collection("web_link_sessions").doc(sessionId);

    const outcome = await db.runTransaction(async (tx) => {
      const snap = await tx.get(ref);
      if (!snap.exists) return { status: 404, error: "SESSION_NOT_FOUND" as const };
      const data = snap.data() || {};
      if (data.pairingCode !== pairingCode) {
        return { status: 403, error: "PAIRING_CODE_MISMATCH" as const };
      }
      const expiresMs =
        data.expiresAt && typeof data.expiresAt.toMillis === "function"
          ? data.expiresAt.toMillis()
          : 0;
      if (!expiresMs || expiresMs <= Date.now()) {
        tx.update(ref, {
          status: "EXPIRED",
          updatedAt: FieldValue.serverTimestamp(),
        });
        return { status: 410, error: "SESSION_EXPIRED" as const };
      }
      if (data.status !== "APPROVED" || typeof data.approvedByUid !== "string" || !data.approvedByUid) {
        return { status: 409, error: "SESSION_NOT_APPROVED" as const };
      }

      tx.update(ref, {
        status: "COMPLETED",
        updatedAt: FieldValue.serverTimestamp(),
      });

      const deviceId = String(data.deviceId || `web_${sessionId.slice(0, 12)}`);
      const deviceRef = db
        .collection("users")
        .doc(data.approvedByUid)
        .collection("linked_devices")
        .doc(deviceId);
      tx.set(
        deviceRef,
        {
          deviceId,
          uid: data.approvedByUid,
          deviceName: String(data.deviceName || "Web Tarayıcı").slice(0, 80),
          browser: String(data.browser || "Tarayıcı").slice(0, 60),
          os: String(data.os || "Bilinmiyor").slice(0, 60),
          platform: ["WEB", "DESKTOP", "TABLET", "MOBILE_WEB"].includes(String(data.platform))
            ? String(data.platform)
            : "WEB",
          linkMethod: "QR",
          sessionId,
          revoked: false,
          createdAt: FieldValue.serverTimestamp(),
          lastActiveAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
      const deviceSnap = await tx.get(deviceRef);
      const deviceData: Record<string, unknown> = {
        deviceId,
        uid: data.approvedByUid,
        deviceName: String(data.deviceName || "Web Tarayıcı").slice(0, 80),
        browser: String(data.browser || "Tarayıcı").slice(0, 60),
        os: String(data.os || "Bilinmiyor").slice(0, 60),
        platform: ["WEB", "DESKTOP", "TABLET", "MOBILE_WEB"].includes(String(data.platform))
          ? String(data.platform)
          : "WEB",
        linkMethod: "QR",
        sessionId,
        revoked: false,
        lastActiveAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      };
      if (!deviceSnap.exists) {
        deviceData.createdAt = FieldValue.serverTimestamp();
      }
      tx.set(deviceRef, deviceData, { merge: true });

      return { status: 200, uid: data.approvedByUid, deviceId };
    });

    if (outcome.status !== 200) {
      sendJson(res, outcome.status, { error: outcome.error });
      return;
    }

    const customToken = await getAuth().createCustomToken(outcome.uid, {
      linkedDeviceId: outcome.deviceId,
    });
    sendJson(res, 200, {
      customToken,
      uid: outcome.uid,
      deviceId: outcome.deviceId,
    });
  } catch (err) {
    console.error("exchange-link-token error:", err instanceof Error ? err.message : "unknown");
    sendJson(res, 500, { error: "INTERNAL_ERROR" });
  }
}
