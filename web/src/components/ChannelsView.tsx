import { useEffect, useRef, useState } from "react";
import type { Firestore } from "firebase/firestore";
import {
  ArrowLeft,
  Bell,
  BellOff,
  Image as ImageIcon,
  Megaphone,
  Send,
  Shield,
  Trash2,
  Users,
  X,
} from "lucide-react";
import {
  createChannel,
  deleteChannelMessage,
  observeChannelMessages,
  sendChannelMessage,
  toggleChannelReaction,
  toggleChannelSubscription,
} from "../services/socialService";
import type { Channel, ChannelMessage, PublicProfile } from "../types";
import {
  compressImageToDataUrl,
  formatClockTime,
  formatDateDivider,
  isSafeMediaUrl,
  timestampToMs,
} from "../utils/media";
import { Avatar } from "./Avatar";

const CHANNEL_REACTIONS = ["👍", "❤️", "🔥", "👏", "😮"];

interface ChannelDetailPaneProps {
  db: Firestore;
  me: PublicProfile;
  channel: Channel;
  isSubscribed: boolean;
  onBack: () => void;
}

export function ChannelDetailPane({
  db,
  me,
  channel,
  isSubscribed,
  onBack,
}: ChannelDetailPaneProps) {
  const [messages, setMessages] = useState<ChannelMessage[]>([]);
  const [text, setText] = useState("");
  const [pendingImg, setPendingImg] = useState<string | null>(null);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const endRef = useRef<HTMLDivElement | null>(null);
  const imgRef = useRef<HTMLInputElement | null>(null);

  const isAdmin =
    channel.ownerUid === me.uid || (channel.adminUids || []).includes(me.uid);

  useEffect(() => {
    const unsub = observeChannelMessages(db, channel.id, setMessages);
    return () => unsub();
  }, [channel.id, db]);

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages.length, channel.id]);

  const handlePickImage = async (file: File) => {
    setError(null);
    try {
      const url = await compressImageToDataUrl(file, 1080, 320_000);
      setPendingImg(url);
    } catch {
      setError("Görsel yüklenemedi.");
    }
  };

  const handleSend = async (ev: React.FormEvent) => {
    ev.preventDefault();
    if ((!text.trim() && !pendingImg) || sending) return;
    setSending(true);
    setError(null);
    try {
      await sendChannelMessage(db, channel, me, {
        text,
        mediaUrl: pendingImg || undefined,
      });
      setText("");
      setPendingImg(null);
    } catch {
      setError("Kanal mesajı gönderilemedi.");
    } finally {
      setSending(false);
    }
  };

  return (
    <div className="main-pane">
      <header className="chat-header">
        <button className="icon-btn mobile-back-btn" onClick={onBack} aria-label="Geri">
          <ArrowLeft size={20} />
        </button>
        <Avatar name={channel.name} photoUrl={channel.photoUrl} size="sm" />
        <div className="chat-header-info">
          <div className="chat-header-name" style={{ display: "flex", alignItems: "center", gap: 6 }}>
            {channel.name}
            {isAdmin ? (
              <span className="admin-chip">
                <Shield size={11} /> Yönetici
              </span>
            ) : null}
          </div>
          <div className="chat-header-sub">
            <Users size={12} style={{ verticalAlign: "middle", marginRight: 4 }} />
            {channel.subscribersCount || 0} abone
            {channel.description ? ` • ${channel.description}` : ""}
          </div>
        </div>
        <button
          type="button"
          className={`btn ${isSubscribed ? "btn-secondary" : "btn-primary"}`}
          style={{ minHeight: 36, padding: "6px 12px" }}
          onClick={() => void toggleChannelSubscription(db, me.uid, channel, isSubscribed)}
        >
          {isSubscribed ? <BellOff size={15} /> : <Bell size={15} />}
          {isSubscribed ? "Takibi Bırak" : "Takip Et"}
        </button>
      </header>

      <div className="messages-area">
        {messages.length === 0 ? (
          <div className="empty-pane">
            <Megaphone size={40} color="var(--primary)" />
            <p style={{ fontSize: 14, color: "var(--text-muted)" }}>
              Bu kanalda henüz paylaşım yok.
            </p>
          </div>
        ) : (
          messages.map((msg, idx) => {
            const ms = timestampToMs(msg.createdAt);
            const prevMs = idx > 0 ? timestampToMs(messages[idx - 1].createdAt) : 0;
            const showDate =
              ms > 0 && (!prevMs || new Date(ms).toDateString() !== new Date(prevMs).toDateString());
            return (
              <div key={msg.id} style={{ display: "flex", flexDirection: "column" }}>
                {showDate ? <div className="date-chip">{formatDateDivider(ms)}</div> : null}
                <div className="channel-card">
                  <div className="channel-card-head">
                    <span className="bubble-sender">
                      {msg.senderDisplayLabel || channel.name}
                    </span>
                    <div style={{ display: "flex", alignItems: "center", gap: 6 }}>
                      <span className="row-time">{formatClockTime(ms)}</span>
                      {isAdmin ? (
                        <button
                          type="button"
                          className="icon-btn"
                          style={{ width: 28, height: 28, minWidth: 28, color: "var(--danger)" }}
                          title="Mesajı sil"
                          onClick={() => void deleteChannelMessage(db, channel.id, msg.id)}
                        >
                          <Trash2 size={14} />
                        </button>
                      ) : null}
                    </div>
                  </div>
                  {isSafeMediaUrl(msg.mediaUrl) ? (
                    <img src={msg.mediaUrl} alt={msg.mediaName || "Kanal görseli"} className="bubble-media-img" />
                  ) : null}
                  {msg.text ? <div className="channel-card-text">{msg.text}</div> : null}
                  <div className="reaction-strip">
                    {CHANNEL_REACTIONS.map((emoji) => {
                      const count = msg.reactionCounts?.[emoji] || 0;
                      return (
                        <button
                          key={emoji}
                          type="button"
                          className={`reaction-chip ${count > 0 ? "active" : ""}`}
                          onClick={() => void toggleChannelReaction(db, channel.id, msg, me.uid, emoji)}
                        >
                          {emoji} {count > 0 ? count : ""}
                        </button>
                      );
                    })}
                  </div>
                </div>
              </div>
            );
          })
        )}
        <div ref={endRef} />
      </div>

      {isAdmin ? (
        <form className="composer-wrap" onSubmit={handleSend}>
          {error ? <div className="alert alert-error">{error}</div> : null}
          {pendingImg ? (
            <div className="pending-media-strip">
              <img src={pendingImg} alt="Önizleme" />
              <button type="button" className="icon-btn" onClick={() => setPendingImg(null)}>
                <X size={16} />
              </button>
            </div>
          ) : null}
          <div className="composer-row">
            <button
              type="button"
              className="icon-btn"
              onClick={() => imgRef.current?.click()}
              title="Görsel ekle"
              aria-label="Görsel ekle"
            >
              <ImageIcon size={20} />
            </button>
            <input
              ref={imgRef}
              type="file"
              accept="image/*"
              hidden
              onChange={(e) => {
                const f = e.target.files?.[0];
                if (f) void handlePickImage(f);
                e.target.value = "";
              }}
            />
            <textarea
              className="composer-input"
              rows={1}
              placeholder="Kanala duyuru yazın..."
              value={text}
              onChange={(e) => setText(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === "Enter" && !e.shiftKey) {
                  e.preventDefault();
                  void handleSend(e);
                }
              }}
            />
            <button
              type="submit"
              className="btn btn-primary"
              style={{ borderRadius: 999, padding: "0 16px", height: 42 }}
              disabled={sending || (!text.trim() && !pendingImg)}
              aria-label="Gönder"
            >
              <Send size={18} />
            </button>
          </div>
        </form>
      ) : (
        <div className="composer-wrap" style={{ textAlign: "center", fontSize: 13, color: "var(--text-muted)" }}>
          Bu kanalda yalnızca yöneticiler paylaşım yapabilir.
        </div>
      )}
    </div>
  );
}

