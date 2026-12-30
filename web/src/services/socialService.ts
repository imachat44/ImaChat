import {
  addDoc,
  collection,
  deleteDoc,
  doc,
  increment,
  onSnapshot,
  query,
  serverTimestamp,
  setDoc,
  Timestamp,
  updateDoc,
  where,
  writeBatch,
  type Firestore,
  type Unsubscribe,
} from "firebase/firestore";
import type {
  LinkedDevice,
  PublicProfile,
  StatusComment,
  StatusStory,
  UserSettings,
} from "../types";
import { timestampToMs } from "../utils/media";

export function observeDirectory(
  db: Firestore,
  onChange: (profiles: PublicProfile[]) => void
): Unsubscribe {
  const q = query(
    collection(db, "public_profiles"),
    where("accountFrozen", "==", false)
  );
  return onSnapshot(
    q,
    (snap) => {
      const list = snap.docs
        .map((d) => d.data() as PublicProfile)
        .filter((p) => p.uid && p.username)
        .sort((a, b) =>
          (a.displayName || a.username).localeCompare(b.displayName || b.username, "tr-TR")
        );
      onChange(list);
    },
    () => {}
  );
}

export function observeMyProfile(
  db: Firestore,
  uid: string,
  onChange: (profile: PublicProfile | null) => void
): Unsubscribe {
  return onSnapshot(
    doc(db, "public_profiles", uid),
    (snap) => {
      onChange(snap.exists() ? (snap.data() as PublicProfile) : null);
    },
    () => {}
  );
}

export function observeMySettings(
  db: Firestore,
  uid: string,
  onChange: (settings: UserSettings | null) => void
): Unsubscribe {
  return onSnapshot(
    doc(db, "users", uid, "settings", "preferences"),
    (snap) => {
      onChange(snap.exists() ? (snap.data() as UserSettings) : null);
    },
    () => {}
  );
}

export function observeFollowingIds(
  db: Firestore,
  uid: string,
  onChange: (ids: Set<string>) => void
): Unsubscribe {
  return onSnapshot(
    query(collection(db, "follows"), where("followerUid", "==", uid)),
    (snap) => {
      const ids = new Set<string>();
      for (const d of snap.docs) {
        const target = d.data().targetUid;
        if (typeof target === "string" && target) ids.add(target);
      }
      onChange(ids);
    },
    () => {}
  );
}

export async function toggleFollowUser(
  db: Firestore,
  me: PublicProfile,
  target: PublicProfile,
  isFollowing: boolean
): Promise<void> {
  const followRef = doc(db, "follows", `${me.uid}_${target.uid}`);
  const batch = writeBatch(db);
  if (isFollowing) {
    batch.delete(followRef);
    batch.update(doc(db, "public_profiles", me.uid), {
      followingCount: Math.max(0, (me.followingCount || 0) - 1),
      updatedAt: serverTimestamp(),
    });
    batch.update(doc(db, "public_profiles", target.uid), {
      followersCount: Math.max(0, (target.followersCount || 0) - 1),
      updatedAt: serverTimestamp(),
    });
  } else {
    batch.set(followRef, {
      followerUid: me.uid,
      targetUid: target.uid,
      followerUsername: (me.username || "kullanici").slice(0, 30),
      followerDisplayName: (me.displayName || me.username).slice(0, 60),
      followerPhotoUrl: (me.photoUrl || "").slice(0, 350000),
      targetUsername: (target.username || "kullanici").slice(0, 30),
      targetDisplayName: (target.displayName || target.username).slice(0, 60),
      targetPhotoUrl: (target.photoUrl || "").slice(0, 350000),
      targetPrivate: Boolean(target.privateAccount),
      createdAt: serverTimestamp(),
    });
    batch.update(doc(db, "public_profiles", me.uid), {
      followingCount: (me.followingCount || 0) + 1,
      updatedAt: serverTimestamp(),
    });
    batch.update(doc(db, "public_profiles", target.uid), {
      followersCount: (target.followersCount || 0) + 1,
      updatedAt: serverTimestamp(),
    });
  }
  await batch.commit();
}

export function observeStatuses(
  db: Firestore,
  uid: string,
  onChange: (stories: StatusStory[]) => void
): Unsubscribe {
  let publicStories: StatusStory[] = [];
  let audienceStories: StatusStory[] = [];
  let ownStories: StatusStory[] = [];

  const emit = () => {
    const now = Date.now();
    const map = new Map<string, StatusStory>();
    for (const s of [...publicStories, ...audienceStories, ...ownStories]) {
      const exp = timestampToMs(s.expiresAt);
      if (!exp || exp > now) map.set(s.id, s);
    }
    const merged = Array.from(map.values()).sort(
      (a, b) => timestampToMs(b.createdAt) - timestampToMs(a.createdAt)
    );
    onChange(merged);
  };

  const unsubPub = onSnapshot(
    query(collection(db, "statuses"), where("visibilityPublic", "==", true)),
    (snap) => {
      publicStories = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<StatusStory, "id">) }));
      emit();
    },
    () => {}
  );
  const unsubAud = onSnapshot(
    query(collection(db, "statuses"), where("audienceUids", "array-contains", uid)),
    (snap) => {
      audienceStories = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<StatusStory, "id">) }));
      emit();
    },
    () => {}
  );
  const unsubOwn = onSnapshot(
    query(collection(db, "statuses"), where("authorUid", "==", uid)),
    (snap) => {
      ownStories = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<StatusStory, "id">) }));
      emit();
    },
    () => {}
  );

  return () => {
    unsubPub();
    unsubAud();
    unsubOwn();
  };
}

