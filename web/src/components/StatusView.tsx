import { useEffect, useMemo, useState } from "react";
import type { Firestore } from "firebase/firestore";
import {
  AlignCenter,
  AlignLeft,
  AlignRight,
  ArrowLeft,
  BarChart2,
  ChevronLeft,
  ChevronRight,
  CornerDownRight,
  Eye,
  Heart,
  HelpCircle,
  Image as ImageIcon,
  Pause,
  Play,
  Plus,
  Send,
  Trash2,
  Type,
  X,
} from "lucide-react";
import {
  addStatusComment,
  createStatusStory,
  deleteStatusStory,
  markStatusViewed,
  observeStatusComments,
  observeStatusViews,
  toggleStatusLike,
  voteStatusPoll,
} from "../services/socialService";
import type { PublicProfile, StatusComment, StatusStory, StatusViewRecord } from "../types";
import {
  compressImageToDataUrl,
  formatRelativeTime,
  isSafeMediaUrl,
  MAX_STATUS_MEDIA_CHARS,
  timestampToMs,
} from "../utils/media";
import { Avatar } from "./Avatar";

const BG_SWATCHES = [
  "#1E3A8A",
  "#0F172A",
  "#0369A1",
  "#334155",
  "#1D4ED8",
  "#0E7490",
  "#7C3AED",
  "#BE123C",
];

const QUICK_REACTIONS = ["❤️", "🔥", "😂", "😮", "👏", "🙏"];

interface StatusViewerProps {
  db: Firestore;
  me: PublicProfile;
  story: StatusStory;
  stories?: StatusStory[];
  onSelectStory?: (storyId: string) => void;
  onBack: () => void;
}

