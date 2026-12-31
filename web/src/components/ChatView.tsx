import { useEffect, useMemo, useRef, useState } from "react";
import type { Firestore } from "firebase/firestore";
import {
  ArrowLeft,
  BarChart2,
  Check,
  CheckCheck,
  ChevronLeft,
  ChevronRight,
  Download,
  ExternalLink,
  FileText,
  Image as ImageIcon,
  MapPin,
  Mic,
  Navigation,
  Paperclip,
  Phone,
  Pin,
  Plus,
  Reply,
  Search,
  Send,
  Smile,
  Square,
  Star,
  Trash2,
  Video,
  X,
} from "lucide-react";
import {
  deleteMessageForEveryone,
  deleteMessageForMe,
  editMessageText,
  markChatAsRead,
  observeMessages,
  sendChatMessage,
  sendLocationMessage,
  sendPollMessage,
  setTypingStatus,
  toggleChatFlag,
  toggleMessageReaction,
  toggleStarMessage,
  voteChatPoll,
} from "../services/chatService";
import type { ChatMessage, ChatRoom, PublicProfile } from "../types";
import {
  compressImageToDataUrl,
  fileToInlineDataUrl,
  formatClockTime,
  formatDateDivider,
  isSafeMediaUrl,
  readFileAsDataUrl,
  timestampToMs,
  MAX_INLINE_MEDIA_CHARS,
} from "../utils/media";
import { Avatar } from "./Avatar";
import { VoiceMessagePlayer, VoicePreviewTrim, trimAudioBlob } from "./VoiceComponents";

const QUICK_EMOJIS = ["😀", "😂", "❤️", "👍", "🙏", "🔥", "🎉", "😮", "😢", "👏", "💯", "✨"];

interface ChatViewProps {
  db: Firestore;
  chat: ChatRoom;
  me: PublicProfile;
  directoryMap: Map<string, PublicProfile>;
  enterToSend?: boolean;
  onBack: () => void;
  onStartCall: (target: PublicProfile, isVideo: boolean) => void;
}