export async function createStatusStory(
  db: Firestore,
  me: PublicProfile,
  opts: {
    statusType: "TEXT" | "IMAGE";
    textContent: string;
    mediaUrl?: string;
    backgroundColorHex?: string;
    textColorHex?: string;
    privacy?: "PUBLIC" | "FOLLOWERS" | "CLOSE_FRIENDS";
  }
): Promise<void> {
  const privacy = opts.privacy || "PUBLIC";
  const expiresAt = Timestamp.fromDate(new Date(Date.now() + 24 * 60 * 60 * 1000));
  const payload: Record<string, unknown> = {
    authorUid: me.uid,
    authorUsername: (me.username || "kullanici").slice(0, 30),
    authorDisplayName: (me.displayName || me.username).slice(0, 60),
    authorPhotoUrl: (me.photoUrl || "").slice(0, 350000),
    statusType: opts.statusType,
    textContent: (opts.textContent || "").trim().slice(0, 1000),
    backgroundColorHex: opts.backgroundColorHex || "#1E3A8A",
    textColorHex: opts.textColorHex || "#FFFFFF",
    privacy,
    visibilityPublic: privacy === "PUBLIC",
    audienceUids: [me.uid],
    viewsCount: 0,
    likesCount: 0,
    commentsCount: 0,
    durationSec: 15,
    allowShare: true,
    expiresAt,
    createdAt: serverTimestamp(),
  };
  if (opts.mediaUrl) payload.mediaUrl = opts.mediaUrl;
  await addDoc(collection(db, "statuses"), payload);
}

export async function markStatusViewed(
  db: Firestore,
  story: StatusStory,
  me: PublicProfile
): Promise<void> {
  if (story.authorUid === me.uid) return;
  const viewRef = doc(db, "statuses", story.id, "views", me.uid);
  await setDoc(viewRef, {
    viewerUid: me.uid,
    authorUid: story.authorUid,
    viewerUsername: (me.username || "kullanici").slice(0, 30),
    viewerDisplayName: (me.displayName || me.username).slice(0, 60),
    viewerPhotoUrl: (me.photoUrl || "").slice(0, 350000),
    viewedAt: serverTimestamp(),
  }).catch(() => {});
  await updateDoc(doc(db, "statuses", story.id), {
    viewsCount: increment(1),
  }).catch(() => {});
}

export async function toggleStatusLike(
  db: Firestore,
  story: StatusStory,
  me: PublicProfile,
  currentlyLiked: boolean
): Promise<void> {
  const likeRef = doc(db, "statuses", story.id, "likes", me.uid);
  if (currentlyLiked) {
    await deleteDoc(likeRef);
    await updateDoc(doc(db, "statuses", story.id), {
      likesCount: Math.max(0, (story.likesCount || 1) - 1),
    });
  } else {
    await setDoc(likeRef, {
      likerUid: me.uid,
      authorUid: story.authorUid,
      visibilityPublic: Boolean(story.visibilityPublic),
      likerUsername: (me.username || "kullanici").slice(0, 30),
      likerDisplayName: (me.displayName || me.username).slice(0, 60),
      createdAt: serverTimestamp(),
    });
    await updateDoc(doc(db, "statuses", story.id), {
      likesCount: (story.likesCount || 0) + 1,
    });
  }
}

export function observeStatusComments(
  db: Firestore,
  statusId: string,
  onChange: (comments: StatusComment[]) => void
): Unsubscribe {
  return onSnapshot(
    collection(db, "statuses", statusId, "comments"),
    (snap) => {
      const list = snap.docs
        .map((d) => ({ id: d.id, ...(d.data() as Omit<StatusComment, "id">) }))
        .sort((a, b) => timestampToMs(a.createdAt) - timestampToMs(b.createdAt));
      onChange(list);
    },
    () => {}
  );
}

