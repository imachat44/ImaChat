import {
  addDoc,
  arrayUnion,
  collection,
  deleteDoc,
  doc,
  getDoc,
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
  BlockedUser,
  Channel,
  ChannelMessage,
  LinkedDevice,
  PostComment,
  ProfilePost,
  PublicProfile,
  StatusComment,
  StatusStory,
  StatusViewRecord,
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
    fontSizeSp?: number;
    textAlign?: "START" | "CENTER" | "END";
    textPosition?: "TOP" | "CENTER" | "BOTTOM";
    pollQuestion?: string;
    pollOptions?: string[];
    questionBoxPrompt?: string;
    durationSec?: number;
    privacy?: "PUBLIC" | "FOLLOWERS" | "CLOSE_FRIENDS";
  }
): Promise<void> {
  const privacy = opts.privacy || "PUBLIC";
  const expiresAt = Timestamp.fromDate(new Date(Date.now() + 24 * 60 * 60 * 1000));
  const durationSec = Math.max(3, Math.min(30, Math.round(opts.durationSec || 10)));
  const payload: Record<string, unknown> = {
    authorUid: me.uid,
    authorUsername: (me.username || "kullanici").slice(0, 30),
    authorDisplayName: (me.displayName || me.username).slice(0, 60),
    authorPhotoUrl: (me.photoUrl || "").slice(0, 350000),
    statusType: opts.statusType,
    textContent: (opts.textContent || "").trim().slice(0, 1000),
    backgroundColorHex: (opts.backgroundColorHex || "#1E3A8A").slice(0, 16),
    textColorHex: (opts.textColorHex || "#FFFFFF").slice(0, 16),
    fontSizeSp: Math.max(12, Math.min(48, Math.round(opts.fontSizeSp || 22))),
    textAlign: opts.textAlign || "CENTER",
    textPosition: opts.textPosition || "CENTER",
    privacy,
    visibilityPublic: privacy === "PUBLIC",
    audienceUids: [me.uid],
    viewsCount: 0,
    likesCount: 0,
    commentsCount: 0,
    durationSec,
    allowShare: true,
    expiresAt,
    createdAt: serverTimestamp(),
  };
  if (opts.mediaUrl) payload.mediaUrl = opts.mediaUrl.slice(0, 350000);
  if (opts.pollQuestion?.trim() && opts.pollOptions && opts.pollOptions.length >= 2) {
    payload.pollQuestion = opts.pollQuestion.trim().slice(0, 200);
    payload.pollOptions = opts.pollOptions
      .map((o) => o.trim().slice(0, 80))
      .filter(Boolean)
      .slice(0, 4);
    payload.pollVotes = {};
  }
  if (opts.questionBoxPrompt?.trim()) {
    payload.questionBoxPrompt = opts.questionBoxPrompt.trim().slice(0, 160);
  }
  await addDoc(collection(db, "statuses"), payload);
}

export async function deleteStatusStory(db: Firestore, statusId: string): Promise<void> {
  await deleteDoc(doc(db, "statuses", statusId));
}