export function StatusViewerPane({
  db,
  me,
  story,
  stories = [],
  onSelectStory,
  onBack,
}: StatusViewerProps) {
  const [comments, setComments] = useState<StatusComment[]>([]);
  const [views, setViews] = useState<StatusViewRecord[]>([]);
  const [showViews, setShowViews] = useState(false);
  const [commentText, setCommentText] = useState("");
  const [replyTarget, setReplyTarget] = useState<StatusComment | null>(null);
  const [liked, setLiked] = useState(false);
  const [paused, setPaused] = useState(false);
  const [progress, setProgress] = useState(0);

  const isOwner = story.authorUid === me.uid;
  const sequence = stories.length > 0 ? stories : [story];
  const currentIndex = Math.max(0, sequence.findIndex((s) => s.id === story.id));
  const durationMs = Math.max(3000, Math.min(30000, (story.durationSec || 10) * 1000));

  useEffect(() => {
    void markStatusViewed(db, story, me);
    const unsubComments = observeStatusComments(db, story.id, setComments);
    const unsubViews = isOwner ? observeStatusViews(db, story.id, setViews) : () => {};
    return () => {
      unsubComments();
      unsubViews();
    };
  }, [db, story.id, me.uid, isOwner]);

  useEffect(() => {
    setReplyTarget(null);
    setCommentText("");
    setShowViews(false);
    setProgress(0);
    setPaused(false);
  }, [story.id]);

  // Auto-advance segmented progress bar
  useEffect(() => {
    if (paused || story.statusType === "VIDEO" || !onSelectStory) return;
    const stepMs = 100;
    const id = window.setInterval(() => {
      setProgress((prev) => {
        const next = prev + (stepMs / durationMs) * 100;
        if (next >= 100) {
          if (currentIndex < sequence.length - 1) {
            onSelectStory(sequence[currentIndex + 1].id);
          }
          return 100;
        }
        return next;
      });
    }, stepMs);
    return () => window.clearInterval(id);
  }, [paused, durationMs, currentIndex, sequence, onSelectStory, story.statusType]);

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
      if (rootId === c.id) roots.push(c);
      else {
        const list = repliesMap.get(rootId) || [];
        list.push(c);
        repliesMap.set(rootId, list);
      }
    }
    return roots.map((root) => ({ root, replies: repliesMap.get(root.id) || [] }));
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
          replyToUsername:
            replyTarget.commenterUsername || replyTarget.commenterDisplayName || "kullanici",
        }
      : undefined;
    await addStatusComment(db, story, me, commentText, replyPayload);
    setCommentText("");
    setReplyTarget(null);
  };

  const handleQuickEmoji = async (emoji: string) => {
    await addStatusComment(db, story, me, emoji);
  };

  const handleDelete = async () => {
    await deleteStatusStory(db, story.id);
    if (sequence.length > 1 && onSelectStory) {
      const next = sequence[currentIndex + 1] || sequence[currentIndex - 1];
      if (next) {
        onSelectStory(next.id);
        return;
      }
    }
    onBack();
  };

  const myVote = story.pollVotes?.[me.uid];
  const pollCounts = (story.pollOptions || []).map((_, idx) =>
    Object.values(story.pollVotes || {}).filter((v) => v === String(idx)).length
  );
  const pollTotal = pollCounts.reduce((a, b) => a + b, 0);

  const textJustify =
    story.textPosition === "TOP"
      ? "flex-start"
      : story.textPosition === "BOTTOM"
        ? "flex-end"
        : "center";
  const cssAlign =
    story.textAlign === "START" ? "left" : story.textAlign === "END" ? "right" : "center";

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
        {onSelectStory && story.statusType !== "VIDEO" ? (
          <button
            className="icon-btn"
            onClick={() => setPaused((p) => !p)}
            title={paused ? "Devam et" : "Duraklat"}
            aria-label={paused ? "Devam et" : "Duraklat"}
          >
            {paused ? <Play size={18} /> : <Pause size={18} />}
          </button>
        ) : null}
        {isOwner ? (
          <button
            className={`icon-btn ${showViews ? "active" : ""}`}
            onClick={() => setShowViews((v) => !v)}
            title="Görüntüleyenler"
            aria-label="Görüntüleyenler"
          >
            <Eye size={18} />
          </button>
        ) : null}
        <button
          className={`icon-btn ${liked ? "active" : ""}`}
          onClick={() => void handleLike()}
          aria-label="Beğen"
        >
          <Heart size={19} fill={liked ? "currentColor" : "none"} />
        </button>
        {isOwner ? (
          <button
            className="icon-btn"
            style={{ color: "var(--danger)" }}
            onClick={() => void handleDelete()}
            title="Durumu sil"
            aria-label="Durumu sil"
          >
            <Trash2 size={18} />
          </button>
        ) : null}
      </header>

      <div className="story-viewer-scroll">
        <div className="story-stage-wrap">
          {sequence.length > 1 && onSelectStory ? (
            <button
              type="button"
              className="story-nav-btn prev"
              disabled={currentIndex === 0}
              onClick={() => onSelectStory(sequence[currentIndex - 1].id)}
              aria-label="Önceki durum"
            >
              <ChevronLeft size={22} />
            </button>
          ) : null}

          <div
            className="story-card-stage"
            style={{
              background: story.backgroundColorHex || "#1E3A8A",
              color: story.textColorHex || "#FFFFFF",
              justifyContent: textJustify,
              padding: story.statusType === "IMAGE" ? 0 : 28,
            }}
            onClick={() => setPaused((p) => !p)}
          >
            {/* Segmented Progress Bars */}
            {sequence.length > 0 ? (
              <div className="story-progress-bar">
                {sequence.map((s, idx) => {
                  const pct = idx < currentIndex ? 100 : idx === currentIndex ? progress : 0;
                  return (
                    <div key={s.id} className="story-progress-track">
                      <div className="story-progress-fill" style={{ width: `${pct}%` }} />
                    </div>
                  );
                })}
              </div>
            ) : null}

            {story.statusType === "IMAGE" && isSafeMediaUrl(story.mediaUrl) ? (
              <img
                src={story.mediaUrl}
                alt={story.textContent || "Durum"}
                className="story-stage-media"
              />
            ) : null}
            {story.statusType === "VIDEO" && isSafeMediaUrl(story.mediaUrl) ? (
              <video
                src={story.mediaUrl}
                controls
                className="story-stage-media"
                onClick={(e) => e.stopPropagation()}
              />
            ) : null}
            {story.textContent ? (
              <div
                className={story.statusType === "TEXT" ? "story-text-only" : "story-text-caption"}
                style={{
                  fontSize: story.statusType === "TEXT" ? story.fontSizeSp || 22 : 15,
                  textAlign: cssAlign,
                }}
              >
                {story.textContent}
              </div>
            ) : null}
            {story.musicTitle ? (
              <div className="story-music-pill">
                ♪ {story.musicTitle} {story.musicArtist ? `• ${story.musicArtist}` : ""}
              </div>
            ) : null}
            {story.questionBoxPrompt ? (
              <div className="story-question-box" onClick={(e) => e.stopPropagation()}>
                <div style={{ display: "flex", alignItems: "center", gap: 6, fontSize: 12.5, opacity: 0.9 }}>
                  <HelpCircle size={14} /> Soru Kutusu
                </div>
                <strong>{story.questionBoxPrompt}</strong>
                <span style={{ fontSize: 12, opacity: 0.85 }}>
                  Yanıtınızı aşağıdaki yorum alanından gönderebilirsiniz.
                </span>
              </div>
            ) : null}
            {story.pollQuestion && story.pollOptions?.length ? (
              <div className="story-poll-box" onClick={(e) => e.stopPropagation()}>
                <strong style={{ fontSize: 14.5 }}>{story.pollQuestion}</strong>
                {story.pollOptions.map((opt, idx) => {
                  const pct = pollTotal > 0 ? Math.round((pollCounts[idx] / pollTotal) * 100) : 0;
                  const active = myVote === String(idx);
                  return (
                    <button
                      key={idx}
                      type="button"
                      className={`story-poll-opt ${active ? "active" : ""}`}
                      onClick={() => void voteStatusPoll(db, story, me.uid, idx)}
                    >
                      <span className="story-poll-fill" style={{ width: `${pct}%` }} />
                      <span className="story-poll-text">{opt}</span>
                      <span className="story-poll-pct">{pct}%</span>
                    </button>
                  );
                })}
                <span style={{ fontSize: 11.5, opacity: 0.85 }}>{pollTotal} oy</span>
              </div>
            ) : null}
          </div>

          {sequence.length > 1 && onSelectStory ? (
            <button
              type="button"
              className="story-nav-btn next"
              disabled={currentIndex >= sequence.length - 1}
              onClick={() => onSelectStory(sequence[currentIndex + 1].id)}
              aria-label="Sonraki durum"
            >
              <ChevronRight size={22} />
            </button>
          ) : null}
        </div>

        {/* Quick Emoji Reactions */}
        <div className="story-quick-reactions">
          {QUICK_REACTIONS.map((emoji) => (
            <button
              key={emoji}
              type="button"
              className="emoji-btn"
              onClick={() => void handleQuickEmoji(emoji)}
            >
              {emoji}
            </button>
          ))}
        </div>

        {/* Owner Viewer List */}
        {isOwner && showViews ? (
          <div className="card" style={{ width: "100%", maxWidth: 460 }}>
            <h4 style={{ fontSize: 14, fontWeight: 700 }}>
              Görüntüleyenler ({views.length || story.viewsCount || 0})
            </h4>
            {views.length === 0 ? (
              <p style={{ fontSize: 13, color: "var(--text-muted)" }}>
                Henüz görüntüleyen yok.
              </p>
            ) : (
              views.map((v) => (
                <div key={v.viewerUid} className="setting-row">
                  <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
                    <Avatar name={v.viewerDisplayName || v.viewerUsername} photoUrl={v.viewerPhotoUrl} size="sm" />
                    <div>
                      <strong style={{ fontSize: 13 }}>{v.viewerDisplayName || v.viewerUsername}</strong>
                      <div className="setting-sub">
                        {formatRelativeTime(timestampToMs(v.viewedAt))}
                      </div>
                    </div>
                  </div>
                </div>
              ))
            )}
          </div>
        ) : null}

        {/* Threaded Comments */}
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
                        className="reply-inline-btn"
                      >
                        <CornerDownRight size={12} /> Yanıtla
                      </button>
                    </div>
                  </div>
                  {replies.length > 0 ? (
                    <div className="comment-replies-thread">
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
                                <span style={{ color: "var(--primary)", fontWeight: 600 }}>
                                  @{reply.replyToUsername}{" "}
                                </span>
                              ) : null}
                              <span>{reply.text}</span>
                            </div>
                            <button
                              type="button"
                              onClick={() => setReplyTarget(reply)}
                              className="reply-inline-btn"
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
            <div className="reply-banner">
              <span>
                <strong>@{replyTarget.commenterUsername || replyTarget.commenterDisplayName}</strong>{" "}
                yorumuna yanıt veriliyor
              </span>
              <button type="button" onClick={() => setReplyTarget(null)} aria-label="Yanıtı iptal et">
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
                  : "Yanıt veya yorum yaz..."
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
  defaultPrivacy?: "PUBLIC" | "FOLLOWERS" | "CLOSE_FRIENDS";
  onClose: () => void;
}