export async function addStatusComment(
  db: Firestore,
  story: StatusStory,
  me: PublicProfile,
  text: string,
  reply?: {
    parentCommentId: string;
    replyToCommentId: string;
    replyToUsername: string;
  }
): Promise<void> {
  const clean = text.trim().slice(0, 500);
  if (!clean) return;
  const payload: Record<string, unknown> = {
    authorUid: story.authorUid,
    commenterUid: me.uid,
    visibilityPublic: Boolean(story.visibilityPublic),
    commenterUsername: (me.username || "kullanici").slice(0, 30),
    commenterDisplayName: (me.displayName || me.username).slice(0, 60),
    commenterPhotoUrl: (me.photoUrl || "").slice(0, 350000),
    text: clean,
    createdAt: serverTimestamp(),
  };
  if (reply?.parentCommentId) payload.parentCommentId = reply.parentCommentId.slice(0, 120);
  if (reply?.replyToCommentId) payload.replyToCommentId = reply.replyToCommentId.slice(0, 120);
  if (reply?.replyToUsername) payload.replyToUsername = reply.replyToUsername.slice(0, 30);
  await addDoc(collection(db, "statuses", story.id, "comments"), payload);
  await updateDoc(doc(db, "statuses", story.id), {
    commentsCount: (story.commentsCount || 0) + 1,
  });
}

export async function voteStatusPoll(
  db: Firestore,
  story: StatusStory,
  uid: string,
  optionIndex: number
): Promise<void> {
  const nextVotes = { ...(story.pollVotes || {}), [uid]: String(optionIndex) };
  await updateDoc(doc(db, "statuses", story.id), { pollVotes: nextVotes });
}

export async function updateMyProfile(
  db: Firestore,
  uid: string,
  fields: {
    displayName: string;
    bio: string;
    city: string;
    website: string;
    photoUrl?: string;
  }
): Promise<void> {
  const payload: Record<string, unknown> = {
    displayName: fields.displayName.trim().slice(0, 60),
    bio: fields.bio.trim().slice(0, 300),
    city: fields.city.trim().slice(0, 80),
    website: fields.website.trim().slice(0, 200),
    updatedAt: serverTimestamp(),
  };
  if (typeof fields.photoUrl === "string") {
    payload.photoUrl = fields.photoUrl.slice(0, 350000);
  }
  await Promise.all([
    updateDoc(doc(db, "users", uid), payload),
    updateDoc(doc(db, "public_profiles", uid), payload),
  ]);
}

export async function updateUserSettings(
  db: Firestore,
  uid: string,
  current: UserSettings | null,
  patch: Partial<UserSettings>
): Promise<void> {
  const ref = doc(db, "users", uid, "settings", "preferences");
  const merged = {
    uid,
    whoCanMessage: patch.whoCanMessage || current?.whoCanMessage || "EVERYONE",
    whoCanCall: patch.whoCanCall || current?.whoCanCall || "EVERYONE",
    lastSeenVisible: patch.lastSeenVisible ?? current?.lastSeenVisible ?? true,
    onlineStatusVisible: patch.onlineStatusVisible ?? current?.onlineStatusVisible ?? true,
    readReceiptsEnabled: patch.readReceiptsEnabled ?? current?.readReceiptsEnabled ?? true,
    statusPrivacyDefault: patch.statusPrivacyDefault || current?.statusPrivacyDefault || "PUBLIC",
    themeMode: patch.themeMode || current?.themeMode || "SYSTEM",
    fontScale: patch.fontScale || current?.fontScale || "MEDIUM",
    enterToSend: patch.enterToSend ?? current?.enterToSend ?? true,
    soundEnabled: patch.soundEnabled ?? current?.soundEnabled ?? true,
    updatedAt: serverTimestamp(),
  };
  await setDoc(ref, merged, { merge: true });

  if (patch.whoCanMessage || patch.whoCanCall) {
    const pubPatch: Record<string, unknown> = { updatedAt: serverTimestamp() };
    if (patch.whoCanMessage) pubPatch.whoCanMessage = patch.whoCanMessage;
    if (patch.whoCanCall) pubPatch.whoCanCall = patch.whoCanCall;
    await updateDoc(doc(db, "public_profiles", uid), pubPatch).catch(() => {});
  }
}

export function observeLinkedDevices(
  db: Firestore,
  uid: string,
  onChange: (devices: LinkedDevice[]) => void
): Unsubscribe {
  return onSnapshot(
    collection(db, "users", uid, "linked_devices"),
    (snap) => {
      const list = snap.docs
        .map((d) => d.data() as LinkedDevice)
        .filter((d) => !d.revoked)
        .sort(
          (a, b) =>
            (timestampToMs(b.lastActiveAt) || timestampToMs(b.updatedAt)) -
            (timestampToMs(a.lastActiveAt) || timestampToMs(a.updatedAt))
        );
      onChange(list);
    },
    () => {}
  );
}

export async function revokeLinkedDevice(
  db: Firestore,
  uid: string,
  device: LinkedDevice
): Promise<void> {
  await updateDoc(doc(db, "users", uid, "linked_devices", device.deviceId), {
    revoked: true,
    updatedAt: serverTimestamp(),
  });
  if (device.sessionId) {
    await updateDoc(doc(db, "web_link_sessions", device.sessionId), {
      status: "REVOKED",
      updatedAt: serverTimestamp(),
    }).catch(() => {});
  }
}
