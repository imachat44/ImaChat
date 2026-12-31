"use strict";

const { onRequest } = require("firebase-functions/v2/https");
const admin = require("firebase-admin");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

const DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-imachat-8124eef1-3768-4ffa-906e-6b52ec438267";

const ALLOWED_ORIGINS = Array.from(
  new Set([
    "https://imachat44.github.io",
    ...(process.env.ALLOWED_ORIGINS || "")
      .split(",")
      .map((o) => o.trim())
      .filter(Boolean),
  ])
);

if (!admin.apps.length) {
  admin.initializeApp();
}

const db = getFirestore(DATABASE_ID);

function setCors(req, res) {
  const origin = req.headers.origin || "";
  if (origin && ALLOWED_ORIGINS.includes(origin)) {
    res.set("Access-Control-Allow-Origin", origin);
    res.set("Vary", "Origin");
  }
  res.set("Access-Control-Allow-Methods", "POST, OPTIONS");
  res.set(
    "Access-Control-Allow-Headers",
    "Content-Type, Authorization, X-Firebase-AppCheck"
  );
  res.set("Access-Control-Max-Age", "3600");
}

function isValidSessionId(val) {
  return (
    typeof val === "string" &&
    val.length >= 20 &&
    val.length <= 64 &&
    /^[a-zA-Z0-9_-]+$/.test(val)
  );
}

function isValidPairingCode(val) {
  return typeof val === "string" && /^[A-Z2-9]{8}$/.test(val);
}

/**
 * Exchanges a phone-approved web_link_sessions document for a genuine
 * Firebase Custom Auth Token (single-use, strictly expiring).
 *
 * POST { sessionId, pairingCode } -> { customToken, uid, deviceId }
 */
exports.exchangeWebLinkToken = onRequest(
  { region: "europe-west1", maxInstances: 10 },
  async (req, res) => {
    setCors(req, res);
    if (req.method === "OPTIONS") {
      res.status(204).send("");
      return;
    }
    if (req.method !== "POST") {
      res.status(405).json({ error: "METHOD_NOT_ALLOWED" });
      return;
    }

    const sessionId = req.body && req.body.sessionId;
    const pairingCode = req.body && req.body.pairingCode;

    if (!isValidSessionId(sessionId) || !isValidPairingCode(pairingCode)) {
      res.status(400).json({ error: "INVALID_REQUEST" });
      return;
    }

    try {
      const ref = db.collection("web_link_sessions").doc(sessionId);
      const outcome = await db.runTransaction(async (tx) => {
        const snap = await tx.get(ref);
        if (!snap.exists) {
          return { status: 404, error: "SESSION_NOT_FOUND" };
        }
        const data = snap.data() || {};
        if (data.pairingCode !== pairingCode) {
          return { status: 403, error: "PAIRING_CODE_MISMATCH" };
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
          return { status: 410, error: "SESSION_EXPIRED" };
        }
        if (data.status !== "APPROVED" || !data.approvedByUid) {
          return { status: 409, error: "SESSION_NOT_APPROVED" };
        }

        const deviceRef = db
          .collection("users")
          .doc(data.approvedByUid)
          .collection("linked_devices")
          .doc(data.deviceId);
        // Firestore transactions require all reads to finish before any writes.
        const deviceSnap = await tx.get(deviceRef);

        tx.update(ref, {
          status: "COMPLETED",
          updatedAt: FieldValue.serverTimestamp(),
        });

        const deviceData = {
          deviceId: data.deviceId,
          uid: data.approvedByUid,
          deviceName: String(data.deviceName || "Web Tarayıcı").slice(0, 80),
          browser: String(data.browser || "Tarayıcı").slice(0, 60),
          os: String(data.os || "Bilinmiyor").slice(0, 60),
          platform: ["WEB", "DESKTOP", "TABLET", "MOBILE_WEB"].includes(
            data.platform
          )
            ? data.platform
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

        return {
          status: 200,
          uid: data.approvedByUid,
          deviceId: data.deviceId,
        };
      });

      if (outcome.status !== 200) {
        res.status(outcome.status).json({ error: outcome.error });
        return;
      }

      const customToken = await admin.auth().createCustomToken(outcome.uid, {
        linkedDeviceId: outcome.deviceId,
      });

      res.status(200).json({
        customToken,
        uid: outcome.uid,
        deviceId: outcome.deviceId,
      });
    } catch (err) {
      console.error("exchangeWebLinkToken failed:", err && err.message);
      res.status(500).json({ error: "INTERNAL_ERROR" });
    }
  }
);


// ---------------------------------------------------------------------------
// v2.4.0: Silinen / kapatılan hesapları 7 gün sonra tamamen temizle
// Cloud Scheduler ile günde bir kez tetiklenmeli (veya onSchedule)
// ---------------------------------------------------------------------------
const { onSchedule } = require("firebase-functions/v2/scheduler");

exports.purgeExpiredClosedAccounts = onSchedule(
  {
    schedule: "every 24 hours",
    timeZone: "Europe/Istanbul",
    region: "us-central1",
  },
  async () => {
    const now = Date.now();
    const graceMs = 7 * 24 * 60 * 60 * 1000;
    const usersRef = db.collection("users");
    // accountClosed / closedAt / scheduledDeletionAt alanlarına göre tara
    const snap = await usersRef
      .where("accountClosed", "==", true)
      .limit(200)
      .get();

    let purged = 0;
    for (const doc of snap.docs) {
      const data = doc.data() || {};
      const closedAt =
        (data.scheduledDeletionAt && data.scheduledDeletionAt.toMillis
          ? data.scheduledDeletionAt.toMillis()
          : null) ||
        (data.closedAt && data.closedAt.toMillis ? data.closedAt.toMillis() : null) ||
        (typeof data.closedAtMs === "number" ? data.closedAtMs : null);
      if (!closedAt) continue;
      const deadline =
        data.scheduledDeletionAt && data.scheduledDeletionAt.toMillis
          ? data.scheduledDeletionAt.toMillis()
          : closedAt + graceMs;
      if (now < deadline) continue;

      const uid = doc.id;
      try {
        // Auth kullanıcısını sil
        await admin.auth().deleteUser(uid).catch((e) => {
          console.warn("auth deleteUser", uid, e.message);
        });
        // Firestore kullanıcı belgesi ve alt koleksiyonlar (basit temizlik)
        await doc.ref.delete();
        // usernames mapping
        if (data.username) {
          await db
            .collection("usernames")
            .doc(String(data.username).toLowerCase())
            .delete()
            .catch(() => {});
        }
        // moderation kaydı
        await db
          .collection("user_moderation")
          .doc(uid)
          .set(
            {
              status: "DELETED",
              purgedAt: FieldValue.serverTimestamp(),
              reason: "grace_period_expired_7d",
            },
            { merge: true }
          )
          .catch(() => {});
        purged += 1;
      } catch (err) {
        console.error("purge user failed", uid, err && err.message);
      }
    }
    console.log("purgeExpiredClosedAccounts done, purged=", purged);
    return null;
  }
);
