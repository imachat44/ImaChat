import {
  arrayRemove,
  arrayUnion,
  collection,
  deleteField,
  doc,
  getDoc,
  onSnapshot,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  writeBatch,
  type Firestore,
  type Unsubscribe,
} from "firebase/firestore";
import type { ChatMessage, ChatRoom, MessageType, PublicProfile } from "../types";
import { timestampToMs } from "../utils/media";

function buildSummary(profile: PublicProfile) {
  return {
    displayName: (profile.displayName || profile.username || "Kullanıcı").slice(0, 60),
    username: (profile.username || "kullanici").slice(0, 30),
    photoUrl: (profile.photoUrl || "").length <= 350000 ? profile.photoUrl || "" : "",
    onlineNow: Boolean(profile.onlineNow),
  };
}

export function directChatId(uidA: string, uidB: string): string {
  const sorted = [uidA, uidB].sort();
  return `dm_${sorted[0]}_${sorted[1]}`;
}

export function observeChats(
  db: Firestore,
  uid: string,
  onChange: (chats: ChatRoom[]) => void
): Unsubscribe {
  let active: ChatRoom[] = [];
  let left: ChatRoom[] = [];

  const emit = () => {
    const map = new Map<string, ChatRoom>();
    for (const c of [...active, ...left]) map.set(c.id, c);
    const merged = Array.from(map.values())
      .filter(
        (c) =>
          !(c.hiddenByUids || []).includes(uid) &&
          ((c.memberUids || []).includes(uid) || (c.leftMemberUids || []).includes(uid))
      )
      .sort((a, b) => {
        const aPin = (a.pinnedByUids || []).includes(uid) ? 1 : 0;
        const bPin = (b.pinnedByUids || []).includes(uid) ? 1 : 0;
        if (aPin !== bPin) return bPin - aPin;
        const aTime = timestampToMs(a.lastMessageAt) || timestampToMs(a.updatedAt);
        const bTime = timestampToMs(b.lastMessageAt) || timestampToMs(b.updatedAt);
        return bTime - aTime;
      });
    onChange(merged);
  };

  const unsubActive = onSnapshot(
    query(collection(db, "chats"), where("memberUids", "array-contains", uid)),
    (snap) => {
      active = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<ChatRoom, "id">) }));
      emit();
    },
    () => {}
  );

  const unsubLeft = onSnapshot(
    query(collection(db, "chats"), where("leftMemberUids", "array-contains", uid)),
    (snap) => {
      left = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<ChatRoom, "id">) }));
      emit();
    },
    () => {}
  );

  return () => {
    unsubActive();
    unsubLeft();
  };
}

export function observeMessages(
  db: Firestore,
  chatId: string,
  uid: string,
  onChange: (messages: ChatMessage[]) => void
): Unsubscribe {
  const q = query(
    collection(db, "chats", chatId, "messages"),
    where("memberUids", "array-contains", uid)
  );
  return onSnapshot(
    q,
    (snap) => {
      const list = snap.docs
        .map((d) => ({ id: d.id, ...(d.data() as Omit<ChatMessage, "id">) }))
        .filter((m) => !(m.deletedForUids || []).includes(uid))
        .sort((a, b) => {
          const at = timestampToMs(a.createdAt) || Number.MAX_SAFE_INTEGER;
          const bt = timestampToMs(b.createdAt) || Number.MAX_SAFE_INTEGER;
          return at - bt;
        });
      onChange(list);
    },
    () => {}
  );
}

