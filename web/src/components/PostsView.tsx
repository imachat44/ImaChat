import { useEffect, useMemo, useState } from "react";
import type { Firestore } from "firebase/firestore";
import {
  Bookmark,
  ChevronLeft,
  ChevronRight,
  Heart,
  Image as ImageIcon,
  MessageCircle,
  Plus,
  Send,
  Trash2,
  X,
} from "lucide-react";
import {
  addPostComment,
  createProfilePost,
  deleteProfilePost,
  observePostComments,
  togglePostLike,
  toggleSavePost,
} from "../services/socialService";
import type { PostComment, ProfilePost, PublicProfile } from "../types";
import {
  compressImageToDataUrl,
  formatRelativeTime,
  isSafeMediaUrl,
  timestampToMs,
} from "../utils/media";
import { Avatar } from "./Avatar";

interface PostsFeedPaneProps {
  db: Firestore;
  me: PublicProfile;
  posts: ProfilePost[];
  followingIds: Set<string>;
  savedPostIds: Set<string>;
  onOpenCreate: () => void;
}

export function PostsFeedPane({
  db,
  me,
  posts,
  followingIds,
  savedPostIds,
  onOpenCreate,
}: PostsFeedPaneProps) {
  const [filter, setFilter] = useState<"all" | "following" | "saved">("all");
  const [likedIds, setLikedIds] = useState<Set<string>>(new Set());
  const [openCommentsPostId, setOpenCommentsPostId] = useState<string | null>(null);

  const visiblePosts = useMemo(() => {
    if (filter === "following") {
      return posts.filter((p) => p.authorUid === me.uid || followingIds.has(p.authorUid));
    }
    if (filter === "saved") {
      return posts.filter((p) => savedPostIds.has(p.id));
    }
    return posts;
  }, [filter, followingIds, me.uid, posts, savedPostIds]);

  const handleToggleLike = async (post: ProfilePost) => {
    try {
      const nowLiked = await togglePostLike(db, post, me);
      setLikedIds((prev) => {
        const next = new Set(prev);
        if (nowLiked) next.add(post.id);
        else next.delete(post.id);
        return next;
      });
    } catch {
      // ignore transient error
    }
  };

  return (
    <div className="main-pane" style={{ background: "var(--bg-app)", overflowY: "auto" }}>
      <div className="posts-feed-container">
        <div className="posts-topbar">
          <div>
            <h2 style={{ fontSize: 22, fontWeight: 800 }}>Gönderiler</h2>
            <p style={{ fontSize: 13, color: "var(--text-muted)" }}>
              Topluluktan ve takip ettiklerinizden son paylaşımlar
            </p>
          </div>
          <button type="button" className="btn btn-primary" onClick={onOpenCreate}>
            <Plus size={16} /> Yeni Gönderi
          </button>
        </div>

        <div className="filter-pills" style={{ padding: 0 }}>
          <button className={`pill ${filter === "all" ? "active" : ""}`} onClick={() => setFilter("all")}>
            Tümü
          </button>
          <button
            className={`pill ${filter === "following" ? "active" : ""}`}
            onClick={() => setFilter("following")}
          >
            Takip Edilenler
          </button>
          <button className={`pill ${filter === "saved" ? "active" : ""}`} onClick={() => setFilter("saved")}>
            Kaydedilenler ({savedPostIds.size})
          </button>
        </div>

        {visiblePosts.length === 0 ? (
          <div className="card" style={{ alignItems: "center", textAlign: "center", padding: 36 }}>
            <ImageIcon size={36} color="var(--text-muted)" />
            <p style={{ fontSize: 14, color: "var(--text-muted)" }}>
              {filter === "saved"
                ? "Henüz kaydettiğiniz gönderi yok."
                : "Gösterilecek gönderi bulunamadı."}
            </p>
          </div>
        ) : (
          visiblePosts.map((post) => (
            <PostCard
              key={post.id}
              db={db}
              me={me}
              post={post}
              isLiked={likedIds.has(post.id)}
              isSaved={savedPostIds.has(post.id)}
              commentsOpen={openCommentsPostId === post.id}
              onToggleLike={() => void handleToggleLike(post)}
              onToggleSave={() => void toggleSavePost(db, me.uid, post, savedPostIds.has(post.id))}
              onToggleComments={() =>
                setOpenCommentsPostId((cur) => (cur === post.id ? null : post.id))
              }
              onDelete={() => void deleteProfilePost(db, post.id)}
            />
          ))
        )}
      </div>
    </div>
  );
}