export function observeStatusViews(
  db: Firestore,
  statusId: string,
  onChange: (views: StatusViewRecord[]) => void
): Unsubscribe {
  return onSnapshot(
    collection(db, "statuses", statusId, "views"),
    (snap) => {
      const list = snap.docs
        .map((d) => d.data() as StatusViewRecord)
        .sort((a, b) => timestampToMs(b.viewedAt) - timestampToMs(a.viewedAt));
      onChange(list);
    },
    () => {}
  );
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
    msgNotifications: patch.msgNotifications ?? current?.msgNotifications ?? true,
    groupNotifications: patch.groupNotifications ?? current?.groupNotifications ?? true,
    followRequestNotifications:
      patch.followRequestNotifications ?? current?.followRequestNotifications ?? true,
    newFollowerNotifications:
      patch.newFollowerNotifications ?? current?.newFollowerNotifications ?? true,
    statusNotifications: patch.statusNotifications ?? current?.statusNotifications ?? true,
    likeCommentNotifications:
      patch.likeCommentNotifications ?? current?.likeCommentNotifications ?? true,
    soundEnabled: patch.soundEnabled ?? current?.soundEnabled ?? true,
    vibrateEnabled: patch.vibrateEnabled ?? current?.vibrateEnabled ?? true,
    themeMode: patch.themeMode || current?.themeMode || "SYSTEM",
    chatWallpaper: (patch.chatWallpaper ?? current?.chatWallpaper ?? "default").slice(0, 64),
    fontScale: patch.fontScale || current?.fontScale || "MEDIUM",
    enterToSend: patch.enterToSend ?? current?.enterToSend ?? true,
    autoDownloadMedia: patch.autoDownloadMedia ?? current?.autoDownloadMedia ?? true,
    chatBackupEnabled: patch.chatBackupEnabled ?? current?.chatBackupEnabled ?? false,
    hideChannelsTab: patch.hideChannelsTab ?? current?.hideChannelsTab ?? false,
    callNotifications: patch.callNotifications ?? current?.callNotifications ?? true,
    callSpeakerDefault: patch.callSpeakerDefault ?? current?.callSpeakerDefault ?? false,
    callNoiseSuppression: patch.callNoiseSuppression ?? current?.callNoiseSuppression ?? true,
    callVibrate: patch.callVibrate ?? current?.callVibrate ?? true,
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

export async function updateAccountPrivacy(
  db: Firestore,
  uid: string,
  patch: { privateAccount?: boolean; allowMessageWithoutFollow?: boolean }
): Promise<void> {
  const payload: Record<string, unknown> = { updatedAt: serverTimestamp() };
  if (typeof patch.privateAccount === "boolean") payload.privateAccount = patch.privateAccount;
  if (typeof patch.allowMessageWithoutFollow === "boolean") {
    payload.allowMessageWithoutFollow = patch.allowMessageWithoutFollow;
  }
  await Promise.allSettled([
    updateDoc(doc(db, "users", uid), payload),
    updateDoc(doc(db, "public_profiles", uid), payload),
  ]);
}

export function observeBlockedUsers(
  db: Firestore,
  uid: string,
  onChange: (blocked: BlockedUser[]) => void
): Unsubscribe {
  return onSnapshot(
    collection(db, "users", uid, "blocked_users"),
    (snap) => {
      const list = snap.docs
        .map((d) => d.data() as BlockedUser)
        .sort((a, b) => timestampToMs(b.createdAt) - timestampToMs(a.createdAt));
      onChange(list);
    },
    () => {}
  );
}

export async function unblockUser(
  db: Firestore,
  uid: string,
  blockedUid: string
): Promise<void> {
  await deleteDoc(doc(db, "users", uid, "blocked_users", blockedUid));
}

export async function blockUser(
  db: Firestore,
  uid: string,
  target: PublicProfile
): Promise<void> {
  await setDoc(doc(db, "users", uid, "blocked_users", target.uid), {
    blockedUid: target.uid,
    blockedUsername: (target.username || "kullanici").slice(0, 30),
    blockedDisplayName: (target.displayName || target.username || "Kullanıcı").slice(0, 60),
    createdAt: serverTimestamp(),
  });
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

/* ---------- Posts / Feed ---------- */

export function observePosts(
  db: Firestore,
  uid: string,
  onChange: (posts: ProfilePost[]) => void
): Unsubscribe {
  let publicPosts: ProfilePost[] = [];
  let audiencePosts: ProfilePost[] = [];
  let ownPosts: ProfilePost[] = [];

  const emit = () => {
    const map = new Map<string, ProfilePost>();
    for (const p of [...publicPosts, ...audiencePosts, ...ownPosts]) {
      map.set(p.id, p);
    }
    const merged = Array.from(map.values()).sort(
      (a, b) => timestampToMs(b.createdAt) - timestampToMs(a.createdAt)
    );
    onChange(merged);
  };

  const unsubPub = onSnapshot(
    query(collection(db, "posts"), where("visibilityPublic", "==", true)),
    (snap) => {
      publicPosts = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<ProfilePost, "id">) }));
      emit();
    },
    () => {}
  );
  const unsubAud = onSnapshot(
    query(collection(db, "posts"), where("audienceUids", "array-contains", uid)),
    (snap) => {
      audiencePosts = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<ProfilePost, "id">) }));
      emit();
    },
    () => {}
  );
  const unsubOwn = onSnapshot(
    query(collection(db, "posts"), where("authorUid", "==", uid)),
    (snap) => {
      ownPosts = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<ProfilePost, "id">) }));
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