export function ChatView({
  db,
  chat,
  me,
  directoryMap,
  enterToSend = true,
  onBack,
  onStartCall,
}: ChatViewProps) {
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [text, setText] = useState("");
  const [searchOpen, setSearchOpen] = useState(false);
  const [searchTerm, setSearchTerm] = useState("");
  const [emojiOpen, setEmojiOpen] = useState(false);
  const [replyTo, setReplyTo] = useState<ChatMessage | null>(null);
  const [editingMsg, setEditingMsg] = useState<ChatMessage | null>(null);
  const [uploadError, setUploadError] = useState<string | null>(null);
  const [sending, setSending] = useState(false);
  const [recording, setRecording] = useState(false);
  const [recordSec, setRecordSec] = useState(0);
  const [voiceDraft, setVoiceDraft] = useState<{ blob: Blob; durationSec: number } | null>(null);
  const [lightboxIndex, setLightboxIndex] = useState<number | null>(null);
  const [dragOffsetX, setDragOffsetX] = useState(0);
  const [isDraggingPhoto, setIsDraggingPhoto] = useState(false);
  const [dragging, setDragging] = useState(false);
  const [showPollModal, setShowPollModal] = useState(false);
  const [showLocationModal, setShowLocationModal] = useState(false);

  const endRef = useRef<HTMLDivElement | null>(null);
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const imgInputRef = useRef<HTMLInputElement | null>(null);
  const videoInputRef = useRef<HTMLInputElement | null>(null);
  const mediaRecorderRef = useRef<MediaRecorder | null>(null);
  const recordChunksRef = useRef<Blob[]>([]);
  const recordStartRef = useRef<number>(0);
  const typingTimerRef = useRef<number | null>(null);
  const dragStartXRef = useRef<number | null>(null);
  const dragStartTimeRef = useRef<number>(0);
  const dragMovedRef = useRef<boolean>(false);

  const isGroup = chat.chatType === "GROUP";
  const otherUid = !isGroup
    ? (chat.memberUids || []).find((u) => u !== me.uid) || me.uid
    : "";
  const otherProfile = !isGroup ? directoryMap.get(otherUid) : undefined;
  const otherSummary = !isGroup ? chat.memberSummaries?.[otherUid] : undefined;

  const title = isGroup
    ? chat.groupName || "Grup Sohbeti"
    : chat.id === `self_${me.uid}`
      ? chat.groupName || "Siz (Notlar)"
      : otherProfile?.displayName ||
        otherSummary?.displayName ||
        otherProfile?.username ||
        "Sohbet";
  const avatarUrl = isGroup
    ? chat.groupPhotoUrl
    : otherProfile?.photoUrl || otherSummary?.photoUrl;
  const isOtherOnline = !isGroup && Boolean(otherProfile?.onlineNow);
  const isPinned = (chat.pinnedByUids || []).includes(me.uid);

  const typingOthers = useMemo(
    () =>
      (chat.typingUids || [])
        .filter((u) => u !== me.uid)
        .map((u) => directoryMap.get(u)?.displayName || chat.memberSummaries?.[u]?.displayName || "Birisi"),
    [chat.memberSummaries, chat.typingUids, directoryMap, me.uid]
  );

  useEffect(() => {
    const unsub = observeMessages(db, chat.id, me.uid, (list) => {
      setMessages(list);
    });
    return () => unsub();
  }, [chat.id, db, me.uid]);

  useEffect(() => {
    if (messages.length > 0) {
      void markChatAsRead(db, chat, messages, me.uid);
    }
    endRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages.length, chat.id]);

  useEffect(() => {
    if (!recording) return;
    const t = window.setInterval(() => setRecordSec((s) => s + 1), 1000);
    return () => window.clearInterval(t);
  }, [recording]);

  const handleTyping = (value: string) => {
    setText(value);
    void setTypingStatus(db, chat.id, me.uid, value.trim().length > 0);
    if (typingTimerRef.current) window.clearTimeout(typingTimerRef.current);
    typingTimerRef.current = window.setTimeout(() => {
      void setTypingStatus(db, chat.id, me.uid, false);
    }, 3000);
  };

  const handleSend = async () => {
    if (sending) return;
    const clean = text.trim();
    if (!clean) return;
    setUploadError(null);
    setSending(true);
    try {
      if (editingMsg) {
        await editMessageText(db, chat.id, editingMsg.id, clean);
        setEditingMsg(null);
      } else {
        await sendChatMessage(db, chat, me, {
          text: clean,
          messageType: "TEXT",
          replyTo,
        });
        setReplyTo(null);
      }
      setText("");
      setEmojiOpen(false);
    } catch {
      setUploadError("Mesaj gönderilemedi. Lütfen tekrar deneyin.");
    } finally {
      setSending(false);
    }
  };

  const handleImageFile = async (file: File) => {
    setUploadError(null);
    setSending(true);
    try {
      const dataUrl = await compressImageToDataUrl(file);
      await sendChatMessage(db, chat, me, {
        text: text.trim(),
        messageType: "IMAGE",
        mediaUrl: dataUrl,
        mediaName: file.name,
        replyTo,
      });
      setText("");
      setReplyTo(null);
    } catch (err) {
      setUploadError(err instanceof Error ? err.message : "Fotoğraf gönderilemedi.");
    } finally {
      setSending(false);
    }
  };

  const handleVideoOrDocFile = async (file: File, kind: "VIDEO" | "FILE") => {
    setUploadError(null);
    setSending(true);
    try {
      const dataUrl = await fileToInlineDataUrl(file);
      await sendChatMessage(db, chat, me, {
        text: text.trim(),
        messageType: kind,
        mediaUrl: dataUrl,
        mediaName: file.name,
        replyTo,
      });
      setText("");
      setReplyTo(null);
    } catch (err) {
      setUploadError(err instanceof Error ? err.message : "Dosya gönderilemedi.");
    } finally {
      setSending(false);
    }
  };

  const toggleRecording = async () => {
    if (recording) {
      mediaRecorderRef.current?.stop();
      setRecording(false);
      return;
    }
    setUploadError(null);
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      const recorder = new MediaRecorder(stream);
      recordChunksRef.current = [];
      recordStartRef.current = Date.now();
      setRecordSec(0);

      recorder.ondataavailable = (ev) => {
        if (ev.data.size > 0) recordChunksRef.current.push(ev.data);
      };
      recorder.onstop = () => {
        stream.getTracks().forEach((t) => t.stop());
        const duration = Math.max(1, Math.round((Date.now() - recordStartRef.current) / 1000));
        const blob = new Blob(recordChunksRef.current, { type: recorder.mimeType || "audio/webm" });
        if (blob.size > 0) {
          setVoiceDraft({ blob, durationSec: duration });
        } else {
          setUploadError("Ses kaydı oluşturulamadı. Tekrar deneyin.");
        }
      };
      recorder.start();
      mediaRecorderRef.current = recorder;
      setRecording(true);
    } catch {
      setUploadError("Mikrofon izni verilmedi veya cihazda mikrofon bulunamadı.");
    }
  };

  const handleSendVoiceDraft = async (startSec: number, endSec: number, totalSec: number) => {
    if (!voiceDraft || sending) return;
    setUploadError(null);
    setSending(true);
    try {
      const prepared = await trimAudioBlob(voiceDraft.blob, startSec, endSec, totalSec, 650_000);
      const dataUrl = await readFileAsDataUrl(prepared.blob);
      if (dataUrl.length > MAX_INLINE_MEDIA_CHARS) {
        setUploadError("Ses kaydı 650 KB sınırını aşıyor. Biraz daha kırparak tekrar deneyin.");
        return;
      }
      await sendChatMessage(db, chat, me, {
        text: "",
        messageType: "AUDIO",
        mediaUrl: dataUrl,
        mediaName: `ses-${prepared.durationSec}sn.${prepared.ext}`,
        mediaDurationSec: prepared.durationSec,
        replyTo,
      });
      setVoiceDraft(null);
      setReplyTo(null);
    } catch {
      setUploadError("Ses mesajı hazırlanamadı veya gönderilemedi.");
    } finally {
      setSending(false);
    }
  };

  const filteredMessages = useMemo(() => {
    const q = searchTerm.trim().toLowerCase();
    if (!q) return messages;
    return messages.filter((m) => (m.text || "").toLowerCase().includes(q));
  }, [messages, searchTerm]);

  const chatPhotos = useMemo(() => {
    return messages
      .filter((m) => !m.deletedForEveryone && m.messageType === "IMAGE" && isSafeMediaUrl(m.mediaUrl))
      .map((m) => ({
        id: m.id,
        url: m.mediaUrl as string,
        name: m.mediaName || "fotograf.jpg",
        caption: m.text || "",
        senderName: m.senderName || "",
      }));
  }, [messages]);

  const openPhotoLightbox = (msgId: string) => {
    const idx = chatPhotos.findIndex((p) => p.id === msgId);
    if (idx >= 0) {
      setDragOffsetX(0);
      setIsDraggingPhoto(false);
      setLightboxIndex(idx);
    }
  };

  const stepLightbox = (delta: number) => {
    setLightboxIndex((prev) => {
      if (prev === null || chatPhotos.length === 0) return null;
      return Math.max(0, Math.min(chatPhotos.length - 1, prev + delta));
    });
    setDragOffsetX(0);
  };

  useEffect(() => {
    if (lightboxIndex === null) return;
    if (chatPhotos.length === 0) {
      setLightboxIndex(null);
      return;
    }
    if (lightboxIndex >= chatPhotos.length) {
      setLightboxIndex(chatPhotos.length - 1);
    }
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") setLightboxIndex(null);
      else if (e.key === "ArrowLeft") stepLightbox(-1);
      else if (e.key === "ArrowRight") stepLightbox(1);
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [lightboxIndex, chatPhotos.length]);

  const callTarget: PublicProfile | null = !isGroup && otherUid && otherUid !== me.uid
    ? otherProfile || {
        uid: otherUid,
        username: otherSummary?.username || "kullanici",
        usernameLower: (otherSummary?.username || "kullanici").toLowerCase(),
        displayName: otherSummary?.displayName || "Kullanıcı",
        photoUrl: otherSummary?.photoUrl || "",
        privateAccount: false,
        allowMessageWithoutFollow: true,
        onlineNow: false,
        followersCount: 0,
        followingCount: 0,
        accountFrozen: false,
      }
    : null;

  return (
    <div
      className="main-pane"
      onDragOver={(e) => {
        e.preventDefault();
        setDragging(true);
      }}
      onDragLeave={() => setDragging(false)}
      onDrop={(e) => {
        e.preventDefault();
        setDragging(false);
        const file = e.dataTransfer.files?.[0];
        if (!file) return;
        if (file.type.startsWith("image/")) void handleImageFile(file);
        else if (file.type.startsWith("video/")) void handleVideoOrDocFile(file, "VIDEO");
        else void handleVideoOrDocFile(file, "FILE");
      }}
    >
      {dragging ? <div className="drop-overlay">Dosyayı göndermek için bırakın</div> : null}

      <header className="chat-header">
        <button className="icon-btn mobile-back-btn" onClick={onBack} aria-label="Geri">
          <ArrowLeft size={20} />
        </button>
        <Avatar name={title} photoUrl={avatarUrl} size="sm" online={isOtherOnline} />
        <div className="chat-header-info">
          <div className="chat-header-name">{title}</div>
          <div className="chat-header-sub">
            {typingOthers.length > 0
              ? `${typingOthers[0]} yazıyor...`
              : isGroup
                ? `${(chat.memberUids || []).length} üye`
                : isOtherOnline
                  ? "Çevrimiçi"
                  : otherProfile?.username
                    ? `@${otherProfile.username}`
                    : "Çevrimdışı"}
          </div>
        </div>
        {callTarget ? (
          <>
            <button
              className="icon-btn"
              onClick={() => onStartCall(callTarget, false)}
              title="Sesli ara"
              aria-label="Sesli ara"
            >
              <Phone size={18} />
            </button>
            <button
              className="icon-btn"
              onClick={() => onStartCall(callTarget, true)}
              title="Görüntülü ara"
              aria-label="Görüntülü ara"
            >
              <Video size={19} />
            </button>
          </>
        ) : null}
        <button
          className={`icon-btn ${isPinned ? "active" : ""}`}
          onClick={() => void toggleChatFlag(db, chat.id, me.uid, "pinnedByUids", isPinned)}
          title={isPinned ? "Sabitlemeyi kaldır" : "Sohbeti sabitle"}
          aria-label={isPinned ? "Sabitlemeyi kaldır" : "Sohbeti sabitle"}
        >
          <Pin size={17} />
        </button>
        <button
          className={`icon-btn ${searchOpen ? "active" : ""}`}
          onClick={() => {
            setSearchOpen((v) => !v);
            setSearchTerm("");
          }}
          title="Sohbette ara"
          aria-label="Sohbette ara"
        >
          <Search size={18} />
        </button>
      </header>

      {searchOpen ? (
        <div className="search-wrap" style={{ background: "var(--bg-panel)" }}>
          <div className="search-box">
            <Search size={15} color="var(--text-muted)" />
            <input
              placeholder="Mesajlarda ara..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              autoFocus
            />
            <button onClick={() => setSearchOpen(false)} aria-label="Aramayı kapat">
              <X size={15} color="var(--text-muted)" />
            </button>
          </div>
        </div>
      ) : null}

      <div className="messages-area">
        {filteredMessages.map((msg, idx) => {
          const isOut = msg.senderId === me.uid;
          const ms = timestampToMs(msg.createdAt);
          const prevMs = idx > 0 ? timestampToMs(filteredMessages[idx - 1].createdAt) : 0;
          const showDate =
            ms > 0 &&
            (!prevMs || new Date(ms).toDateString() !== new Date(prevMs).toDateString());
          const isRead =
            isOut && (msg.readByUids || []).some((u) => u !== me.uid);
          const isDelivered =
            isOut && (msg.deliveredToUids || []).some((u) => u !== me.uid);
          const isStarred = (msg.starredByUids || []).includes(me.uid);
          const reactionEntries = Object.entries(msg.reactions || {});

          return (
            <div key={msg.id} style={{ display: "flex", flexDirection: "column" }}>
              {showDate ? <div className="date-chip">{formatDateDivider(ms)}</div> : null}
              <div className={`msg-row ${isOut ? "out" : "in"}`}>
                <div className="bubble">
                  {isGroup && !isOut ? (
                    <div className="bubble-sender">{msg.senderName}</div>
                  ) : null}

                  {msg.replyToText ? (
                    <div className="reply-quote">
                      <strong>{msg.replyToSenderName || "Mesaj"}</strong>
                      <div>{msg.replyToText}</div>
                    </div>
                  ) : null}

                  {msg.deletedForEveryone ? (
                    <em style={{ color: "var(--text-muted)" }}>Bu mesaj silindi</em>
                  ) : (
                    <>
                      {msg.messageType === "IMAGE" && isSafeMediaUrl(msg.mediaUrl) ? (
                        <img
                          src={msg.mediaUrl}
                          alt={msg.mediaName || "Fotoğraf"}
                          className="bubble-media-img"
                          onClick={() => openPhotoLightbox(msg.id)}
                        />
                      ) : null}
                      {msg.messageType === "VIDEO" && isSafeMediaUrl(msg.mediaUrl) ? (
                        <video
                          src={msg.mediaUrl}
                          controls
                          className="bubble-media-video"
                        />
                      ) : null}
                      {msg.messageType === "AUDIO" && isSafeMediaUrl(msg.mediaUrl) ? (
                        <VoiceMessagePlayer
                          id={msg.id}
                          src={msg.mediaUrl}
                          durationSec={msg.mediaDurationSec}
                          isOut={isOut}
                        />
                      ) : null}
                      {msg.messageType === "FILE" && isSafeMediaUrl(msg.mediaUrl) ? (
                        <a
                          href={msg.mediaUrl}
                          download={msg.mediaName || "belge"}
                          className="bubble-file"
                        >
                          <FileText size={18} />
                          <span style={{ flex: 1, overflow: "hidden", textOverflow: "ellipsis" }}>
                            {msg.mediaName || "Belge"}
                          </span>
                          <Download size={16} />
                        </a>
                      ) : null}
                      {msg.messageType === "POLL" && msg.pollOptions?.length ? (
                        <ChatPollCard
                          message={msg}
                          myUid={me.uid}
                          onVote={(idx) => void voteChatPoll(db, chat.id, msg, me.uid, idx)}
                        />
                      ) : msg.messageType === "LOCATION" &&
                        typeof msg.locationLat === "number" &&
                        typeof msg.locationLng === "number" ? (
                        <ChatLocationCard message={msg} />
                      ) : msg.messageType === "CALL" ? (
                        <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
                          <Phone size={15} />
                          <span>{msg.text || "Arama"}</span>
                        </div>
                      ) : msg.messageType === "POST_SHARE" ? (
                        <div className="reply-quote">
                          <strong>{msg.sharedPostTitle || "Paylaşılan Gönderi"}</strong>
                          {msg.sharedPostDescription ? <div>{msg.sharedPostDescription}</div> : null}
                        </div>
                      ) : msg.text ? (
                        <div>{msg.text}</div>
                      ) : null}
                    </>
                  )}

                  <div className="bubble-footer">
                    {isStarred ? <Star size={11} fill="currentColor" /> : null}
                    {msg.edited && !msg.deletedForEveryone ? <span>düzenlendi</span> : null}
                    <span>{formatClockTime(ms)}</span>
                    {isOut ? (
                      isRead ? (
                        <CheckCheck size={14} color="#2563eb" />
                      ) : isDelivered ? (
                        <CheckCheck size={14} />
                      ) : (
                        <Check size={14} />
                      )
                    ) : null}
                  </div>
                </div>

                {reactionEntries.length > 0 ? (
                  <div className="reaction-strip">
                    {Object.entries(
                      reactionEntries.reduce<Record<string, number>>((acc, [, emoji]) => {
                        acc[emoji] = (acc[emoji] || 0) + 1;
                        return acc;
                      }, {})
                    ).map(([emoji, count]) => (
                      <button
                        key={emoji}
                        className="reaction-chip"
                        onClick={() => void toggleMessageReaction(db, chat.id, msg, me.uid, emoji)}
                      >
                        {emoji} {count > 1 ? count : ""}
                      </button>
                    ))}
                  </div>
                ) : null}

                {!msg.deletedForEveryone ? (
                  <div className="msg-actions">
                    <button
                      className="icon-btn"
                      style={{ width: 28, height: 28, minWidth: 28 }}
                      title="Yanıtla"
                      onClick={() => {
                        setReplyTo(msg);
                        setEditingMsg(null);
                      }}
                    >
                      <Reply size={13} />
                    </button>
                    <button
                      className="icon-btn"
                      style={{ width: 28, height: 28, minWidth: 28 }}
                      title="Beğen"
                      onClick={() => void toggleMessageReaction(db, chat.id, msg, me.uid, "❤️")}
                    >
                      <Smile size={13} />
                    </button>
                    <button
                      className="icon-btn"
                      style={{ width: 28, height: 28, minWidth: 28 }}
                      title="Yıldızla"
                      onClick={() => void toggleStarMessage(db, chat.id, msg, me.uid)}
                    >
                      <Star size={13} fill={isStarred ? "currentColor" : "none"} />
                    </button>
                    {isOut && msg.messageType === "TEXT" ? (
                      <button
                        className="icon-btn"
                        style={{ width: 28, height: 28, minWidth: 28 }}
                        title="Düzenle"
                        onClick={() => {
                          setEditingMsg(msg);
                          setReplyTo(null);
                          setText(msg.text);
                        }}
                      >
                        <FileText size={13} />
                      </button>
                    ) : null}
                    <button
                      className="icon-btn"
                      style={{ width: 28, height: 28, minWidth: 28, color: "var(--danger)" }}
                      title={isOut ? "Herkesten sil" : "Benden sil"}
                      onClick={() =>
                        isOut
                          ? void deleteMessageForEveryone(db, chat.id, msg.id)
                          : void deleteMessageForMe(db, chat.id, msg.id, me.uid)
                      }
                    >
                      <Trash2 size={13} />
                    </button>
                  </div>
                ) : null}
              </div>
            </div>
          );
        })}
        <div ref={endRef} />
      </div>

      <div className="composer-wrap">
        {uploadError ? (
          <div className="alert alert-error" style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <span>{uploadError}</span>
            <button onClick={() => setUploadError(null)}><X size={15} /></button>
          </div>
        ) : null}

        {replyTo ? (
          <div className="reply-banner">
            <div>
              <strong>{replyTo.senderName}</strong>: {(replyTo.text || "Medya").slice(0, 80)}
            </div>
            <button onClick={() => setReplyTo(null)} aria-label="Yanıtı iptal et">
              <X size={16} />
            </button>
          </div>
        ) : null}

        {editingMsg ? (
          <div className="reply-banner">
            <span>Mesaj düzenleniyor</span>
            <button
              onClick={() => {
                setEditingMsg(null);
                setText("");
              }}
              aria-label="Düzenlemeyi iptal et"
            >
              <X size={16} />
            </button>
          </div>
        ) : null}

        {emojiOpen ? (
          <div className="emoji-popover">
            {QUICK_EMOJIS.map((em) => (
              <button
                key={em}
                className="emoji-btn"
                onClick={() => setText((prev) => prev + em)}
              >
                {em}
              </button>
            ))}
          </div>
        ) : null}

        {voiceDraft ? (
          <VoicePreviewTrim
            blob={voiceDraft.blob}
            initialDurationSec={voiceDraft.durationSec}
            sending={sending}
            onDiscard={() => {
              setVoiceDraft(null);
              setUploadError(null);
            }}
            onSend={(s, e, total) => void handleSendVoiceDraft(s, e, total)}
          />
        ) : (
        <div className="composer-row">
          <button
            className={`icon-btn ${emojiOpen ? "active" : ""}`}
            onClick={() => setEmojiOpen((v) => !v)}
            title="Emoji"
            aria-label="Emoji"
          >
            <Smile size={20} />
          </button>
          <button
            className="icon-btn"
            onClick={() => imgInputRef.current?.click()}
            title="Fotoğraf gönder"
            aria-label="Fotoğraf gönder"
          >
            <ImageIcon size={20} />
          </button>
          <button
            className="icon-btn"
            onClick={() => videoInputRef.current?.click()}
            title="Video gönder"
            aria-label="Video gönder"
          >
            <Video size={20} />
          </button>
          <button
            className="icon-btn"
            onClick={() => fileInputRef.current?.click()}
            title="Belge gönder"
            aria-label="Belge gönder"
          >
            <Paperclip size={19} />
          </button>
          <button
            className="icon-btn"
            onClick={() => setShowPollModal(true)}
            title="Anket oluştur"
            aria-label="Anket oluştur"
          >
            <BarChart2 size={19} />
          </button>
          <button
            className="icon-btn"
            onClick={() => setShowLocationModal(true)}
            title="Konum paylaş"
            aria-label="Konum paylaş"
          >
            <MapPin size={19} />
          </button>

          <input
            ref={imgInputRef}
            type="file"
            accept="image/*"
            hidden
            onChange={(e) => {
              const f = e.target.files?.[0];
              if (f) void handleImageFile(f);
              e.target.value = "";
            }}
          />
          <input
            ref={videoInputRef}
            type="file"
            accept="video/*"
            hidden
            onChange={(e) => {
              const f = e.target.files?.[0];
              if (f) void handleVideoOrDocFile(f, "VIDEO");
              e.target.value = "";
            }}
          />
          <input
            ref={fileInputRef}
            type="file"
            hidden
            onChange={(e) => {
              const f = e.target.files?.[0];
              if (f) void handleVideoOrDocFile(f, "FILE");
              e.target.value = "";
            }}
          />

          <textarea
            className="composer-input"
            rows={1}
            placeholder={recording ? `Ses kaydediliyor... ${recordSec} sn` : "Bir mesaj yazın..."}
            value={text}
            onChange={(e) => handleTyping(e.target.value)}
            onKeyDown={(e) => {
              if (enterToSend && e.key === "Enter" && !e.shiftKey) {
                e.preventDefault();
                void handleSend();
              }
            }}
          />

          {text.trim() ? (
            <button
              className="btn btn-primary"
              style={{ borderRadius: 999, padding: "0 16px", height: 42 }}
              onClick={() => void handleSend()}
              disabled={sending}
              aria-label="Gönder"
            >
              <Send size={18} />
            </button>
          ) : (
            <button
              className={`icon-btn ${recording ? "active" : ""}`}
              style={recording ? { background: "var(--danger)", color: "#fff" } : undefined}
              onClick={() => void toggleRecording()}
              title={recording ? "Kaydı durdur ve düzenle" : "Sesli mesaj kaydet"}
              aria-label={recording ? "Kaydı durdur ve düzenle" : "Sesli mesaj kaydet"}
            >
              {recording ? <Square size={16} /> : <Mic size={20} />}
            </button>
          )}
        </div>
        )}
      </div>

      {lightboxIndex !== null && chatPhotos[lightboxIndex] ? (
        (() => {
          const activePhoto = chatPhotos[lightboxIndex];
          const canPrev = lightboxIndex > 0;
          const canNext = lightboxIndex < chatPhotos.length - 1;
          const hasMany = chatPhotos.length > 1;

          const finishDrag = (clientX: number) => {
            if (dragStartXRef.current === null) return;
            const deltaX = clientX - dragStartXRef.current;
            const elapsed = Math.max(1, Date.now() - dragStartTimeRef.current);
            const velocity = Math.abs(deltaX) / elapsed;
            const shouldSwitch = Math.abs(deltaX) > 64 || (Math.abs(deltaX) > 28 && velocity > 0.35);
            if (shouldSwitch) {
              if (deltaX < 0 && canNext) stepLightbox(1);
              else if (deltaX > 0 && canPrev) stepLightbox(-1);
            }
            dragStartXRef.current = null;
            setIsDraggingPhoto(false);
            setDragOffsetX(0);
          };

          return (
            <div
              className="lightbox-overlay"
              role="dialog"
              aria-modal="true"
              aria-label="Fotoğraf görüntüleyici"
              onClick={() => {
                if (!dragMovedRef.current) setLightboxIndex(null);
                dragMovedRef.current = false;
              }}
            >
              <div className="lightbox-topbar" onClick={(e) => e.stopPropagation()}>
                <div className="lightbox-counter">
                  {hasMany ? `${lightboxIndex + 1} / ${chatPhotos.length}` : activePhoto.senderName || "Fotoğraf"}
                </div>
                <div className="lightbox-actions">
                  <a
                    href={activePhoto.url}
                    download={activePhoto.name}
                    className="lightbox-icon-btn"
                    title="İndir"
                    aria-label="Fotoğrafı indir"
                  >
                    <Download size={19} />
                  </a>
                  <button
                    className="lightbox-icon-btn"
                    onClick={() => setLightboxIndex(null)}
                    title="Kapat"
                    aria-label="Kapat"
                  >
                    <X size={21} />
                  </button>
                </div>
              </div>

              <div
                className="lightbox-stage"
                onClick={(e) => e.stopPropagation()}
                onPointerDown={(e) => {
                  if (e.button !== 0 && e.pointerType === "mouse") return;
                  dragStartXRef.current = e.clientX;
                  dragStartTimeRef.current = Date.now();
                  dragMovedRef.current = false;
                  setIsDraggingPhoto(true);
                  e.currentTarget.setPointerCapture(e.pointerId);
                }}
                onPointerMove={(e) => {
                  if (dragStartXRef.current === null) return;
                  const deltaX = e.clientX - dragStartXRef.current;
                  if (Math.abs(deltaX) > 6) dragMovedRef.current = true;
                  const resisted =
                    (deltaX > 0 && !canPrev) || (deltaX < 0 && !canNext)
                      ? deltaX * 0.25
                      : deltaX;
                  setDragOffsetX(resisted);
                }}
                onPointerUp={(e) => finishDrag(e.clientX)}
                onPointerCancel={(e) => finishDrag(e.clientX)}
              >
                {hasMany && canPrev ? (
                  <button
                    className="lightbox-nav-btn prev"
                    onClick={(e) => {
                      e.stopPropagation();
                      stepLightbox(-1);
                    }}
                    aria-label="Önceki fotoğraf"
                  >
                    <ChevronLeft size={26} />
                  </button>
                ) : null}

                <img
                  key={activePhoto.id}
                  src={activePhoto.url}
                  alt={activePhoto.name}
                  draggable={false}
                  className="lightbox-img"
                  style={{
                    transform: `translate3d(${dragOffsetX}px, 0, 0)`,
                    transition: isDraggingPhoto ? "none" : "transform 0.22s ease-out",
                    cursor: isDraggingPhoto ? "grabbing" : hasMany ? "grab" : "default",
                  }}
                />

                {hasMany && canNext ? (
                  <button
                    className="lightbox-nav-btn next"
                    onClick={(e) => {
                      e.stopPropagation();
                      stepLightbox(1);
                    }}
                    aria-label="Sonraki fotoğraf"
                  >
                    <ChevronRight size={26} />
                  </button>
                ) : null}
              </div>

              <div className="lightbox-bottom" onClick={(e) => e.stopPropagation()}>
                {activePhoto.caption ? (
                  <div className="lightbox-caption">{activePhoto.caption}</div>
                ) : null}
                {hasMany ? (
                  <div className="lightbox-thumbs">
                    {chatPhotos.map((p, idx) => (
                      <button
                        key={p.id}
                        className={`lightbox-thumb ${idx === lightboxIndex ? "active" : ""}`}
                        onClick={() => {
                          setDragOffsetX(0);
                          setLightboxIndex(idx);
                        }}
                        aria-label={`Fotoğraf ${idx + 1}`}
                      >
                        <img src={p.url} alt="" draggable={false} />
                      </button>
                    ))}
                  </div>
                ) : null}
              </div>
            </div>
          );
        })()
      ) : null}
      {showPollModal ? (
        <PollComposerModal
          onClose={() => setShowPollModal(false)}
          onSubmit={async (question, options, allowMultiple) => {
            await sendPollMessage(db, chat, me, { question, options, allowMultiple });
            setShowPollModal(false);
          }}
        />
      ) : null}

      {showLocationModal ? (
        <LocationShareModal
          onClose={() => setShowLocationModal(false)}
          onSubmit={async (lat, lng, title, address) => {
            await sendLocationMessage(db, chat, me, { lat, lng, title, address });
            setShowLocationModal(false);
          }}
        />
      ) : null}
    </div>
  );
}