function PostCard({
  db,
  me,
  post,
  isLiked,
  isSaved,
  commentsOpen,
  onToggleLike,
  onToggleSave,
  onToggleComments,
  onDelete,
}: {
  db: Firestore;
  me: PublicProfile;
  post: ProfilePost;
  isLiked: boolean;
  isSaved: boolean;
  commentsOpen: boolean;
  onToggleLike: () => void;
  onToggleSave: () => void;
  onToggleComments: () => void;
  onDelete: () => void;
}) {
  const [slideIdx, setSlideIdx] = useState(0);
  const [comments, setComments] = useState<PostComment[]>([]);
  const [commentText, setCommentText] = useState("");
  const isOwner = post.authorUid === me.uid;
  const images = (post.imageUrls || []).filter((u) => isSafeMediaUrl(u));
  const safeIdx = Math.min(slideIdx, Math.max(0, images.length - 1));

  useEffect(() => {
    if (!commentsOpen) return;
    const unsub = observePostComments(db, post.id, setComments);
    return () => unsub();
  }, [commentsOpen, db, post.id]);

  const handleSubmitComment = async (ev: React.FormEvent) => {
    ev.preventDefault();
    if (!commentText.trim()) return;
    await addPostComment(db, post, me, commentText);
    setCommentText("");
  };

  return (
    <article className="card post-card">
      <div className="post-header">
        <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
          <Avatar name={post.authorDisplayName} photoUrl={post.authorPhotoUrl} size="sm" />
          <div>
            <strong style={{ fontSize: 14 }}>{post.authorDisplayName}</strong>
            <div className="setting-sub">
              @{post.authorUsername} • {formatRelativeTime(timestampToMs(post.createdAt))}
            </div>
          </div>
        </div>
        {isOwner ? (
          <button
            type="button"
            className="icon-btn"
            style={{ color: "var(--danger)" }}
            title="Gönderiyi sil"
            onClick={onDelete}
          >
            <Trash2 size={16} />
          </button>
        ) : null}
      </div>

      {images.length > 0 ? (
        <div className="post-carousel">
          <img src={images[safeIdx]} alt={post.title || "Gönderi"} className="post-image" />
          {images.length > 1 ? (
            <>
              <button
                type="button"
                className="post-nav-btn prev"
                disabled={safeIdx === 0}
                onClick={() => setSlideIdx((i) => Math.max(0, i - 1))}
                aria-label="Önceki görsel"
              >
                <ChevronLeft size={18} />
              </button>
              <button
                type="button"
                className="post-nav-btn next"
                disabled={safeIdx >= images.length - 1}
                onClick={() => setSlideIdx((i) => Math.min(images.length - 1, i + 1))}
                aria-label="Sonraki görsel"
              >
                <ChevronRight size={18} />
              </button>
              <div className="post-dots">
                {images.map((_, i) => (
                  <span key={i} className={`post-dot ${i === safeIdx ? "active" : ""}`} />
                ))}
              </div>
            </>
          ) : null}
        </div>
      ) : null}

      {post.title ? <h3 style={{ fontSize: 16, fontWeight: 700 }}>{post.title}</h3> : null}
      {post.description ? (
        <p style={{ fontSize: 14, color: "var(--text-secondary)", lineHeight: 1.5, whiteSpace: "pre-wrap" }}>
          {post.description}
        </p>
      ) : null}

      <div className="post-actions">
        <button type="button" className={`post-action-btn ${isLiked ? "active" : ""}`} onClick={onToggleLike}>
          <Heart size={18} fill={isLiked ? "currentColor" : "none"} />
          <span>{post.likesCount || 0}</span>
        </button>
        {post.allowComments !== false ? (
          <button type="button" className="post-action-btn" onClick={onToggleComments}>
            <MessageCircle size={18} />
            <span>{post.commentsCount || comments.length || 0}</span>
          </button>
        ) : null}
        <div style={{ flex: 1 }} />
        <button
          type="button"
          className={`post-action-btn ${isSaved ? "active" : ""}`}
          onClick={onToggleSave}
          aria-label={isSaved ? "Kaydedilenlerden çıkar" : "Kaydet"}
        >
          <Bookmark size={18} fill={isSaved ? "currentColor" : "none"} />
        </button>
      </div>

      {commentsOpen ? (
        <div className="post-comments-box">
          {comments.length === 0 ? (
            <p style={{ fontSize: 12.5, color: "var(--text-muted)" }}>İlk yorumu sen yaz.</p>
          ) : (
            comments.map((c) => (
              <div key={c.id} className="post-comment-row">
                <Avatar name={c.commenterDisplayName || c.commenterUsername} photoUrl={c.commenterPhotoUrl} size="sm" />
                <div style={{ fontSize: 13, lineHeight: 1.4 }}>
                  <strong>{c.commenterDisplayName || c.commenterUsername}</strong> {c.text}
                </div>
              </div>
            ))
          )}
          <form onSubmit={handleSubmitComment} style={{ display: "flex", gap: 8 }}>
            <input
              className="input"
              placeholder="Yorum ekle..."
              value={commentText}
              onChange={(e) => setCommentText(e.target.value)}
            />
            <button type="submit" className="btn btn-primary" aria-label="Yorum gönder">
              <Send size={16} />
            </button>
          </form>
        </div>
      ) : null}
    </article>
  );
}