export function CreateStatusModal({
  db,
  me,
  defaultPrivacy = "PUBLIC",
  onClose,
}: CreateStatusModalProps) {
  const [mode, setMode] = useState<"TEXT" | "IMAGE" | "POLL" | "QUESTION">("TEXT");
  const [text, setText] = useState("");
  const [bgHex, setBgHex] = useState(BG_SWATCHES[0]);
  const [fontSizeSp, setFontSizeSp] = useState(22);
  const [textAlign, setTextAlign] = useState<"START" | "CENTER" | "END">("CENTER");
  const [textPosition, setTextPosition] = useState<"TOP" | "CENTER" | "BOTTOM">("CENTER");
  const [durationSec, setDurationSec] = useState(10);
  const [imageUrl, setImageUrl] = useState<string | null>(null);
  const [pollQuestion, setPollQuestion] = useState("");
  const [pollOptions, setPollOptions] = useState<string[]>(["", ""]);
  const [questionPrompt, setQuestionPrompt] = useState("");
  const [privacy, setPrivacy] = useState<"PUBLIC" | "FOLLOWERS" | "CLOSE_FRIENDS">(defaultPrivacy);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const handlePickImage = async (file: File) => {
    setError(null);
    try {
      const compressed = await compressImageToDataUrl(file, 1080, MAX_STATUS_MEDIA_CHARS);
      setImageUrl(compressed);
      setMode("IMAGE");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Görsel yüklenemedi.");
    }
  };

  const handleSubmit = async (ev: React.FormEvent) => {
    ev.preventDefault();
    if (mode === "IMAGE" && !imageUrl) {
      setError("Lütfen bir fotoğraf seçin.");
      return;
    }
    if (mode === "TEXT" && !text.trim()) {
      setError("Lütfen bir yazı yazın.");
      return;
    }
    if (mode === "POLL") {
      const cleanOpts = pollOptions.map((o) => o.trim()).filter(Boolean);
      if (!pollQuestion.trim() || cleanOpts.length < 2) {
        setError("Anket sorusu ve en az 2 seçenek girin.");
        return;
      }
    }
    if (mode === "QUESTION" && !questionPrompt.trim()) {
      setError("Soru kutusu metnini girin.");
      return;
    }

    setBusy(true);
    setError(null);
    try {
      await createStatusStory(db, me, {
        statusType: mode === "IMAGE" && imageUrl ? "IMAGE" : "TEXT",
        textContent: text,
        mediaUrl: mode === "IMAGE" && imageUrl ? imageUrl : undefined,
        backgroundColorHex: bgHex,
        textColorHex: "#FFFFFF",
        fontSizeSp,
        textAlign,
        textPosition,
        pollQuestion: mode === "POLL" ? pollQuestion : undefined,
        pollOptions: mode === "POLL" ? pollOptions : undefined,
        questionBoxPrompt: mode === "QUESTION" ? questionPrompt : undefined,
        durationSec,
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
      <div className="modal-card" style={{ maxWidth: 500 }} onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3>Yeni Durum Paylaş</h3>
          <button className="icon-btn" onClick={onClose} aria-label="Kapat">
            <X size={18} />
          </button>
        </div>

        <div className="filter-pills" style={{ padding: 0, marginBottom: 10 }}>
          <button type="button" className={`pill ${mode === "TEXT" ? "active" : ""}`} onClick={() => setMode("TEXT")}>
            <Type size={13} /> Metin
          </button>
          <button type="button" className={`pill ${mode === "IMAGE" ? "active" : ""}`} onClick={() => setMode("IMAGE")}>
            <ImageIcon size={13} /> Fotoğraf
          </button>
          <button type="button" className={`pill ${mode === "POLL" ? "active" : ""}`} onClick={() => setMode("POLL")}>
            <BarChart2 size={13} /> Anket
          </button>
          <button type="button" className={`pill ${mode === "QUESTION" ? "active" : ""}`} onClick={() => setMode("QUESTION")}>
            <HelpCircle size={13} /> Soru Kutusu
          </button>
        </div>

        <form onSubmit={handleSubmit} style={{ display: "flex", flexDirection: "column", gap: 12 }}>
          {/* Live Preview */}
          <div
            style={{
              minHeight: 190,
              borderRadius: 18,
              background: bgHex,
              color: "#fff",
              display: "flex",
              flexDirection: "column",
              alignItems: "center",
              justifyContent:
                textPosition === "TOP" ? "flex-start" : textPosition === "BOTTOM" ? "flex-end" : "center",
              overflow: "hidden",
              padding: mode === "IMAGE" && imageUrl ? 0 : 18,
              gap: 10,
              position: "relative",
            }}
          >
            {mode === "IMAGE" && imageUrl ? (
              <img src={imageUrl} alt="Önizleme" style={{ width: "100%", maxHeight: 220, objectFit: "cover" }} />
            ) : null}
            {text.trim() || (mode === "TEXT" && !imageUrl) ? (
              <div
                style={{
                  fontSize: mode === "IMAGE" ? 14 : Math.min(28, fontSizeSp),
                  fontWeight: 700,
                  textAlign: textAlign === "START" ? "left" : textAlign === "END" ? "right" : "center",
                  padding: mode === "IMAGE" ? "8px 14px" : 0,
                  width: "100%",
                }}
              >
                {text || "Durum önizlemesi"}
              </div>
            ) : null}
            {mode === "POLL" ? (
              <div className="story-poll-box" style={{ width: "92%" }}>
                <strong>{pollQuestion || "Anket sorusu"}</strong>
                {pollOptions.filter(Boolean).slice(0, 4).map((o, i) => (
                  <div key={i} className="story-poll-opt">{o}</div>
                ))}
              </div>
            ) : null}
            {mode === "QUESTION" ? (
              <div className="story-question-box" style={{ width: "92%" }}>
                <strong>{questionPrompt || "Bana bir soru sor!"}</strong>
              </div>
            ) : null}
          </div>

          {mode === "IMAGE" ? (
            <label className="btn btn-secondary" style={{ cursor: "pointer", width: "fit-content" }}>
              <ImageIcon size={15} /> {imageUrl ? "Fotoğrafı Değiştir" : "Fotoğraf Seç"}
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
          ) : null}

          <textarea
            className="textarea"
            rows={2}
            placeholder={mode === "IMAGE" ? "Fotoğraf açıklaması (isteğe bağlı)..." : "Durum metni..."}
            value={text}
            onChange={(e) => setText(e.target.value)}
            maxLength={500}
          />

          {mode === "POLL" ? (
            <div className="field" style={{ gap: 8 }}>
              <label>Anket Sorusu ve Seçenekler (en fazla 4)</label>
              <input
                className="input"
                placeholder="Anket sorusu..."
                value={pollQuestion}
                onChange={(e) => setPollQuestion(e.target.value)}
                maxLength={200}
              />
              {pollOptions.map((opt, idx) => (
                <div key={idx} style={{ display: "flex", gap: 6 }}>
                  <input
                    className="input"
                    placeholder={`Seçenek ${idx + 1}`}
                    value={opt}
                    maxLength={80}
                    onChange={(e) => {
                      const val = e.target.value;
                      setPollOptions((prev) => prev.map((it, i) => (i === idx ? val : it)));
                    }}
                  />
                  {pollOptions.length > 2 ? (
                    <button
                      type="button"
                      className="icon-btn"
                      onClick={() => setPollOptions((prev) => prev.filter((_, i) => i !== idx))}
                    >
                      <X size={15} />
                    </button>
                  ) : null}
                </div>
              ))}
              {pollOptions.length < 4 ? (
                <button
                  type="button"
                  className="btn btn-secondary"
                  style={{ width: "fit-content" }}
                  onClick={() => setPollOptions((prev) => [...prev, ""])}
                >
                  <Plus size={14} /> Seçenek Ekle
                </button>
              ) : null}
            </div>
          ) : null}

          {mode === "QUESTION" ? (
            <div className="field">
              <label>Soru Kutusu Başlığı</label>
              <input
                className="input"
                placeholder="Örn: Hafta sonu planınız ne?"
                value={questionPrompt}
                onChange={(e) => setQuestionPrompt(e.target.value)}
                maxLength={160}
              />
            </div>
          ) : null}

          {/* Style Controls */}
          <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", flexWrap: "wrap", gap: 8 }}>
            <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
              {BG_SWATCHES.map((hex) => (
                <button
                  type="button"
                  key={hex}
                  onClick={() => setBgHex(hex)}
                  style={{
                    width: 24,
                    height: 24,
                    borderRadius: "50%",
                    background: hex,
                    border: bgHex === hex ? "3px solid var(--text-primary)" : "1px solid var(--border)",
                  }}
                  aria-label={`Renk ${hex}`}
                />
              ))}
            </div>
            <div style={{ display: "flex", gap: 4 }}>
              <button
                type="button"
                className={`icon-btn ${textAlign === "START" ? "active" : ""}`}
                onClick={() => setTextAlign("START")}
                aria-label="Sola hizala"
              >
                <AlignLeft size={16} />
              </button>
              <button
                type="button"
                className={`icon-btn ${textAlign === "CENTER" ? "active" : ""}`}
                onClick={() => setTextAlign("CENTER")}
                aria-label="Ortala"
              >
                <AlignCenter size={16} />
              </button>
              <button
                type="button"
                className={`icon-btn ${textAlign === "END" ? "active" : ""}`}
                onClick={() => setTextAlign("END")}
                aria-label="Sağa hizala"
              >
                <AlignRight size={16} />
              </button>
            </div>
          </div>

          <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr 1fr", gap: 8 }}>
            <div className="field">
              <label>Yazı ({fontSizeSp})</label>
              <input
                type="range"
                min={14}
                max={36}
                value={fontSizeSp}
                onChange={(e) => setFontSizeSp(Number(e.target.value))}
              />
            </div>
            <div className="field">
              <label>Konum</label>
              <select
                className="select"
                value={textPosition}
                onChange={(e) => setTextPosition(e.target.value as "TOP" | "CENTER" | "BOTTOM")}
              >
                <option value="TOP">Üst</option>
                <option value="CENTER">Orta</option>
                <option value="BOTTOM">Alt</option>
              </select>
            </div>
            <div className="field">
              <label>Süre</label>
              <select
                className="select"
                value={durationSec}
                onChange={(e) => setDurationSec(Number(e.target.value))}
              >
                <option value={5}>5 sn</option>
                <option value={10}>10 sn</option>
                <option value={15}>15 sn</option>
                <option value={30}>30 sn</option>
              </select>
            </div>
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