function ChatPollCard({
  message,
  myUid,
  onVote,
}: {
  message: ChatMessage;
  myUid: string;
  onVote: (optionIndex: number) => void;
}) {
  const options = message.pollOptions || [];
  const votes = message.pollVotes || {};
  const mySelected = new Set(
    (votes[myUid] || "")
      .split(",")
      .map((s) => s.trim())
      .filter(Boolean)
      .map((s) => Number.parseInt(s, 10))
  );

  const counts = options.map(() => 0);
  let totalVotes = 0;
  for (const val of Object.values(votes)) {
    const picked = val
      .split(",")
      .map((s) => Number.parseInt(s.trim(), 10))
      .filter((n) => Number.isInteger(n) && n >= 0 && n < options.length);
    for (const idx of picked) {
      counts[idx] += 1;
      totalVotes += 1;
    }
  }
  const voterCount = Object.keys(votes).length;

  return (
    <div className="poll-card">
      <div className="poll-header">
        <BarChart2 size={15} />
        <span>{message.pollQuestion || message.text}</span>
      </div>
      <div className="poll-meta">
        {message.pollAllowMultiple ? "Çoklu seçim" : "Tek seçim"} • {voterCount} oy veren
      </div>
      <div className="poll-options">
        {options.map((opt, idx) => {
          const pct = totalVotes > 0 ? Math.round((counts[idx] / totalVotes) * 100) : 0;
          const selected = mySelected.has(idx);
          return (
            <button
              key={idx}
              type="button"
              className={`poll-option-btn ${selected ? "selected" : ""}`}
              onClick={() => onVote(idx)}
            >
              <span className="poll-option-fill" style={{ width: `${pct}%` }} />
              <span className="poll-option-label">
                {selected ? <Check size={14} /> : null}
                <span>{opt}</span>
              </span>
              <span className="poll-option-count">
                {counts[idx]} ({pct}%)
              </span>
            </button>
          );
        })}
      </div>
    </div>
  );
}

