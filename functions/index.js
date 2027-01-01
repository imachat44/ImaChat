"use strict";

const { onRequest } = require("firebase-functions/v2/https");
const admin = require("firebase-admin");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

const DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-imachat-8124eef1-3768-4ffa-906e-6b52ec438267";

const ALLOWED_ORIGINS = (process.env.ALLOWED_ORIGINS || "")
  .split(",")
  .map((o) => o.trim())
  .filter(Boolean);

if (!admin.apps.length) {
  admin.initializeApp();
}

const db = getFirestore(DATABASE_ID);

function setCors(req, res) {
  const origin = req.headers.origin || "";
  if (
    origin &&
    (ALLOWED_ORIGINS.length === 0 || ALLOWED_ORIGINS.includes(origin))
  ) {
    res.set("Access-Control-Allow-Origin", origin);
    res.set("Vary", "Origin");
  }
  res.set("Access-Control-Allow-Methods", "POST, OPTIONS");
  res.set("Access-Control-Allow-Headers", "Content-Type");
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

        tx.update(ref, {
          status: "COMPLETED",
          updatedAt: FieldValue.serverTimestamp(),
        });

        const deviceRef = db
          .collection("users")
          .doc(data.approvedByUid)
          .collection("linked_devices")
          .doc(data.deviceId);
        const deviceSnap = await tx.get(deviceRef);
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

const { onSchedule } = require("firebase-functions/v2/scheduler");
const SEVEN_DAYS_MS = 7 * 24 * 60 * 60 * 1000;

async function deleteCollectionDocs(colRef, batchSize = 200) {
  while (true) {
    const snap = await colRef.limit(batchSize).get();
    if (snap.empty) break;
    const batch = db.batch();
    for (const docSnap of snap.docs) {
      batch.delete(docSnap.ref);
    }
    await batch.commit();
    if (snap.size < batchSize) break;
  }
}

async function purgeSingleDeletedAccount(targetUid) {
  const userRef = db.collection("users").doc(targetUid);

  // 1. Delete user subcollections recursively + user doc + public profile
  const userSubcols = [
    "settings",
    "blocked_users",
    "channel_subscriptions",
    "saved_posts",
    "linked_devices",
  ];
  for (const sub of userSubcols) {
    await deleteCollectionDocs(userRef.collection(sub)).catch(() => {});
  }
  await userRef.delete().catch(() => {});
  await db.collection("public_profiles").doc(targetUid).delete().catch(() => {});

  // 2. Delete username reservation docs matching this uid
  const usernamesSnap = await db
    .collection("usernames")
    .where("uid", "==", targetUid)
    .get()
    .catch(() => null);
  if (usernamesSnap && !usernamesSnap.empty) {
    const batch = db.batch();
    usernamesSnap.docs.forEach((d) => batch.delete(d.ref));
    await batch.commit().catch(() => {});
  }

  // 3. Delete posts + likes/comments subcollections
  const postsSnap = await db
    .collection("posts")
    .where("authorUid", "==", targetUid)
    .get()
    .catch(() => null);
  if (postsSnap) {
    for (const postDoc of postsSnap.docs) {
      await deleteCollectionDocs(postDoc.ref.collection("likes")).catch(() => {});
      await deleteCollectionDocs(postDoc.ref.collection("comments")).catch(() => {});
      await postDoc.ref.delete().catch(() => {});
    }
  }

  // 4. Delete statuses + views/likes/comments subcollections
  const statusesSnap = await db
    .collection("statuses")
    .where("authorUid", "==", targetUid)
    .get()
    .catch(() => null);
  if (statusesSnap) {
    for (const statusDoc of statusesSnap.docs) {
      await deleteCollectionDocs(statusDoc.ref.collection("views")).catch(() => {});
      await deleteCollectionDocs(statusDoc.ref.collection("likes")).catch(() => {});
      await deleteCollectionDocs(statusDoc.ref.collection("comments")).catch(() => {});
      await statusDoc.ref.delete().catch(() => {});
    }
  }

  // 5. Delete follows and follow_requests involving this uid
  for (const field of ["followerUid", "targetUid"]) {
    const snap = await db
      .collection("follows")
      .where(field, "==", targetUid)
      .get()
      .catch(() => null);
    if (snap && !snap.empty) {
      const batch = db.batch();
      snap.docs.forEach((d) => batch.delete(d.ref));
      await batch.commit().catch(() => {});
    }
  }
  for (const field of ["fromUid", "toUid"]) {
    const snap = await db
      .collection("follow_requests")
      .where(field, "==", targetUid)
      .get()
      .catch(() => null);
    if (snap && !snap.empty) {
      const batch = db.batch();
      snap.docs.forEach((d) => batch.delete(d.ref));
      await batch.commit().catch(() => {});
    }
  }

  // 6. Delete notifications involving this uid
  for (const field of ["recipientUid", "actorUid"]) {
    const snap = await db
      .collection("notifications")
      .where(field, "==", targetUid)
      .get()
      .catch(() => null);
    if (snap && !snap.empty) {
      const batch = db.batch();
      snap.docs.forEach((d) => batch.delete(d.ref));
      await batch.commit().catch(() => {});
    }
  }

  // 7. Remove uid from chat memberships and admin lists
  const chatsSnap = await db
    .collection("chats")
    .where("memberUids", "array-contains", targetUid)
    .get()
    .catch(() => null);
  if (chatsSnap) {
    for (const chatDoc of chatsSnap.docs) {
      const data = chatDoc.data() || {};
      const memberUids = Array.isArray(data.memberUids)
        ? data.memberUids.filter((u) => u !== targetUid)
        : [];
      const adminUids = Array.isArray(data.adminUids)
        ? data.adminUids.filter((u) => u !== targetUid)
        : [];
      const leftMemberUids = Array.isArray(data.leftMemberUids)
        ? data.leftMemberUids.filter((u) => u !== targetUid)
        : [];
      const nextAdmins =
        adminUids.length > 0 ? adminUids : memberUids.slice(0, 1);
      await chatDoc.ref
        .update({
          memberUids,
          leftMemberUids,
          adminUids: nextAdmins,
          updatedAt: FieldValue.serverTimestamp(),
        })
        .catch(() => {});
    }
  }

  // 8. Delete Firebase Auth user account (ignore if already removed)
  await admin
    .auth()
    .deleteUser(targetUid)
    .catch((err) => {
      if (err && err.code !== "auth/user-not-found") {
        console.error("Auth delete failed for", targetUid, err.message);
      }
    });

  // 9. Mark moderation record as purged
  await db
    .collection("user_moderation")
    .doc(targetUid)
    .set(
      {
        purged: true,
        purgedAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    );
}

/**
 * Automatically purges all accounts deleted by @imachat once 7 days have passed.
 */
exports.purgeDeletedAccounts = onSchedule(
  {
    schedule: "every 24 hours",
    region: "europe-west1",
    timeZone: "Europe/Istanbul",
  },
  async () => {
    const nowMs = Date.now();
    const deletedSnap = await db
      .collection("user_moderation")
      .where("status", "==", "DELETED")
      .get();

    let purgedCount = 0;
    for (const docSnap of deletedSnap.docs) {
      const data = docSnap.data() || {};
      if (data.purged === true) continue;
      const purgeAfterMs =
        data.purgeAfter && typeof data.purgeAfter.toMillis === "function"
          ? data.purgeAfter.toMillis()
          : data.updatedAt && typeof data.updatedAt.toMillis === "function"
            ? data.updatedAt.toMillis() + SEVEN_DAYS_MS
            : 0;
      if (purgeAfterMs > 0 && purgeAfterMs <= nowMs) {
        try {
          await purgeSingleDeletedAccount(docSnap.id);
          purgedCount += 1;
        } catch (err) {
          console.error("purgeSingleDeletedAccount failed:", docSnap.id, err && err.message);
        }
      }
    }
    console.log(`purgeDeletedAccounts completed. Purged: ${purgedCount}`);
  }
);