export async function getOrCreateDirectChat(
  db: Firestore,
  me: PublicProfile,
  other: PublicProfile
): Promise<string> {
  const chatId = directChatId(me.uid, other.uid);
  const ref = doc(db, "chats", chatId);
  const snap = await getDoc(ref);
  const sorted = [me.uid, other.uid].sort();
  const summaries = {
    [me.uid]: buildSummary(me),
    [other.uid]: buildSummary(other),
  };

  if (!snap.exists()) {
    await setDoc(ref, {
      chatType: "DIRECT",
      createdBy: me.uid,
      groupName: "",
      groupDescription: "",
      groupPhotoUrl: "",
      inviteCode: "",
      onlyAdminsCanMessage: false,
      memberUids: sorted,
      leftMemberUids: [],
      adminUids: sorted,
      memberSummaries: summaries,
      pinnedByUids: [],
      archivedByUids: [],
      mutedByUids: [],
      hiddenByUids: [],
      typingUids: [],
      unreadCounts: { [me.uid]: 0, [other.uid]: 0 },
      lastMessageText: "",
      lastMessageType: "TEXT",
      lastMessageSenderId: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  } else {
    await updateDoc(ref, {
      hiddenByUids: arrayRemove(me.uid),
      updatedAt: serverTimestamp(),
    });
  }
  return chatId;
}

export async function createGroupChat(
  db: Firestore,
  me: PublicProfile,
  name: string,
  description: string,
  members: PublicProfile[]
): Promise<string> {
  const cleanName = name.trim().slice(0, 80);
  if (!cleanName) throw new Error("Grup adı boş olamaz.");
  const uniqueMembers = new Map<string, PublicProfile>();
  uniqueMembers.set(me.uid, me);
  for (const m of members) {
    if (m.uid && m.uid !== me.uid) uniqueMembers.set(m.uid, m);
  }
  const memberList = Array.from(uniqueMembers.values());
  const memberUids = memberList.map((m) => m.uid);
  const summaries: Record<string, ReturnType<typeof buildSummary>> = {};
  const unreadCounts: Record<string, number> = {};
  for (const m of memberList) {
    summaries[m.uid] = buildSummary(m);
    unreadCounts[m.uid] = 0;
  }

  const ref = doc(collection(db, "chats"));
  await setDoc(ref, {
    chatType: "GROUP",
    createdBy: me.uid,
    groupName: cleanName,
    groupDescription: description.trim().slice(0, 300),
    groupPhotoUrl: "",
    inviteCode: "",
    onlyAdminsCanMessage: false,
    onlyAdminsCanCall: false,
    memberUids,
    leftMemberUids: [],
    adminUids: [me.uid],
    memberSummaries: summaries,
    pinnedByUids: [],
    archivedByUids: [],
    mutedByUids: [],
    hiddenByUids: [],
    typingUids: [],
    unreadCounts,
    lastMessageText: `${me.displayName || me.username} grubu oluşturdu`,
    lastMessageType: "TEXT",
    lastMessageSenderId: me.uid,
    lastMessageAt: serverTimestamp(),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  return ref.id;
}

function previewTextForMessage(type: MessageType, text: string, mediaName?: string): string {
  switch (type) {
    case "IMAGE":
      return text.trim() || "📷 Fotoğraf";
    case "VIDEO":
      return text.trim() || "🎬 Video";
    case "AUDIO":
      return "🎤 Sesli mesaj";
    case "FILE":
      return mediaName ? `📎 ${mediaName}` : "📎 Belge";
    case "POLL":
      return text.trim() ? `📊 ${text.trim()}` : "📊 Anket";
    case "LOCATION":
      return text.trim() ? `📍 ${text.trim()}` : "📍 Konum";
    default:
      return text.trim().slice(0, 480);
  }
}

export async function sendChatMessage(
  db: Firestore,
  chatRoom: ChatRoom,
  me: PublicProfile,
  opts: {
    text: string;
    messageType?: MessageType;
    mediaUrl?: string;
    mediaName?: string;
    mediaDurationSec?: number;
    replyTo?: ChatMessage | null;
  }
): Promise<void> {
  const messageType = opts.messageType || "TEXT";
  const text = (opts.text || "").trim().slice(0, 4000);
  if (messageType === "TEXT" && !text) return;

  const memberUids = Array.from(new Set([...(chatRoom.memberUids || []), me.uid]));
  const msgRef = doc(collection(db, "chats", chatRoom.id, "messages"));
  const senderName = (me.displayName || me.username || "Kullanıcı").slice(0, 60);

  const payload: Record<string, unknown> = {
    chatId: chatRoom.id,
    senderId: me.uid,
    senderName,
    memberUids,
    text,
    messageType,
    reactions: {},
    deliveredToUids: [me.uid],
    deliveredAtBy: {},
    readByUids: [me.uid],
    readAtBy: {},
    starredByUids: [],
    deletedForUids: [],
    deletedForEveryone: false,
    edited: false,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };

  if (opts.mediaUrl) payload.mediaUrl = opts.mediaUrl;
  if (opts.mediaName) payload.mediaName = opts.mediaName.slice(0, 150);
  if (typeof opts.mediaDurationSec === "number") {
    payload.mediaDurationSec = Math.max(0, Math.min(3600, Math.round(opts.mediaDurationSec)));
  }
  if (opts.replyTo) {
    payload.replyToMessageId = opts.replyTo.id;
    payload.replyToText = (opts.replyTo.text || previewTextForMessage(opts.replyTo.messageType, "", opts.replyTo.mediaName)).slice(0, 300);
    payload.replyToSenderName = (opts.replyTo.senderName || "Kullanıcı").slice(0, 60);
  }

  const nextUnread: Record<string, number> = { ...(chatRoom.unreadCounts || {}) };
  for (const uid of memberUids) {
    nextUnread[uid] = uid === me.uid ? 0 : (nextUnread[uid] || 0) + 1;
  }

  const batch = writeBatch(db);
  batch.set(msgRef, payload);
  batch.update(doc(db, "chats", chatRoom.id), {
    lastMessageText: previewTextForMessage(messageType, text, opts.mediaName),
    perUserLastMessageText: {},
    lastMessageType: messageType,
    lastMessageSenderId: me.uid,
    lastMessageAt: serverTimestamp(),
    unreadCounts: nextUnread,
    hiddenByUids: [],
    typingUids: arrayRemove(me.uid),
    updatedAt: serverTimestamp(),
  });
  await batch.commit();
}

export async function markChatAsRead(
  db: Firestore,
  chatRoom: ChatRoom,
  messages: ChatMessage[],
  uid: string
): Promise<void> {
  const unread = chatRoom.unreadCounts?.[uid] || 0;
  const toMark = messages.filter(
    (m) => m.senderId !== uid && !(m.readByUids || []).includes(uid)
  );
  if (unread === 0 && toMark.length === 0) return;

  const batch = writeBatch(db);
  if (unread > 0) {
    batch.update(doc(db, "chats", chatRoom.id), {
      [`unreadCounts.${uid}`]: 0,
      updatedAt: serverTimestamp(),
    });
  }
  for (const msg of toMark.slice(-30)) {
    batch.update(doc(db, "chats", chatRoom.id, "messages", msg.id), {
      readByUids: arrayUnion(uid),
      deliveredToUids: arrayUnion(uid),
      updatedAt: serverTimestamp(),
    });
  }
  await batch.commit().catch(() => {});
}

export async function setTypingStatus(
  db: Firestore,
  chatId: string,
  uid: string,
  isTyping: boolean
): Promise<void> {
  await updateDoc(doc(db, "chats", chatId), {
    typingUids: isTyping ? arrayUnion(uid) : arrayRemove(uid),
    updatedAt: serverTimestamp(),
  }).catch(() => {});
}

export async function toggleChatFlag(
  db: Firestore,
  chatId: string,
  uid: string,
  field: "pinnedByUids" | "archivedByUids" | "mutedByUids",
  active: boolean
): Promise<void> {
  await updateDoc(doc(db, "chats", chatId), {
    [field]: active ? arrayRemove(uid) : arrayUnion(uid),
    updatedAt: serverTimestamp(),
  });
}

export async function toggleMessageReaction(
  db: Firestore,
  chatId: string,
  message: ChatMessage,
  uid: string,
  emoji: string
): Promise<void> {
  const current = message.reactions || {};
  const next = { ...current };
  if (next[uid] === emoji) delete next[uid];
  else next[uid] = emoji;
  await updateDoc(doc(db, "chats", chatId, "messages", message.id), {
    reactions: next,
    updatedAt: serverTimestamp(),
  });
}

export async function editMessageText(
  db: Firestore,
  chatId: string,
  messageId: string,
  newText: string
): Promise<void> {
  const trimmed = newText.trim().slice(0, 4000);
  if (!trimmed) return;
  await updateDoc(doc(db, "chats", chatId, "messages", messageId), {
    text: trimmed,
    edited: true,
    updatedAt: serverTimestamp(),
  });
}

export async function deleteMessageForEveryone(
  db: Firestore,
  chatId: string,
  messageId: string
): Promise<void> {
  await updateDoc(doc(db, "chats", chatId, "messages", messageId), {
    text: "Bu mesaj silindi",
    deletedForEveryone: true,
    updatedAt: serverTimestamp(),
  });
}

export async function deleteMessageForMe(
  db: Firestore,
  chatId: string,
  messageId: string,
  uid: string
): Promise<void> {
  await updateDoc(doc(db, "chats", chatId, "messages", messageId), {
    deletedForUids: arrayUnion(uid),
    updatedAt: serverTimestamp(),
  });
}

export async function toggleStarMessage(
  db: Firestore,
  chatId: string,
  message: ChatMessage,
  uid: string
): Promise<void> {
  const starred = (message.starredByUids || []).includes(uid);
  await updateDoc(doc(db, "chats", chatId, "messages", message.id), {
    starredByUids: starred ? arrayRemove(uid) : arrayUnion(uid),
    updatedAt: serverTimestamp(),
  });
}

export async function sendPollMessage(
  db: Firestore,
  chatRoom: ChatRoom,
  me: PublicProfile,
  opts: {
    question: string;
    options: string[];
    allowMultiple: boolean;
  }
): Promise<void> {
  const question = opts.question.trim().slice(0, 300);
  const options = opts.options
    .map((o) => o.trim().slice(0, 120))
    .filter(Boolean)
    .slice(0, 10);
  if (!question || options.length < 2) {
    throw new Error("Anket sorusu ve en az 2 seçenek gereklidir.");
  }

  const memberUids = Array.from(new Set([...(chatRoom.memberUids || []), me.uid]));
  const msgRef = doc(collection(db, "chats", chatRoom.id, "messages"));
  const senderName = (me.displayName || me.username || "Kullanıcı").slice(0, 60);

  const nextUnread: Record<string, number> = { ...(chatRoom.unreadCounts || {}) };
  for (const uid of memberUids) {
    nextUnread[uid] = uid === me.uid ? 0 : (nextUnread[uid] || 0) + 1;
  }

  const batch = writeBatch(db);
  batch.set(msgRef, {
    chatId: chatRoom.id,
    senderId: me.uid,
    senderName,
    memberUids,
    text: question,
    messageType: "POLL",
    pollQuestion: question,
    pollOptions: options,
    pollVotes: {},
    pollAllowMultiple: Boolean(opts.allowMultiple),
    reactions: {},
    deliveredToUids: [me.uid],
    deliveredAtBy: {},
    readByUids: [me.uid],
    readAtBy: {},
    starredByUids: [],
    deletedForUids: [],
    deletedForEveryone: false,
    edited: false,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  batch.update(doc(db, "chats", chatRoom.id), {
    lastMessageText: `📊 ${question}`.slice(0, 480),
    perUserLastMessageText: {},
    lastMessageType: "POLL",
    lastMessageSenderId: me.uid,
    lastMessageAt: serverTimestamp(),
    unreadCounts: nextUnread,
    hiddenByUids: [],
    typingUids: arrayRemove(me.uid),
    updatedAt: serverTimestamp(),
  });
  await batch.commit();
}

export async function voteChatPoll(
  db: Firestore,
  chatId: string,
  message: ChatMessage,
  uid: string,
  optionIndex: number
): Promise<void> {
  const allowMultiple = Boolean(message.pollAllowMultiple);
  const rawCurrent = message.pollVotes?.[uid] || "";
  const currentIndices = rawCurrent
    .split(",")
    .map((s) => s.trim())
    .filter(Boolean)
    .map((s) => Number.parseInt(s, 10))
    .filter((n) => Number.isInteger(n) && n >= 0);

  let nextIndices: number[];
  if (allowMultiple) {
    const set = new Set(currentIndices);
    if (set.has(optionIndex)) set.delete(optionIndex);
    else set.add(optionIndex);
    nextIndices = Array.from(set).sort((a, b) => a - b);
  } else {
    nextIndices = currentIndices.length === 1 && currentIndices[0] === optionIndex ? [] : [optionIndex];
  }

  const msgRef = doc(db, "chats", chatId, "messages", message.id);
  if (nextIndices.length === 0) {
    await updateDoc(msgRef, {
      [`pollVotes.${uid}`]: deleteField(),
      updatedAt: serverTimestamp(),
    });
  } else {
    await updateDoc(msgRef, {
      [`pollVotes.${uid}`]: nextIndices.join(","),
      updatedAt: serverTimestamp(),
    });
  }
}

export async function sendLocationMessage(
  db: Firestore,
  chatRoom: ChatRoom,
  me: PublicProfile,
  opts: {
    lat: number;
    lng: number;
    title?: string;
    address?: string;
  }
): Promise<void> {
  const lat = Math.max(-90, Math.min(90, opts.lat));
  const lng = Math.max(-180, Math.min(180, opts.lng));
  const title = (opts.title || "Paylaşılan Konum").trim().slice(0, 160);
  const address = (opts.address || `${lat.toFixed(5)}, ${lng.toFixed(5)}`).trim().slice(0, 300);

  const memberUids = Array.from(new Set([...(chatRoom.memberUids || []), me.uid]));
  const msgRef = doc(collection(db, "chats", chatRoom.id, "messages"));
  const senderName = (me.displayName || me.username || "Kullanıcı").slice(0, 60);

  const nextUnread: Record<string, number> = { ...(chatRoom.unreadCounts || {}) };
  for (const uid of memberUids) {
    nextUnread[uid] = uid === me.uid ? 0 : (nextUnread[uid] || 0) + 1;
  }

  const batch = writeBatch(db);
  batch.set(msgRef, {
    chatId: chatRoom.id,
    senderId: me.uid,
    senderName,
    memberUids,
    text: title,
    messageType: "LOCATION",
    locationLat: lat,
    locationLng: lng,
    locationTitle: title,
    locationAddress: address,
    locationLive: false,
    locationActive: false,
    reactions: {},
    deliveredToUids: [me.uid],
    deliveredAtBy: {},
    readByUids: [me.uid],
    readAtBy: {},
    starredByUids: [],
    deletedForUids: [],
    deletedForEveryone: false,
    edited: false,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  batch.update(doc(db, "chats", chatRoom.id), {
    lastMessageText: `📍 ${title}`.slice(0, 480),
    perUserLastMessageText: {},
    lastMessageType: "LOCATION",
    lastMessageSenderId: me.uid,
    lastMessageAt: serverTimestamp(),
    unreadCounts: nextUnread,
    hiddenByUids: [],
    typingUids: arrayRemove(me.uid),
    updatedAt: serverTimestamp(),
  });
  await batch.commit();
}