function ChatLocationCard({ message }: { message: ChatMessage }) {
  const lat = Number(message.locationLat || 0);
  const lng = Number(message.locationLng || 0);
  const osmUrl = `https://www.openstreetmap.org/?mlat=${lat}&mlon=${lng}#map=16/${lat}/${lng}`;
  const gmapsUrl = `https://www.google.com/maps/search/?api=1&query=${lat},${lng}`;

  return (
    <div className="location-card">
      <div className="location-card-top">
        <div className="location-pin-badge">
          <MapPin size={18} />
        </div>
        <div style={{ minWidth: 0, flex: 1 }}>
          <strong style={{ fontSize: 13.5, display: "block" }}>
            {message.locationTitle || "Paylaşılan Konum"}
          </strong>
          <span style={{ fontSize: 12, color: "var(--text-muted)", wordBreak: "break-word" }}>
            {message.locationAddress || `${lat.toFixed(5)}, ${lng.toFixed(5)}`}
          </span>
        </div>
      </div>
      <div className="location-coords">
        {lat.toFixed(5)}, {lng.toFixed(5)}
      </div>
      <div className="location-links">
        <a href={gmapsUrl} target="_blank" rel="noopener noreferrer" className="location-link-btn">
          <ExternalLink size={13} /> Google Haritalar
        </a>
        <a href={osmUrl} target="_blank" rel="noopener noreferrer" className="location-link-btn">
          <Navigation size={13} /> OpenStreetMap
        </a>
      </div>
    </div>
  );
}