export function observeSavedPostIds(
  db: Firestore,
  uid: string,
  onChange: (ids: Set<string>) => void
): Unsubscribe {
  return onSnapshot(
    collection(db, "users", uid, "saved_posts"),
    (snap) => {
      onChange(new Set(snap.docs.map((d) => d.id)));
    },
    () => {}
  );
}

export async function createProfilePost(
  db: Firestore,
  me: PublicProfile,
  opts: {
    title: string;
    description: string;
    imageUrls: string[];
    visibilityPublic: boolean;
    allowComments: boolean;
  }
): Promise<void> {
  const cleanImages = opts.imageUrls.map((u) => u.trim()).filter(Boolean).slice(0, 6);
  if (cleanImages.length === 0) {
    throw new Error("Gönderi için en az bir görsel seçmelisiniz.");
  }
  await addDoc(collection(db, "posts"), {
    authorUid: me.uid,
    authorUsername: (me.username || "kullanici").slice(0, 60),
    authorDisplayName: (me.displayName || me.username || "Kullanıcı").slice(0, 60),
    authorPhotoUrl: (me.photoUrl || "").slice(0, 350000),
    title: opts.title.trim().slice(0, 140),
    description: opts.description.trim().slice(0, 1000),
    imageUrls: cleanImages,
    visibilityPublic: opts.visibilityPublic,
    audienceUids: [me.uid],
    likesCount: 0,
    commentsCount: 0,
    sharesCount: 0,
    hideLikeCount: false,
    hideCommentCount: false,
    hideShareCount: false,
    allowComments: opts.allowComments,
    allowShare: true,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export async function deleteProfilePost(db: Firestore, postId: string): Promise<void> {
  await deleteDoc(doc(db, "posts", postId));
}

export async function togglePostLike(
  db: Firestore,
  post: ProfilePost,
  me: PublicProfile
): Promise<boolean> {
  const likeRef = doc(db, "posts", post.id, "likes", me.uid);
  const existing = await getDoc(likeRef);
  if (existing.exists()) {
    await deleteDoc(likeRef);
    await updateDoc(doc(db, "posts", post.id), {
      likesCount: Math.max(0, (post.likesCount || 1) - 1),
    }).catch(() => {});
    return false;
  }
  await setDoc(likeRef, {
    likerUid: me.uid,
    authorUid: post.authorUid,
    visibilityPublic: Boolean(post.visibilityPublic),
    likerUsername: (me.username || "kullanici").slice(0, 30),
    likerDisplayName: (me.displayName || me.username).slice(0, 60),
    likerPhotoUrl: (me.photoUrl || "").slice(0, 350000),
    createdAt: serverTimestamp(),
  });
  await updateDoc(doc(db, "posts", post.id), {
    likesCount: (post.likesCount || 0) + 1,
  }).catch(() => {});
  return true;
}

export async function toggleSavePost(
  db: Firestore,
  uid: string,
  post: ProfilePost,
  currentlySaved: boolean
): Promise<void> {
  const ref = doc(db, "users", uid, "saved_posts", post.id);
  if (currentlySaved) {
    await deleteDoc(ref);
    return;
  }
  await setDoc(ref, {
    postId: post.id,
    authorUid: post.authorUid,
    authorUsername: (post.authorUsername || "").slice(0, 30),
    authorDisplayName: (post.authorDisplayName || "").slice(0, 60),
    authorPhotoUrl: (post.authorPhotoUrl || "").slice(0, 350000),
    title: (post.title || "").slice(0, 140),
    description: (post.description || "").slice(0, 1000),
    coverImageUrl: (post.imageUrls?.[0] || "").slice(0, 350000),
    savedAt: serverTimestamp(),
  });
}

export function observePostComments(
  db: Firestore,
  postId: string,
  onChange: (comments: PostComment[]) => void
): Unsubscribe {
  return onSnapshot(
    collection(db, "posts", postId, "comments"),
    (snap) => {
      const list = snap.docs
        .map((d) => ({ id: d.id, ...(d.data() as Omit<PostComment, "id">) }))
        .sort((a, b) => timestampToMs(a.createdAt) - timestampToMs(b.createdAt));
      onChange(list);
    },
    () => {}
  );
}

export async function addPostComment(
  db: Firestore,
  post: ProfilePost,
  me: PublicProfile,
  text: string
): Promise<void> {
  const clean = text.trim().slice(0, 500);
  if (!clean) return;
  await addDoc(collection(db, "posts", post.id, "comments"), {
    postId: post.id,
    authorUid: post.authorUid,
    commenterUid: me.uid,
    visibilityPublic: Boolean(post.visibilityPublic),
    commenterUsername: (me.username || "kullanici").slice(0, 30),
    commenterDisplayName: (me.displayName || me.username).slice(0, 60),
    commenterPhotoUrl: (me.photoUrl || "").slice(0, 350000),
    text: clean,
    createdAt: serverTimestamp(),
  });
  await updateDoc(doc(db, "posts", post.id), {
    commentsCount: (post.commentsCount || 0) + 1,
  }).catch(() => {});
}

/* ---------- Channels ---------- */

export function observeChannels(
  db: Firestore,
  uid: string,
  onChange: (channels: Channel[]) => void
): Unsubscribe {
  let suggested: Channel[] = [];
  let adminOf: Channel[] = [];

  const emit = () => {
    const map = new Map<string, Channel>();
    for (const c of [...suggested, ...adminOf]) map.set(c.id, c);
    const merged = Array.from(map.values()).sort(
      (a, b) =>
        (timestampToMs(b.lastMessageAt) || timestampToMs(b.updatedAt) || timestampToMs(b.createdAt)) -
        (timestampToMs(a.lastMessageAt) || timestampToMs(a.updatedAt) || timestampToMs(a.createdAt))
    );
    onChange(merged);
  };

  const unsubSug = onSnapshot(
    query(collection(db, "channels"), where("showInSuggestions", "==", true)),
    (snap) => {
      suggested = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<Channel, "id">) }));
      emit();
    },
    () => {}
  );
  const unsubAdm = onSnapshot(
    query(collection(db, "channels"), where("adminUids", "array-contains", uid)),
    (snap) => {
      adminOf = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<Channel, "id">) }));
      emit();
    },
    () => {}
  );

  return () => {
    unsubSug();
    unsubAdm();
  };
}