export function CreatePostModal({
  db,
  me,
  onClose,
}: {
  db: Firestore;
  me: PublicProfile;
  onClose: () => void;
}) {
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [images, setImages] = useState<string[]>([]);
  const [visibilityPublic, setVisibilityPublic] = useState(true);
  const [allowComments, setAllowComments] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handlePickImages = async (files: FileList | null) => {
    if (!files) return;
    setError(null);
    const remaining = 6 - images.length;
    const batch = Array.from(files).slice(0, Math.max(0, remaining));
    try {
      const compressed = await Promise.all(
        batch.map((f) => compressImageToDataUrl(f, 1080, 220_000))
      );
      setImages((prev) => [...prev, ...compressed].slice(0, 6));
    } catch {
      setError("Görseller sıkıştırılamadı.");
    }
  };

  const handleSubmit = async (ev: React.FormEvent) => {
    ev.preventDefault();
    if (images.length === 0) {
      setError("Lütfen en az bir fotoğraf seçin.");
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await createProfilePost(db, me, {
        title,
        description,
        imageUrls: images,
        visibilityPublic,
        allowComments,
      });
      onClose();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Gönderi paylaşılamadı.");
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3>Yeni Gönderi Oluştur</h3>
          <button className="icon-btn" onClick={onClose} aria-label="Kapat">
            <X size={18} />
          </button>
        </div>
        <form onSubmit={handleSubmit} style={{ display: "flex", flexDirection: "column", gap: 12 }}>
          <div className="post-picker-grid">
            {images.map((url, idx) => (
              <div key={idx} className="post-picker-thumb">
                <img src={url} alt={`Görsel ${idx + 1}`} />
                <button
                  type="button"
                  onClick={() => setImages((prev) => prev.filter((_, i) => i !== idx))}
                  aria-label="Görseli kaldır"
                >
                  <X size={13} />
                </button>
              </div>
            ))}
            {images.length < 6 ? (
              <label className="post-picker-add">
                <ImageIcon size={20} />
                <span>Ekle ({images.length}/6)</span>
                <input
                  type="file"
                  accept="image/*"
                  multiple
                  hidden
                  onChange={(e) => {
                    void handlePickImages(e.target.files);
                    e.target.value = "";
                  }}
                />
              </label>
            ) : null}
          </div>

          <div className="field">
            <label>Başlık (isteğe bağlı)</label>
            <input className="input" value={title} onChange={(e) => setTitle(e.target.value)} maxLength={140} />
          </div>
          <div className="field">
            <label>Açıklama</label>
            <textarea className="textarea" rows={3} value={description} onChange={(e) => setDescription(e.target.value)} maxLength={1000} />
          </div>
          <div className="setting-row">
            <label style={{ fontSize: 13.5 }}>Görünürlük</label>
            <select
              className="select"
              style={{ width: 160 }}
              value={visibilityPublic ? "PUBLIC" : "FOLLOWERS"}
              onChange={(e) => setVisibilityPublic(e.target.value === "PUBLIC")}
            >
              <option value="PUBLIC">Herkese Açık</option>
              <option value="FOLLOWERS">Takipçiler</option>
            </select>
          </div>
          <label className="setting-row" style={{ cursor: "pointer" }}>
            <span style={{ fontSize: 13.5 }}>Yorumlara izin ver</span>
            <input
              type="checkbox"
              checked={allowComments}
              onChange={(e) => setAllowComments(e.target.checked)}
            />
          </label>
          {error ? <div className="alert alert-error">{error}</div> : null}
          <button type="submit" className="btn btn-primary" disabled={busy || images.length === 0}>
            <Plus size={16} /> {busy ? "Paylaşılıyor..." : "Paylaş"}
          </button>
        </form>
      </div>
    </div>
  );
}