export function CreateChannelModal({
  db,
  me,
  onClose,
  onCreated,
}: {
  db: Firestore;
  me: PublicProfile;
  onClose: () => void;
  onCreated: (channelId: string) => void;
}) {
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [showInSuggestions, setShowInSuggestions] = useState(true);
  const [senderDisplayMode, setSenderDisplayMode] = useState<"HIDDEN" | "CUSTOM" | "ADMIN_NAME">("ADMIN_NAME");
  const [customSenderName, setCustomSenderName] = useState("");
  const [photoUrl, setPhotoUrl] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (ev: React.FormEvent) => {
    ev.preventDefault();
    if (!name.trim()) return;
    setBusy(true);
    setError(null);
    try {
      const id = await createChannel(db, me, {
        name,
        description,
        photoUrl: photoUrl || undefined,
        showInSuggestions,
        senderDisplayMode,
        customSenderName,
      });
      onCreated(id);
    } catch {
      setError("Kanal oluşturulamadı.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3>Yeni Kanal Oluştur</h3>
          <button className="icon-btn" onClick={onClose} aria-label="Kapat">
            <X size={18} />
          </button>
        </div>
        <form onSubmit={handleSubmit} style={{ display: "flex", flexDirection: "column", gap: 12 }}>
          <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
            <Avatar name={name || "Kanal"} photoUrl={photoUrl} />
            <label className="btn btn-secondary" style={{ minHeight: 36, padding: "6px 12px", cursor: "pointer" }}>
              <ImageIcon size={15} /> Logo Seç
              <input
                type="file"
                accept="image/*"
                hidden
                onChange={(e) => {
                  const f = e.target.files?.[0];
                  if (f) {
                    void compressImageToDataUrl(f, 512, 180_000).then(setPhotoUrl).catch(() => {});
                  }
                }}
              />
            </label>
          </div>
          <div className="field">
            <label>Kanal adı</label>
            <input className="input" value={name} onChange={(e) => setName(e.target.value)} required maxLength={80} />
          </div>
          <div className="field">
            <label>Açıklama</label>
            <textarea className="textarea" rows={2} value={description} onChange={(e) => setDescription(e.target.value)} maxLength={400} />
          </div>
          <div className="field">
            <label>Gönderen görünümü</label>
            <select
              className="select"
              value={senderDisplayMode}
              onChange={(e) => setSenderDisplayMode(e.target.value as "HIDDEN" | "CUSTOM" | "ADMIN_NAME")}
            >
              <option value="ADMIN_NAME">Yönetici adını göster</option>
              <option value="HIDDEN">Gizle (kanal adı)</option>
              <option value="CUSTOM">Özel etiket</option>
            </select>
          </div>
          {senderDisplayMode === "CUSTOM" ? (
            <div className="field">
              <label>Özel gönderen adı</label>
              <input className="input" value={customSenderName} onChange={(e) => setCustomSenderName(e.target.value)} maxLength={60} />
            </div>
          ) : null}
          <label className="setting-row" style={{ cursor: "pointer" }}>
            <span style={{ fontSize: 13.5 }}>Önerilen kanallarda göster</span>
            <input
              type="checkbox"
              checked={showInSuggestions}
              onChange={(e) => setShowInSuggestions(e.target.checked)}
            />
          </label>
          {error ? <div className="alert alert-error">{error}</div> : null}
          <button className="btn btn-primary" type="submit" disabled={busy || !name.trim()}>
            {busy ? "Oluşturuluyor..." : "Kanalı Oluştur"}
          </button>
        </form>
      </div>
    </div>
  );
}
