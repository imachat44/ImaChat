import type { Timestamp } from "firebase/firestore";

export type ChatType = "DIRECT" | "GROUP";
export type MessageType =
  | "TEXT"
  | "IMAGE"
  | "VIDEO"
  | "AUDIO"
  | "FILE"
  | "POLL"
  | "LOCATION"
  | "GIF"
  | "STATUS_SHARE"
  | "STATUS_REPLY"
  | "POST_SHARE"
  | "PROFILE_SHARE"
  | "CALL";

export type ThemeMode = "SYSTEM" | "LIGHT" | "DARK";
export type CallMediaType = "AUDIO" | "VIDEO";
export type CallStatus =
  | "RINGING"
  | "ACCEPTED"
  | "REJECTED"
  | "ENDED"
  | "MISSED"
  | "BUSY"
  | "CANCELLED";

export interface MemberSummary {
  displayName?: string;
  username?: string;
  photoUrl?: string;
  onlineNow?: boolean;
}

export interface PublicProfile {
  uid: string;
  username: string;
  usernameLower: string;
  displayName: string;
  bio?: string;
  photoUrl?: string;
  coverUrl?: string;
  city?: string;
  website?: string;
  privateAccount: boolean;
  allowMessageWithoutFollow: boolean;
  whoCanMessage?: "EVERYONE" | "FOLLOWERS" | "NOBODY";
  whoCanCall?: "EVERYONE" | "FOLLOWERS" | "NOBODY";
  onlineNow: boolean;
  lastSeen?: Timestamp | null;
  followersCount: number;
  followingCount: number;
  accountFrozen: boolean;
}

export interface UserSettings {
  uid: string;
  whoCanMessage: "EVERYONE" | "FOLLOWERS" | "NOBODY";
  whoCanCall?: "EVERYONE" | "FOLLOWERS" | "NOBODY";
  lastSeenVisible: boolean;
  onlineStatusVisible: boolean;
  readReceiptsEnabled: boolean;
  statusPrivacyDefault: "PUBLIC" | "FOLLOWERS" | "CLOSE_FRIENDS";
  msgNotifications?: boolean;
  groupNotifications?: boolean;
  followRequestNotifications?: boolean;
  newFollowerNotifications?: boolean;
  statusNotifications?: boolean;
  likeCommentNotifications?: boolean;
  soundEnabled?: boolean;
  vibrateEnabled?: boolean;
  themeMode: ThemeMode;
  chatWallpaper?: string;
  fontScale: "SMALL" | "MEDIUM" | "LARGE";
  enterToSend?: boolean;
  autoDownloadMedia?: boolean;
  chatBackupEnabled?: boolean;
  hideChannelsTab?: boolean;
  callNotifications?: boolean;
  callSpeakerDefault?: boolean;
  callNoiseSuppression?: boolean;
  callVibrate?: boolean;
}

export interface BlockedUser {
  blockedUid: string;
  blockedUsername: string;
  blockedDisplayName: string;
  createdAt?: Timestamp | null;
}