function PollComposerModal({
  onClose,
  onSubmit,
}: {
  onClose: () => void;
  onSubmit: (question: string, options: string[], allowMultiple: boolean) => Promise<void>;
}) {
  const [question, setQuestion] = useState("");
  const [options, setOptions] = useState<string[]>(["", ""]);
  const [allowMultiple, setAllowMultiple] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (ev: React.FormEvent) => {
    ev.preventDefault();
    const cleanOpts = options.map((o) => o.trim()).filter(Boolean);
    if (!question.trim() || cleanOpts.length < 2) {
      setError("Lütfen bir soru ve en az 2 seçenek girin.");
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await onSubmit(question, cleanOpts, allowMultiple);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Anket oluşturulamadı.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3>Yeni Anket Oluştur</h3>
          <button className="icon-btn" onClick={onClose} aria-label="Kapat">
            <X size={18} />
          </button>
        </div>
        <form onSubmit={handleSubmit} style={{ display: "flex", flexDirection: "column", gap: 12 }}>
          <div className="field">
            <label>Soru</label>
            <input
              className="input"
              placeholder="Örn: Akşam nerede buluşalım?"
              value={question}
              onChange={(e) => setQuestion(e.target.value)}
              maxLength={300}
              required
            />
          </div>
          <div className="field">
            <label>Seçenekler</label>
            <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
              {options.map((opt, idx) => (
                <div key={idx} style={{ display: "flex", gap: 6 }}>
                  <input
                    className="input"
                    placeholder={`Seçenek ${idx + 1}`}
                    value={opt}
                    maxLength={120}
                    onChange={(e) => {
                      const val = e.target.value;
                      setOptions((prev) => prev.map((item, i) => (i === idx ? val : item)));
                    }}
                  />
                  {options.length > 2 ? (
                    <button
                      type="button"
                      className="icon-btn"
                      onClick={() => setOptions((prev) => prev.filter((_, i) => i !== idx))}
                      aria-label="Seçeneği sil"
                    >
                      <X size={16} />
                    </button>
                  ) : null}
                </div>
              ))}
              {options.length < 10 ? (
                <button
                  type="button"
                  className="btn btn-secondary"
                  style={{ width: "fit-content" }}
                  onClick={() => setOptions((prev) => [...prev, ""])}
                >
                  <Plus size={15} /> Seçenek Ekle
                </button>
              ) : null}
            </div>
          </div>
          <label className="setting-row" style={{ cursor: "pointer" }}>
            <span style={{ fontSize: 13.5 }}>Birden fazla seçime izin ver</span>
            <input
              type="checkbox"
              checked={allowMultiple}
              onChange={(e) => setAllowMultiple(e.target.checked)}
            />
          </label>
          {error ? <div className="alert alert-error">{error}</div> : null}
          <button type="submit" className="btn btn-primary" disabled={busy}>
            <BarChart2 size={16} /> {busy ? "Gönderiliyor..." : "Anketi Gönder"}
          </button>
        </form>
      </div>
    </div>
  );
}

function LocationShareModal({
  onClose,
  onSubmit,
}: {
  onClose: () => void;
  onSubmit: (lat: number, lng: number, title: string, address: string) => Promise<void>;
}) {
  const [title, setTitle] = useState("Konumum");
  const [address, setAddress] = useState("");
  const [latStr, setLatStr] = useState("");
  const [lngStr, setLngStr] = useState("");
  const [accuracy, setAccuracy] = useState<number | null>(null);
  const [locating, setLocating] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleUseGps = () => {
    if (!("geolocation" in navigator)) {
      setError("Tarayıcınız konum özelliğini desteklemiyor. Koordinatları elle girebilirsiniz.");
      return;
    }
    setLocating(true);
    setError(null);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setLatStr(pos.coords.latitude.toFixed(6));
        setLngStr(pos.coords.longitude.toFixed(6));
        setAccuracy(Math.round(pos.coords.accuracy));
        if (!address.trim()) {
          setAddress(`${pos.coords.latitude.toFixed(5)}, ${pos.coords.longitude.toFixed(5)}`);
        }
        setLocating(false);
      },
      () => {
        setError("Konum izni alınamadı. Tarayıcı izinlerini kontrol edin veya elle girin.");
        setLocating(false);
      },
      { enableHighAccuracy: true, timeout: 10000 }
    );
  };

  const handleSubmit = async (ev: React.FormEvent) => {
    ev.preventDefault();
    const lat = Number.parseFloat(latStr);
    const lng = Number.parseFloat(lngStr);
    if (!Number.isFinite(lat) || !Number.isFinite(lng) || lat < -90 || lat > 90 || lng < -180 || lng > 180) {
      setError("Geçerli enlem (-90..90) ve boylam (-180..180) değerleri girin.");
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await onSubmit(lat, lng, title.trim() || "Konum", address.trim() || `${lat.toFixed(5)}, ${lng.toFixed(5)}`);
    } catch {
      setError("Konum gönderilemedi.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3>Konum Paylaş</h3>
          <button className="icon-btn" onClick={onClose} aria-label="Kapat">
            <X size={18} />
          </button>
        </div>
        <form onSubmit={handleSubmit} style={{ display: "flex", flexDirection: "column", gap: 12 }}>
          <button
            type="button"
            className="btn btn-secondary"
            onClick={handleUseGps}
            disabled={locating}
          >
            <Navigation size={16} />
            {locating ? "Konum alınıyor..." : "Mevcut Konumumu Al"}
          </button>
          {accuracy !== null ? (
            <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
              Konum hassasiyeti: yaklaşık ±{accuracy} metre
            </div>
          ) : null}
          <div className="field">
            <label>Başlık</label>
            <input className="input" value={title} onChange={(e) => setTitle(e.target.value)} maxLength={160} />
          </div>
          <div className="field">
            <label>Adres / Not (isteğe bağlı)</label>
            <input className="input" value={address} onChange={(e) => setAddress(e.target.value)} maxLength={300} />
          </div>
          <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 8 }}>
            <div className="field">
              <label>Enlem (Lat)</label>
              <input
                className="input"
                placeholder="41.0082"
                value={latStr}
                onChange={(e) => setLatStr(e.target.value)}
                required
              />
            </div>
            <div className="field">
              <label>Boylam (Lng)</label>
              <input
                className="input"
                placeholder="28.9784"
                value={lngStr}
                onChange={(e) => setLngStr(e.target.value)}
                required
              />
            </div>
          </div>
          {error ? <div className="alert alert-error">{error}</div> : null}
          <button type="submit" className="btn btn-primary" disabled={busy}>
            <MapPin size={16} /> {busy ? "Gönderiliyor..." : "Konumu Gönder"}
          </button>
        </form>
      </div>
    </div>
  );
}
