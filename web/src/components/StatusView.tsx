import { useEffect, useMemo, useState } from "react";
import type { Firestore } from "firebase/firestore";
import { ArrowLeft, CornerDownRight, Eye, Heart, Image as ImageIcon, Plus, Send, X } from "lucide-react";
import {
  addStatusComment,
  createStatusStory,
  markStatusViewed,
  observeStatusComments,
  toggleStatusLike,
  voteStatusPoll,
} from "../services/socialService";
import type { PublicProfile, StatusComment, StatusStory } from "../types";
import {
  compressImageToDataUrl,
  MAX_STATUS_MEDIA_CHARS,
  formatRelativeTime,
  isSafeMediaUrl,
  timestampToMs,
} from "../utils/media";
import { Avatar } from "./Avatar";

const BG_SWATCHES = ["#1E3A8A", "#0F172A", "#0369A1", "#334155", "#1D4ED8", "#0E7490"];

interface StatusViewerProps {
  db: Firestore;
  me: PublicProfile;
  story: StatusStory;
  onBack: () => void;
}

export function StatusViewerPane({ db, me, story, onBack }: StatusViewerProps) {
  const [comments, setComments] = useState<StatusComment[]>([]);
  const [commentText, setCommentText] = useState("");
  const [replyTarget, setReplyTarget] = useState<StatusComment | null>(null);
  const [liked, setLiked] = useState(false);

  const isOwner = story.authorUid === me.uid;

  useEffect(() => {
    void markStatusViewed(db, story, me);
    const unsub = observeStatusComments(db, story.id, setComments);
    return () => unsub();
  }, [db, story.id, me.uid]);

  useEffect(() => {
    setReplyTarget(null);
    setCommentText("");
  }, [story.id]);

  const commentThreads = useMemo(() => {
    const byId = new Map<string, StatusComment>();
    for (const c of comments) byId.set(c.id, c);

    const resolveRootId = (comment: StatusComment): string => {
      let current: StatusComment | undefined = comment;
      const visited = new Set<string>();
      while (current) {
        if (visited.has(current.id)) return current.id;
        visited.add(current.id);
        const parentId = current.parentCommentId || current.replyToCommentId;
        if (!parentId || !byId.has(parentId)) return current.id;
        current = byId.get(parentId);
      }
      return comment.id;
    };

    const roots: StatusComment[] = [];
    const repliesMap = new Map<string, StatusComment[]>();

    for (const c of comments) {
      const rootId = resolveRootId(c);
      if (rootId === c.id) {
        roots.push(c);
      } else {
        const list = repliesMap.get(rootId) || [];
        list.push(c);
        repliesMap.set(rootId, list);
      }
    }

    return roots.map((root) => ({
      root,
      replies: repliesMap.get(root.id) || [],
    }));
  }, [comments]);

  const findRootIdForReply = (target: StatusComment): string => {
    const byId = new Map<string, StatusComment>();
    for (const c of comments) byId.set(c.id, c);
    let current: StatusComment | undefined = target;
    const visited = new Set<string>();
    while (current) {
      if (visited.has(current.id)) return current.id;
      visited.add(current.id);
      const parentId = current.parentCommentId || current.replyToCommentId;
      if (!parentId || !byId.has(parentId)) return current.id;
      current = byId.get(parentId);
    }
    return target.id;
  };

  const handleLike = async () => {
    const next = !liked;
    setLiked(next);
    try {
      await toggleStatusLike(db, story, me, !next);
    } catch {
      setLiked(!next);
    }
  };

  const handleComment = async (ev: React.FormEvent) => {
    ev.preventDefault();
    if (!commentText.trim()) return;
    const replyPayload = replyTarget
      ? {
          parentCommentId: findRootIdForReply(replyTarget),
          replyToCommentId: replyTarget.id,
          replyToUsername: replyTarget.commenterUsername || replyTarget.commenterDisplayName || "kullanici",
        }
      : undefined;
    await addStatusComment(db, story, me, commentText, replyPayload);
    setCommentText("");
    setReplyTarget(null);
  };

  const myVote = story.pollVotes?.[me.uid];

  return (
    <div className="main-pane" style={{ background: "var(--bg-app)" }}>
      <header className="chat-header">
        <button className="icon-btn mobile-back-btn" onClick={onBack} aria-label="Geri">
          <ArrowLeft size={20} />
        </button>
        <Avatar name={story.authorDisplayName} photoUrl={story.authorPhotoUrl} size="sm" />
        <div className="chat-header-info">
          <div className="chat-header-name">{story.authorDisplayName}</div>
          <div className="chat-header-sub">
            @{story.authorUsername} • {formatRelativeTime(timestampToMs(story.createdAt))}
          </div>
        </div>
        {isOwner ? (
          <span
            style={{
              display: "inline-flex",
              alignItems: "center",
              gap: 4,
              fontSize: 12.5,
              color: "var(--text-muted)",
              marginRight: 4,
            }}
            title="Görüntülenme sayısı"
          >
            <Eye size={15} /> {story.viewsCount || 0}
          </span>
        ) : null}
        <button
          className={`icon-btn ${liked ? "active" : ""}`}
          onClick={() => void handleLike()}
          aria-label="Beğen"
        >
          <Heart size={19} fill={liked ? "currentColor" : "none"} />
        </button>
        {isOwner ? (
          <span style={{ fontSize: 12.5, color: "var(--text-muted)" }} title="Beğeni sayısı">
            {story.likesCount || 0}
          </span>
        ) : null}
      </header>

      <div
        style={{
          flex: 1,
          overflowY: "auto",
          padding: 20,
          display: "flex",
          flexDirection: "column",
          alignItems: "center",
          gap: 18,
        }}
      >
        <div
          style={{
            width: "100%",
            maxWidth: 460,
            minHeight: 340,
            borderRadius: 24,
            overflow: "hidden",
            background: story.backgroundColorHex || "#1E3A8A",
            color: story.textColorHex || "#FFFFFF",
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            justifyContent: "center",
            padding: story.statusType === "IMAGE" ? 0 : 28,
            textAlign: "center",
            position: "relative",
            boxShadow: "var(--shadow)",
          }}
        >
          {story.statusType === "IMAGE" && isSafeMediaUrl(story.mediaUrl) ? (
            <img
              src={story.mediaUrl}
              alt={story.textContent || "Durum"}
              style={{ width: "100%", maxHeight: 460, objectFit: "cover", display: "block" }}
            />
          ) : null}
          {story.statusType === "VIDEO" && isSafeMediaUrl(story.mediaUrl) ? (
            <video
              src={story.mediaUrl}
              controls
              style={{ width: "100%", maxHeight: 460, display: "block" }}
            />
          ) : null}
          {story.textContent ? (
            <div
              style={{
                padding: story.statusType === "TEXT" ? 0 : "14px 18px",
                fontSize: story.statusType === "TEXT" ? 22 : 15,
                fontWeight: story.statusType === "TEXT" ? 700 : 500,
                lineHeight: 1.4,
              }}
            >
              {story.textContent}
            </div>
          ) : null}
          {story.musicTitle ? (
            <div
              style={{
                marginTop: 14,
                fontSize: 12.5,
                padding: "6px 12px",
                borderRadius: 999,
                background: "rgba(0,0,0,0.35)",
              }}
            >
              ♪ {story.musicTitle} {story.musicArtist ? `• ${story.musicArtist}` : ""}
            </div>
          ) : null}
          {story.pollQuestion && story.pollOptions?.length ? (
            <div
              style={{
                width: "90%",
                marginTop: 18,
                background: "rgba(255,255,255,0.14)",
                borderRadius: 16,
                padding: 14,
                display: "flex",
                flexDirection: "column",
                gap: 8,
              }}
            >
              <strong style={{ fontSize: 14 }}>{story.pollQuestion}</strong>
              {story.pollOptions.map((opt, idx) => (
                <button
                  key={idx}
                  className="btn"
                  style={{
                    background:
                      myVote === String(idx) ? "#ffffff" : "rgba(255,255,255,0.18)",
                    color: myVote === String(idx) ? "#0f172a" : "#ffffff",
                    minHeight: 38,
                    padding: "6px 12px",
                  }}
                  onClick={() => void voteStatusPoll(db, story, me.uid, idx)}
                >
                  {opt}
                </button>
              ))}
            </div>
          ) : null}
        </div>

        <div className="card" style={{ width: "100%", maxWidth: 460 }}>
          <h4 style={{ fontSize: 14, fontWeight: 700 }}>
            Yorumlar ({comments.length})
          </h4>
          {comments.length === 0 ? (
            <p style={{ fontSize: 13, color: "var(--text-muted)" }}>
              Henüz yorum yok. İlk yorumu sen yaz!
            </p>
          ) : (
            <div style={{ display: "flex", flexDirection: "column", gap: 12 }}>
              {commentThreads.map(({ root, replies }) => (
                <div key={root.id} style={{ display: "flex", flexDirection: "column", gap: 8 }}>
                  <div style={{ display: "flex", gap: 8, alignItems: "flex-start" }}>
                    <Avatar
                      name={root.commenterDisplayName || root.commenterUsername}
                      photoUrl={root.commenterPhotoUrl}
                      size="sm"
                    />
                    <div style={{ flex: 1, minWidth: 0 }}>
                      <div style={{ fontSize: 13, lineHeight: 1.4, wordBreak: "break-word" }}>
                        <strong>{root.commenterDisplayName || root.commenterUsername}</strong>{" "}
                        <span>{root.text}</span>
                      </div>
                      <button
                        type="button"
                        onClick={() => setReplyTarget(root)}
                        style={{
                          marginTop: 2,
                          background: "none",
                          border: "none",
                          padding: "2px 0",
                          fontSize: 11.5,
                          fontWeight: 600,
                          color: "var(--text-muted)",
                          cursor: "pointer",
                          display: "inline-flex",
                          alignItems: "center",
                          gap: 4,
                        }}
                      >
                        <CornerDownRight size={12} /> Yanıtla
                      </button>
                    </div>
                  </div>

                  {replies.length > 0 ? (
                    <div
                      style={{
                        marginLeft: 28,
                        paddingLeft: 12,
                        borderLeft: "2px solid var(--border)",
                        display: "flex",
                        flexDirection: "column",
                        gap: 8,
                      }}
                    >
                      {replies.map((reply) => (
                        <div key={reply.id} style={{ display: "flex", gap: 8, alignItems: "flex-start" }}>
                          <Avatar
                            name={reply.commenterDisplayName || reply.commenterUsername}
                            photoUrl={reply.commenterPhotoUrl}
                            size="sm"
                          />
                          <div style={{ flex: 1, minWidth: 0 }}>
                            <div style={{ fontSize: 12.5, lineHeight: 1.4, wordBreak: "break-word" }}>
                              <strong>{reply.commenterDisplayName || reply.commenterUsername}</strong>{" "}
                              {reply.replyToUsername ? (
                                <span style={{ color: "var(--accent)", fontWeight: 600 }}>
                                  @{reply.replyToUsername}{" "}
                                </span>
                              ) : null}
                              <span>{reply.text}</span>
                            </div>
                            <button
                              type="button"
                              onClick={() => setReplyTarget(reply)}
                              style={{
                                marginTop: 2,
                                background: "none",
                                border: "none",
                                padding: "2px 0",
                                fontSize: 11,
                                fontWeight: 600,
                                color: "var(--text-muted)",
                                cursor: "pointer",
                                display: "inline-flex",
                                alignItems: "center",
                                gap: 4,
                              }}
                            >
                              <CornerDownRight size={11} /> Yanıtla
                            </button>
                          </div>
                        </div>
                      ))}
                    </div>
                  ) : null}
                </div>
              ))}
            </div>
          )}

          {replyTarget ? (
            <div
              style={{
                display: "flex",
                alignItems: "center",
                justifyContent: "space-between",
                gap: 8,
                padding: "6px 10px",
                borderRadius: 10,
                background: "var(--bg-subtle, rgba(37, 99, 235, 0.1))",
                fontSize: 12,
                color: "var(--text-primary)",
                marginTop: 4,
              }}
            >
              <span>
                <strong>@{replyTarget.commenterUsername || replyTarget.commenterDisplayName}</strong>{" "}
                yorumuna yanıt veriliyor
              </span>
              <button
                type="button"
                onClick={() => setReplyTarget(null)}
                aria-label="Yanıtı iptal et"
                style={{
                  background: "none",
                  border: "none",
                  color: "var(--text-muted)",
                  cursor: "pointer",
                  display: "inline-flex",
                  padding: 2,
                }}
              >
                <X size={14} />
              </button>
            </div>
          ) : null}

          <form onSubmit={handleComment} style={{ display: "flex", gap: 8, marginTop: 4 }}>
            <input
              className="input"
              placeholder={
                replyTarget
                  ? `@${replyTarget.commenterUsername || replyTarget.commenterDisplayName} için yanıt yaz...`
                  : "Yorum yaz..."
              }
              value={commentText}
              onChange={(e) => setCommentText(e.target.value)}
            />
            <button type="submit" className="btn btn-primary" aria-label="Gönder">
              <Send size={16} />
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}

interface CreateStatusModalProps {
  db: Firestore;
  me: PublicProfile;
  onClose: () => void;
}

export function CreateStatusModal({ db, me, onClose }: CreateStatusModalProps) {
  const [text, setText] = useState("");
  const [bgHex, setBgHex] = useState(BG_SWATCHES[0]);
  const [imageUrl, setImageUrl] = useState<string | null>(null);
  const [privacy, setPrivacy] = useState<"PUBLIC" | "FOLLOWERS" | "CLOSE_FRIENDS">("PUBLIC");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const handlePickImage = async (file: File) => {
    setError(null);
    try {
      const compressed = await compressImageToDataUrl(file, 1080, MAX_STATUS_MEDIA_CHARS);
      setImageUrl(compressed);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Görsel yüklenemedi.");
    }
  };

  const handleSubmit = async (ev: React.FormEvent) => {
    ev.preventDefault();
    if (!imageUrl && !text.trim()) {
      setError("Lütfen bir yazı yazın veya fotoğraf seçin.");
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await createStatusStory(db, me, {
        statusType: imageUrl ? "IMAGE" : "TEXT",
        textContent: text,
        mediaUrl: imageUrl || undefined,
        backgroundColorHex: bgHex,
        textColorHex: "#FFFFFF",
        privacy,
      });
      onClose();
    } catch {
      setError("Durum paylaşılamadı.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3>Yeni Durum Paylaş</h3>
          <button className="icon-btn" onClick={onClose} aria-label="Kapat">
            <X size={18} />
          </button>
        </div>

        <form onSubmit={handleSubmit} style={{ display: "flex", flexDirection: "column", gap: 14 }}>
          <div
            style={{
              minHeight: 170,
              borderRadius: 18,
              background: bgHex,
              color: "#fff",
              display: "grid",
              placeItems: "center",
              overflow: "hidden",
              padding: imageUrl ? 0 : 18,
              textAlign: "center",
            }}
          >
            {imageUrl ? (
              <img src={imageUrl} alt="Önizleme" style={{ width: "100%", maxHeight: 240, objectFit: "cover" }} />
            ) : (
              <span style={{ fontSize: 18, fontWeight: 700 }}>{text || "Durum önizlemesi"}</span>
            )}
          </div>

          <textarea
            className="textarea"
            rows={3}
            placeholder="Ne düşünüyorsunuz?"
            value={text}
            onChange={(e) => setText(e.target.value)}
            maxLength={500}
          />

          <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", flexWrap: "wrap", gap: 10 }}>
            <div style={{ display: "flex", gap: 8 }}>
              {BG_SWATCHES.map((hex) => (
                <button
                  type="button"
                  key={hex}
                  onClick={() => setBgHex(hex)}
                  style={{
                    width: 26,
                    height: 26,
                    borderRadius: "50%",
                    background: hex,
                    border: bgHex === hex ? "3px solid var(--text-primary)" : "1px solid var(--border)",
                  }}
                  aria-label={`Renk ${hex}`}
                />
              ))}
            </div>
            <label className="btn btn-secondary" style={{ minHeight: 36, padding: "6px 12px", cursor: "pointer" }}>
              <ImageIcon size={15} /> Fotoğraf
              <input
                type="file"
                accept="image/*"
                hidden
                onChange={(e) => {
                  const f = e.target.files?.[0];
                  if (f) void handlePickImage(f);
                }}
              />
            </label>
          </div>

          <div className="field">
            <label>Gizlilik</label>
            <select
              className="select"
              value={privacy}
              onChange={(e) => setPrivacy(e.target.value as "PUBLIC" | "FOLLOWERS" | "CLOSE_FRIENDS")}
            >
              <option value="PUBLIC">Herkes</option>
              <option value="FOLLOWERS">Takipçiler</option>
              <option value="CLOSE_FRIENDS">Yakın Arkadaşlar</option>
            </select>
          </div>

          {error ? <div className="alert alert-error">{error}</div> : null}

          <button type="submit" className="btn btn-primary" disabled={busy}>
            <Plus size={16} /> {busy ? "Paylaşılıyor..." : "Durum Paylaş"}
          </button>
        </form>
      </div>
    </div>
  );
}