export interface ProfilePost {
  id: string;
  authorUid: string;
  authorUsername: string;
  authorDisplayName: string;
  authorPhotoUrl?: string;
  title: string;
  description: string;
  imageUrls: string[];
  visibilityPublic: boolean;
  audienceUids: string[];
  likesCount?: number;
  commentsCount?: number;
  sharesCount?: number;
  hideLikeCount?: boolean;
  hideCommentCount?: boolean;
  hideShareCount?: boolean;
  allowComments?: boolean;
  allowShare?: boolean;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface PostComment {
  id: string;
  postId: string;
  authorUid: string;
  commenterUid: string;
  commenterUsername: string;
  commenterDisplayName?: string;
  commenterPhotoUrl?: string;
  text: string;
  createdAt?: Timestamp | null;
}

export interface Channel {
  id: string;
  name: string;
  description?: string;
  photoUrl?: string;
  ownerUid: string;
  adminUids: string[];
  showInSuggestions: boolean;
  senderDisplayMode: "HIDDEN" | "CUSTOM" | "ADMIN_NAME";
  customSenderName?: string;
  subscribersCount: number;
  lastMessageText?: string;
  lastMessageAt?: Timestamp | null;
  inviteCode?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface ChannelMessage {
  id: string;
  channelId: string;
  senderUid: string;
  senderDisplayLabel?: string;
  text: string;
  mediaUrl?: string;
  mediaName?: string;
  reactionCounts: Record<string, number>;
  edited?: boolean;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface StatusViewRecord {
  viewerUid: string;
  authorUid: string;
  viewerUsername: string;
  viewerDisplayName?: string;
  viewerPhotoUrl?: string;
  viewedAt?: Timestamp | null;
}

export interface ChatRoom {
  id: string;
  chatType: ChatType;
  createdBy: string;
  groupName?: string;
  groupDescription?: string;
  groupPhotoUrl?: string;
  inviteCode?: string;
  onlyAdminsCanMessage?: boolean;
  onlyAdminsCanCall?: boolean;
  memberUids: string[];
  leftMemberUids?: string[];
  adminUids: string[];
  memberSummaries?: Record<string, MemberSummary>;
  pinnedByUids: string[];
  archivedByUids: string[];
  mutedByUids: string[];
  hiddenByUids: string[];
  typingUids: string[];
  unreadCounts?: Record<string, number>;
  lastMessageText?: string;
  perUserLastMessageText?: Record<string, string>;
  lastMessageType?: MessageType;
  lastMessageSenderId?: string;
  lastMessageAt?: Timestamp | null;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface ChatMessage {
  id: string;
  chatId: string;
  senderId: string;
  senderName: string;
  memberUids: string[];
  text: string;
  messageType: MessageType;
  mediaUrl?: string;
  mediaName?: string;
  mediaDurationSec?: number;
  replyToMessageId?: string;
  replyToText?: string;
  replyToSenderName?: string;
  forwardedFrom?: string;
  sharedStatusAuthorName?: string;
  sharedStatusText?: string;
  sharedStatusMediaUrl?: string;
  sharedPostTitle?: string;
  sharedPostDescription?: string;
  sharedPostImageUrl?: string;
  sharedProfileDisplayName?: string;
  sharedProfileUsername?: string;
  sharedProfilePhotoUrl?: string;
  pollQuestion?: string;
  pollOptions?: string[];
  pollVotes?: Record<string, string>;
  pollAllowMultiple?: boolean;
  pollExpiresAt?: Timestamp | null;
  locationTitle?: string;
  locationAddress?: string;
  locationLat?: number;
  locationLng?: number;
  locationLive?: boolean;
  locationActive?: boolean;
  locationExpiresAt?: Timestamp | null;
  reactions?: Record<string, string>;
  deliveredToUids?: string[];
  readByUids?: string[];
  starredByUids?: string[];
  deletedForUids?: string[];
  deletedForEveryone: boolean;
  edited: boolean;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface StatusStory {
  id: string;
  authorUid: string;
  authorUsername: string;
  authorDisplayName: string;
  authorPhotoUrl?: string;
  statusType: "TEXT" | "IMAGE" | "VIDEO";
  textContent?: string;
  mediaUrl?: string;
  backgroundColorHex?: string;
  textColorHex?: string;
  fontSizeSp?: number;
  textAlign?: "START" | "CENTER" | "END";
  textPosition?: "TOP" | "CENTER" | "BOTTOM";
  pollQuestion?: string;
  pollOptions?: string[];
  pollVotes?: Record<string, string>;
  questionBoxPrompt?: string;
  musicTitle?: string;
  musicArtist?: string;
  privacy: "PUBLIC" | "FOLLOWERS" | "CLOSE_FRIENDS";
  visibilityPublic: boolean;
  audienceUids: string[];
  viewsCount: number;
  likesCount: number;
  commentsCount: number;
  durationSec?: number;
  allowShare?: boolean;
  expiresAt?: Timestamp | null;
  createdAt?: Timestamp | null;
}

export interface StatusComment {
  id: string;
  authorUid: string;
  commenterUid: string;
  commenterUsername: string;
  commenterDisplayName?: string;
  commenterPhotoUrl?: string;
  text: string;
  parentCommentId?: string;
  replyToCommentId?: string;
  replyToUsername?: string;
  createdAt?: Timestamp | null;
}

export interface VoiceCall {
  id: string;
  callerUid: string;
  calleeUid: string;
  participantUids: string[];
  callerUsername?: string;
  callerDisplayName?: string;
  callerPhotoUrl?: string;
  calleeUsername?: string;
  calleeDisplayName?: string;
  calleePhotoUrl?: string;
  mediaType?: CallMediaType;
  status: CallStatus;
  offerSdp?: string;
  answerSdp?: string;
  durationSec?: number;
  endedByUid?: string;
  hiddenForUids?: string[];
  createdAt?: Timestamp | null;
  answeredAt?: Timestamp | null;
  endedAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface LinkedDevice {
  deviceId: string;
  uid: string;
  deviceName: string;
  browser: string;
  os: string;
  platform: "WEB" | "DESKTOP" | "TABLET" | "MOBILE_WEB" | "ANDROID";
  linkMethod: "QR" | "PAIRING_CODE" | "PASSWORD";
  sessionId?: string;
  revoked: boolean;
  createdAt?: Timestamp | null;
  lastActiveAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface WebLinkSession {
  sessionId: string;
  pairingCode: string;
  deviceName: string;
  browser: string;
  os: string;
  platform: "WEB" | "DESKTOP" | "TABLET" | "MOBILE_WEB";
  status: "PENDING" | "APPROVED" | "COMPLETED" | "REVOKED" | "EXPIRED";
  approvedByUid: string;
  approvedByUsername?: string;
  approvedByDisplayName?: string;
  deviceId: string;
  createdAt?: Timestamp | null;
  expiresAt?: Timestamp | null;
  approvedAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export type SidebarTab =
  | "chats"
  | "contacts"
  | "status"
  | "posts"
  | "channels"
  | "calls"
  | "profile"
  | "settings";