export function observeChannelSubscriptions(
  db: Firestore,
  uid: string,
  onChange: (ids: Set<string>) => void
): Unsubscribe {
  return onSnapshot(
    collection(db, "users", uid, "channel_subscriptions"),
    (snap) => {
      onChange(new Set(snap.docs.map((d) => d.id)));
    },
    () => {}
  );
}

export async function createChannel(
  db: Firestore,
  me: PublicProfile,
  opts: {
    name: string;
    description: string;
    photoUrl?: string;
    showInSuggestions: boolean;
    senderDisplayMode: "HIDDEN" | "CUSTOM" | "ADMIN_NAME";
    customSenderName?: string;
  }
): Promise<string> {
  const cleanName = opts.name.trim().slice(0, 80);
  if (!cleanName) throw new Error("Kanal adı boş olamaz.");
  const ref = doc(collection(db, "channels"));
  const inviteCode = Math.random().toString(36).slice(2, 12).toUpperCase();
  await setDoc(ref, {
    name: cleanName,
    description: opts.description.trim().slice(0, 400),
    photoUrl: (opts.photoUrl || "").slice(0, 350000),
    ownerUid: me.uid,
    adminUids: [me.uid],
    showInSuggestions: opts.showInSuggestions,
    senderDisplayMode: opts.senderDisplayMode,
    customSenderName: (opts.customSenderName || "").trim().slice(0, 60),
    subscribersCount: 1,
    lastMessageText: "",
    inviteCode,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await setDoc(doc(db, "users", me.uid, "channel_subscriptions", ref.id), {
    channelId: ref.id,
    channelName: cleanName,
    joinedAt: serverTimestamp(),
  });
  return ref.id;
}

export async function toggleChannelSubscription(
  db: Firestore,
  uid: string,
  channel: Channel,
  currentlySubscribed: boolean
): Promise<void> {
  const subRef = doc(db, "users", uid, "channel_subscriptions", channel.id);
  const chanRef = doc(db, "channels", channel.id);
  if (currentlySubscribed) {
    await deleteDoc(subRef);
    await updateDoc(chanRef, {
      subscribersCount: Math.max(0, (channel.subscribersCount || 1) - 1),
      updatedAt: serverTimestamp(),
    }).catch(() => {});
  } else {
    await setDoc(subRef, {
      channelId: channel.id,
      channelName: (channel.name || "").slice(0, 80),
      joinedAt: serverTimestamp(),
    });
    await updateDoc(chanRef, {
      subscribersCount: (channel.subscribersCount || 0) + 1,
      updatedAt: serverTimestamp(),
    }).catch(() => {});
  }
}

export function observeChannelMessages(
  db: Firestore,
  channelId: string,
  onChange: (messages: ChannelMessage[]) => void
): Unsubscribe {
  return onSnapshot(
    collection(db, "channels", channelId, "messages"),
    (snap) => {
      const list = snap.docs
        .map((d) => ({ id: d.id, ...(d.data() as Omit<ChannelMessage, "id">) }))
        .sort((a, b) => timestampToMs(a.createdAt) - timestampToMs(b.createdAt));
      onChange(list);
    },
    () => {}
  );
}

export async function sendChannelMessage(
  db: Firestore,
  channel: Channel,
  me: PublicProfile,
  opts: { text: string; mediaUrl?: string; mediaName?: string }
): Promise<void> {
  const text = opts.text.trim().slice(0, 4000);
  if (!text && !opts.mediaUrl) return;
  const senderLabel =
    channel.senderDisplayMode === "CUSTOM" && channel.customSenderName
      ? channel.customSenderName
      : channel.senderDisplayMode === "ADMIN_NAME"
        ? me.displayName || me.username
        : "";
  const payload: Record<string, unknown> = {
    channelId: channel.id,
    senderUid: me.uid,
    senderDisplayLabel: senderLabel.slice(0, 60),
    text,
    reactionCounts: {},
    edited: false,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  if (opts.mediaUrl) payload.mediaUrl = opts.mediaUrl.slice(0, 900000);
  if (opts.mediaName) payload.mediaName = opts.mediaName.slice(0, 200);
  await addDoc(collection(db, "channels", channel.id, "messages"), payload);
  await updateDoc(doc(db, "channels", channel.id), {
    lastMessageText: (text || "📷 Medya").slice(0, 500),
    lastMessageAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  }).catch(() => {});
}

export async function deleteChannelMessage(
  db: Firestore,
  channelId: string,
  messageId: string
): Promise<void> {
  await deleteDoc(doc(db, "channels", channelId, "messages", messageId));
}

export async function toggleChannelReaction(
  db: Firestore,
  channelId: string,
  message: ChannelMessage,
  uid: string,
  emoji: string
): Promise<void> {
  const userRef = doc(db, "channels", channelId, "messages", message.id, "user_reactions", uid);
  const existing = await getDoc(userRef);
  const prevEmojis: string[] = existing.exists()
    ? ((existing.data().emojis as string[] | undefined) || [])
    : [];
  const has = prevEmojis.includes(emoji);
  const nextCounts = { ...(message.reactionCounts || {}) };
  if (has) {
    const next = (nextCounts[emoji] || 1) - 1;
    if (next <= 0) delete nextCounts[emoji];
    else nextCounts[emoji] = next;
    await updateDoc(userRef, {
      emojis: prevEmojis.filter((e) => e !== emoji),
      updatedAt: serverTimestamp(),
    }).catch(() => {});
  } else {
    nextCounts[emoji] = (nextCounts[emoji] || 0) + 1;
    if (existing.exists()) {
      await updateDoc(userRef, {
        emojis: arrayUnion(emoji),
        updatedAt: serverTimestamp(),
      });
    } else {
      await setDoc(userRef, {
        userId: uid,
        emojis: [emoji],
        updatedAt: serverTimestamp(),
      });
    }
  }
  await updateDoc(doc(db, "channels", channelId, "messages", message.id), {
    reactionCounts: nextCounts,
    updatedAt: serverTimestamp(),
  }).catch(() => {});
}
