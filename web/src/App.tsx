import { useEffect, useMemo, useState } from "react";
import { onAuthStateChanged, signOut, type User } from "firebase/auth";
import {
  CircleDashed,
  LayoutGrid,
  LogOut,
  Megaphone,
  MessageSquare,
  Moon,
  Phone,
  PhoneIncoming,
  PhoneMissed,
  PhoneOutgoing,
  Plus,
  Search,
  Settings,
  Sun,
  Trash2,
  User as UserIcon,
  UserPlus,
  Users,
  Video,
  X,
} from "lucide-react";
import {
  DEFAULT_PROJECT_ID,
  initializeFirebaseBundle,
  saveCustomFirebaseOptions,
  type FirebaseBundle,
} from "./firebase";
import {
  completePendingGoogleRedirect,
  heartbeatWebDevice,
  observeOwnDeviceRevocation,
  signOutWeb,
  updatePresence,
} from "./services/authService";
import {
  createGroupChat,
  getOrCreateDirectChat,
  observeChats,
} from "./services/chatService";
import {
  createCallDocument,
  hideCallsFromHistory,
  observeCallHistory,
} from "./services/callService";
import {
  observeChannelSubscriptions,
  observeChannels,
  observeDirectory,
  observeFollowingIds,
  observeMyProfile,
  observeMySettings,
  observePosts,
  observeSavedPostIds,
  observeStatuses,
  toggleFollowUser,
} from "./services/socialService";
import type {
  Channel,
  ChatRoom,
  ProfilePost,
  PublicProfile,
  SidebarTab,
  StatusStory,
  UserSettings,
  VoiceCall,
} from "./types";
import {
  formatCallDuration,
  formatRelativeTime,
  playNotificationChime,
  timestampToMs,
} from "./utils/media";
import { AuthScreen } from "./components/AuthScreen";
import { Avatar } from "./components/Avatar";
import { ChatView } from "./components/ChatView";
import { CallOverlay } from "./components/CallOverlay";
import { CreateStatusModal, StatusViewerPane } from "./components/StatusView";
import { ProfileSettingsPane } from "./components/ProfileSettingsView";
import { ChannelDetailPane, CreateChannelModal } from "./components/ChannelsView";
import { CreatePostModal, PostsFeedPane } from "./components/PostsView";

export default function App() {
  const [bundle, setBundle] = useState<FirebaseBundle | null>(null);
  const [configError, setConfigError] = useState(false);
  const [user, setUser] = useState<User | null>(null);
  const [authReady, setAuthReady] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);

  const [theme, setTheme] = useState<"light" | "dark">(() => {
    const saved = localStorage.getItem("imachat_web_theme");
    if (saved === "light" || saved === "dark") return saved;
    return window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light";
  });

  useEffect(() => {
    document.documentElement.setAttribute("data-theme", theme);
    localStorage.setItem("imachat_web_theme", theme);
  }, [theme]);

  const [manualApiKey, setManualApiKey] = useState("");
  const [manualProjectId, setManualProjectId] = useState(DEFAULT_PROJECT_ID);

  const bootFirebase = () => {
    setConfigError(false);
    setAuthReady(false);
    let active = true;
    let unsubAuth: (() => void) | null = null;
    initializeFirebaseBundle()
      .then((b) => {
        if (!active) return;
        setBundle(b);
        void completePendingGoogleRedirect(b.auth, b.db);
        unsubAuth = onAuthStateChanged(b.auth, (u) => {
          if (!active) return;
          setUser(u);
          setAuthReady(true);
        });
      })
      .catch(() => {
        if (!active) return;
        setConfigError(true);
        setAuthReady(true);
      });
    return () => {
      active = false;
      if (unsubAuth) unsubAuth();
    };
  };

  useEffect(() => {
    return bootFirebase();
  }, []);

  const toggleTheme = () => setTheme((prev) => (prev === "dark" ? "light" : "dark"));

  if (configError) {
    return (
      <div className="auth-page">
        <form
          className="card"
          style={{ maxWidth: 460, width: "100%", display: "flex", flexDirection: "column", gap: 12 }}
          onSubmit={(e) => {
            e.preventDefault();
            if (!manualApiKey.trim()) return;
            saveCustomFirebaseOptions(manualApiKey, manualProjectId);
            window.location.reload();
          }}
        >
          <h2 style={{ fontSize: 20, fontWeight: 800 }}>İmaChat Bağlantı Bilgileri</h2>
          <p style={{ fontSize: 13.5, color: "var(--text-secondary)", lineHeight: 1.55 }}>
            İmaChat Web uygulamasını bağlamak için proje kimliğinizi ve herkese açık
            erişim anahtarınızı girin.
          </p>
          <div className="field">
            <label>Proje ID</label>
            <input
              className="input"
              value={manualProjectId}
              onChange={(e) => setManualProjectId(e.target.value)}
              required
            />
          </div>
          <div className="field">
            <label>Web API Anahtarı</label>
            <input
              className="input"
              placeholder="AIza..."
              value={manualApiKey}
              onChange={(e) => setManualApiKey(e.target.value)}
              required
            />
          </div>
          <button type="submit" className="btn btn-primary" style={{ width: "100%" }}>
            Bağlan ve Başlat
          </button>
        </form>
      </div>
    );
  }

  if (!authReady || !bundle) {
    return (
      <div className="auth-page">
        <div className="brand-mark" style={{ width: 52, height: 52 }}>
          <img src="./imachat-logo.png" alt="İmaChat" className="brand-logo-img" />
        </div>
        <p style={{ marginTop: 14, fontSize: 14, color: "var(--text-muted)" }}>
          İmaChat Web yükleniyor...
        </p>
      </div>
    );
  }

  if (!user) {
    return (
      <AuthScreen
        auth={bundle.auth}
        db={bundle.db}
        projectId={bundle.projectId}
        theme={theme}
        onToggleTheme={toggleTheme}
        notice={notice}
      />
    );
  }

  return (
    <AuthenticatedWebShell
      bundle={bundle}
      user={user}
      theme={theme}
      onToggleTheme={toggleTheme}
      onSetTheme={(m) => setTheme(m)}
      onRevoked={() => {
        setNotice("Bu cihazın bağlantısı telefonunuzdan sonlandırıldı.");
        void signOut(bundle.auth);
      }}
    />
  );
}

interface ShellProps {
  bundle: FirebaseBundle;
  user: User;
  theme: "light" | "dark";
  onToggleTheme: () => void;
  onSetTheme: (mode: "light" | "dark") => void;
  onRevoked: () => void;
}

function AuthenticatedWebShell({
  bundle,
  user,
  theme,
  onToggleTheme,
  onSetTheme,
  onRevoked,
}: ShellProps) {
  const { auth, db } = bundle;
  const uid = user.uid;

  const [tab, setTab] = useState<SidebarTab>("chats");
  const [search, setSearch] = useState("");
  const [chatFilter, setChatFilter] = useState<"all" | "unread" | "groups">("all");

  const [myProfile, setMyProfile] = useState<PublicProfile | null>(null);
  const [settings, setSettings] = useState<UserSettings | null>(null);
  const [directory, setDirectory] = useState<PublicProfile[]>([]);
  const [followingIds, setFollowingIds] = useState<Set<string>>(new Set());
  const [chats, setChats] = useState<ChatRoom[]>([]);
  const [statuses, setStatuses] = useState<StatusStory[]>([]);
  const [posts, setPosts] = useState<ProfilePost[]>([]);
  const [savedPostIds, setSavedPostIds] = useState<Set<string>>(new Set());
  const [channels, setChannels] = useState<Channel[]>([]);
  const [subscribedChannelIds, setSubscribedChannelIds] = useState<Set<string>>(new Set());
  const [calls, setCalls] = useState<VoiceCall[]>([]);

  const [activeChatId, setActiveChatId] = useState<string | null>(null);
  const [activeStoryId, setActiveStoryId] = useState<string | null>(null);
  const [activeChannelId, setActiveChannelId] = useState<string | null>(null);
  const [showCreateStatus, setShowCreateStatus] = useState(false);
  const [showCreatePost, setShowCreatePost] = useState(false);
  const [showCreateChannel, setShowCreateChannel] = useState(false);
  const [showNewGroup, setShowNewGroup] = useState(false);

  const [activeCall, setActiveCall] = useState<{
    call: VoiceCall;
    direction: "incoming" | "outgoing";
  } | null>(null);
  const [dismissedCallIds, setDismissedCallIds] = useState<Set<string>>(new Set());

  const effectiveMe: PublicProfile = useMemo(
    () =>
      myProfile || {
        uid,
        username: user.email?.split("@")[0] || "kullanici",
        usernameLower: (user.email?.split("@")[0] || "kullanici").toLowerCase(),
        displayName: user.displayName || user.email?.split("@")[0] || "Kullanıcı",
        photoUrl: user.photoURL || "",
        privateAccount: false,
        allowMessageWithoutFollow: true,
        onlineNow: true,
        followersCount: 0,
        followingCount: 0,
        accountFrozen: false,
      },
    [myProfile, uid, user.displayName, user.email, user.photoURL]
  );

  const directoryMap = useMemo(() => {
    const m = new Map<string, PublicProfile>();
    for (const p of directory) m.set(p.uid, p);
    return m;
  }, [directory]);

  useEffect(() => {
    const unsubs = [
      observeMyProfile(db, uid, setMyProfile),
      observeMySettings(db, uid, setSettings),
      observeDirectory(db, setDirectory),
      observeFollowingIds(db, uid, setFollowingIds),
      observeChats(db, uid, setChats),
      observeStatuses(db, uid, setStatuses),
      observePosts(db, uid, setPosts),
      observeSavedPostIds(db, uid, setSavedPostIds),
      observeChannels(db, uid, setChannels),
      observeChannelSubscriptions(db, uid, setSubscribedChannelIds),
      observeCallHistory(db, uid, setCalls),
      observeOwnDeviceRevocation(db, uid, onRevoked),
    ];

    void updatePresence(db, uid, true);
    void heartbeatWebDevice(db, uid);
    const interval = window.setInterval(() => {
      void heartbeatWebDevice(db, uid);
      void updatePresence(db, uid, true);
    }, 60_000);

    return () => {
      window.clearInterval(interval);
      unsubs.forEach((u) => u());
    };
  }, [db, uid]);

  // Listen for real-time incoming calls from mobile/web
  useEffect(() => {
    if (activeCall) return;
    const ringing = calls.find(
      (c) =>
        c.status === "RINGING" &&
        c.calleeUid === uid &&
        !dismissedCallIds.has(c.id) &&
        Date.now() - timestampToMs(c.createdAt) < 90_000
    );
    if (ringing) {
      playNotificationChime();
      setActiveCall({ call: ringing, direction: "incoming" });
    }
  }, [activeCall, calls, dismissedCallIds, uid]);

  const totalUnread = useMemo(
    () => chats.reduce((sum, c) => sum + (c.unreadCounts?.[uid] || 0), 0),
    [chats, uid]
  );

  const activeChat = useMemo(
    () => chats.find((c) => c.id === activeChatId) || null,
    [chats, activeChatId]
  );

  const activeStory = useMemo(
    () => statuses.find((s) => s.id === activeStoryId) || null,
    [statuses, activeStoryId]
  );

  const activeChannel = useMemo(
    () => channels.find((c) => c.id === activeChannelId) || null,
    [channels, activeChannelId]
  );

  const groupedStatuses = useMemo(() => {
    const byAuthor = new Map<string, StatusStory[]>();
    for (const s of statuses) {
      const list = byAuthor.get(s.authorUid) || [];
      list.push(s);
      byAuthor.set(s.authorUid, list);
    }
    return Array.from(byAuthor.entries()).map(([authorUid, list]) => {
      const sorted = [...list].sort(
        (a, b) => timestampToMs(a.createdAt) - timestampToMs(b.createdAt)
      );
      return {
        authorUid,
        latest: sorted[sorted.length - 1],
        stories: sorted,
      };
    });
  }, [statuses]);

  const activeAuthorStories = useMemo(() => {
    if (!activeStory) return [];
    const group = groupedStatuses.find((g) => g.authorUid === activeStory.authorUid);
    return group ? group.stories : [activeStory];
  }, [activeStory, groupedStatuses]);

  const filteredChannels = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return channels;
    return channels.filter(
      (c) =>
        (c.name || "").toLowerCase().includes(q) ||
        (c.description || "").toLowerCase().includes(q)
    );
  }, [channels, search]);

  const getChatDisplay = (chat: ChatRoom) => {
    if (chat.chatType === "GROUP") {
      return { title: chat.groupName || "Grup", photo: chat.groupPhotoUrl || "", online: false };
    }
    if (chat.id === `self_${uid}`) {
      return { title: chat.groupName || "Siz (Notlar)", photo: effectiveMe.photoUrl || "", online: false };
    }
    const otherUid = (chat.memberUids || []).find((m) => m !== uid) || uid;
    const prof = directoryMap.get(otherUid);
    const sum = chat.memberSummaries?.[otherUid];
    return {
      title: prof?.displayName || sum?.displayName || prof?.username || "Sohbet",
      photo: prof?.photoUrl || sum?.photoUrl || "",
      online: Boolean(prof?.onlineNow),
    };
  };

  const filteredChats = useMemo(() => {
    const q = search.trim().toLowerCase();
    return chats.filter((c) => {
      if (chatFilter === "unread" && !(c.unreadCounts?.[uid] || 0)) return false;
      if (chatFilter === "groups" && c.chatType !== "GROUP") return false;
      if (!q) return true;
      const d = getChatDisplay(c);
      return (
        d.title.toLowerCase().includes(q) ||
        (c.lastMessageText || "").toLowerCase().includes(q)
      );
    });
  }, [chats, chatFilter, search, directoryMap, uid]);

  const filteredContacts = useMemo(() => {
    const q = search.trim().toLowerCase();
    return directory.filter((p) => {
      if (p.uid === uid) return false;
      if (!q) return true;
      return (
        (p.displayName || "").toLowerCase().includes(q) ||
        (p.username || "").toLowerCase().includes(q)
      );
    });
  }, [directory, search, uid]);

  const startDirectChat = async (target: PublicProfile) => {
    const chatId = await getOrCreateDirectChat(db, effectiveMe, target);
    setTab("chats");
    setActiveChatId(chatId);
  };

  const startCall = async (target: PublicProfile, isVideo: boolean) => {
    const mediaType = isVideo ? "VIDEO" : "AUDIO";
    const callId = await createCallDocument(db, effectiveMe, target, mediaType);
    setActiveCall({
      direction: "outgoing",
      call: {
        id: callId,
        callerUid: uid,
        calleeUid: target.uid,
        participantUids: [uid, target.uid],
        callerDisplayName: effectiveMe.displayName,
        callerUsername: effectiveMe.username,
        callerPhotoUrl: effectiveMe.photoUrl,
        calleeDisplayName: target.displayName,
        calleeUsername: target.username,
        calleePhotoUrl: target.photoUrl,
        mediaType,
        status: "RINGING",
      },
    });
  };

  const hasActiveMain =
    (tab === "chats" && Boolean(activeChat)) ||
    (tab === "status" && Boolean(activeStory)) ||
    (tab === "channels" && Boolean(activeChannel)) ||
    tab === "posts" ||
    tab === "profile" ||
    tab === "settings";

  const navItems: { id: SidebarTab; label: string; icon: React.ReactNode; badge?: number }[] = [
    { id: "chats", label: "Sohbetler", icon: <MessageSquare size={20} />, badge: totalUnread },
    { id: "status", label: "Durumlar", icon: <CircleDashed size={20} /> },
    { id: "posts", label: "Gönderiler", icon: <LayoutGrid size={20} /> },
    ...(!settings?.hideChannelsTab
      ? [{ id: "channels" as SidebarTab, label: "Kanallar", icon: <Megaphone size={20} /> }]
      : []),
    { id: "calls", label: "Aramalar", icon: <Phone size={20} /> },
    { id: "contacts", label: "Kişiler", icon: <Users size={20} /> },
    { id: "profile", label: "Profil", icon: <UserIcon size={20} /> },
    { id: "settings", label: "Ayarlar", icon: <Settings size={20} /> },
  ];

  return (
    <div
      className={`app-shell ${hasActiveMain ? "has-active-main" : ""}`}
      data-font-scale={settings?.fontScale || "MEDIUM"}
      data-wallpaper={settings?.chatWallpaper || "default"}
    >
      {/* Desktop Navigation Rail */}
      <nav className="nav-rail" aria-label="Ana menü">
        <div className="brand-mark" style={{ width: 38, height: 38, borderRadius: 12, marginBottom: 6 }}>
          <img src="./imachat-logo.png" alt="İmaChat" className="brand-logo-img" />
        </div>
        {navItems.map((item) => (
          <button
            key={item.id}
            className={`icon-btn ${tab === item.id ? "active" : ""}`}
            title={item.label}
            aria-label={item.label}
            onClick={() => {
              setTab(item.id);
              setSearch("");
            }}
          >
            {item.icon}
            {item.badge && item.badge > 0 ? (
              <span className="badge">{item.badge > 99 ? "99+" : item.badge}</span>
            ) : null}
          </button>
        ))}
        <div className="rail-spacer" />
        <button
          className="icon-btn"
          onClick={onToggleTheme}
          title={theme === "dark" ? "Açık tema" : "Koyu tema"}
          aria-label="Tema değiştir"
        >
          {theme === "dark" ? <Sun size={19} /> : <Moon size={19} />}
        </button>
        <button
          className="icon-btn"
          onClick={() => void signOutWeb(auth, db)}
          title="Çıkış yap"
          aria-label="Çıkış yap"
        >
          <LogOut size={18} />
        </button>
      </nav>

      {/* Sidebar List Pane */}
      <aside className="side-pane">
        <header className="side-header">
          <h2>
            {tab === "chats"
              ? "Sohbetler"
              : tab === "contacts"
                ? "Kişiler"
                : tab === "status"
                  ? "Durumlar"
                  : tab === "posts"
                    ? "Gönderiler"
                    : tab === "channels"
                      ? "Kanallar"
                      : tab === "calls"
                        ? "Aramalar"
                        : tab === "profile"
                          ? "Profil"
                          : "Ayarlar"}
          </h2>
          <div style={{ display: "flex", gap: 4 }}>
            {tab === "chats" ? (
              <button
                className="icon-btn"
                title="Yeni grup"
                aria-label="Yeni grup"
                onClick={() => setShowNewGroup(true)}
              >
                <Plus size={20} />
              </button>
            ) : null}
            {tab === "status" ? (
              <button
                className="icon-btn"
                title="Durum paylaş"
                aria-label="Durum paylaş"
                onClick={() => setShowCreateStatus(true)}
              >
                <Plus size={20} />
              </button>
            ) : null}
            {tab === "posts" ? (
              <button
                className="icon-btn"
                title="Yeni gönderi"
                aria-label="Yeni gönderi"
                onClick={() => setShowCreatePost(true)}
              >
                <Plus size={20} />
              </button>
            ) : null}
            {tab === "channels" ? (
              <button
                className="icon-btn"
                title="Yeni kanal"
                aria-label="Yeni kanal"
                onClick={() => setShowCreateChannel(true)}
              >
                <Plus size={20} />
              </button>
            ) : null}
            {tab === "calls" && calls.length > 0 ? (
              <button
                className="icon-btn"
                title="Arama geçmişini temizle"
                aria-label="Arama geçmişini temizle"
                onClick={() => void hideCallsFromHistory(db, uid, calls.map((c) => c.id))}
              >
                <Trash2 size={18} />
              </button>
            ) : null}
          </div>
        </header>

        {(tab === "chats" || tab === "contacts" || tab === "channels") ? (
          <div className="search-wrap">
            <div className="search-box">
              <Search size={15} color="var(--text-muted)" />
              <input
                placeholder={
                  tab === "chats"
                    ? "Sohbet ara..."
                    : tab === "channels"
                      ? "Kanal ara..."
                      : "Kişi ara..."
                }
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>
          </div>
        ) : null}

        {tab === "chats" ? (
          <div className="filter-pills">
            <button className={`pill ${chatFilter === "all" ? "active" : ""}`} onClick={() => setChatFilter("all")}>
              Tümü
            </button>
            <button className={`pill ${chatFilter === "unread" ? "active" : ""}`} onClick={() => setChatFilter("unread")}>
              Okunmamış
            </button>
            <button className={`pill ${chatFilter === "groups" ? "active" : ""}`} onClick={() => setChatFilter("groups")}>
              Gruplar
            </button>
          </div>
        ) : null}

        <div className="scroll-list">
          {tab === "chats" ? (
            filteredChats.length === 0 ? (
              <div style={{ padding: 24, textAlign: "center", fontSize: 13.5, color: "var(--text-muted)" }}>
                Sohbet bulunamadı. Kişiler sekmesinden yeni bir sohbet başlatabilirsiniz.
              </div>
            ) : (
              filteredChats.map((chat) => {
                const info = getChatDisplay(chat);
                const unread = chat.unreadCounts?.[uid] || 0;
                const time = formatRelativeTime(
                  timestampToMs(chat.lastMessageAt) || timestampToMs(chat.updatedAt)
                );
                return (
                  <button
                    key={chat.id}
                    className={`list-row ${activeChatId === chat.id ? "active" : ""}`}
                    onClick={() => setActiveChatId(chat.id)}
                  >
                    <Avatar name={info.title} photoUrl={info.photo} online={info.online} />
                    <div className="row-meta">
                      <div className="row-top">
                        <span className="row-name">{info.title}</span>
                        <span className="row-time">{time}</span>
                      </div>
                      <div className="row-bottom">
                        <span className="row-preview">
                          {chat.lastMessageText || "Henüz mesaj yok"}
                        </span>
                        {unread > 0 ? <span className="unread-pill">{unread}</span> : null}
                      </div>
                    </div>
                  </button>
                );
              })
            )
          ) : null}

          {tab === "contacts" ? (
            filteredContacts.map((person) => {
              const isFollowing = followingIds.has(person.uid);
              return (
                <div key={person.uid} className="list-row">
                  <Avatar name={person.displayName} photoUrl={person.photoUrl} online={person.onlineNow} />
                  <div className="row-meta">
                    <span className="row-name">{person.displayName}</span>
                    <span className="row-preview">@{person.username}</span>
                  </div>
                  <button
                    className="icon-btn"
                    title="Mesaj gönder"
                    onClick={() => void startDirectChat(person)}
                  >
                    <MessageSquare size={17} />
                  </button>
                  <button
                    className="icon-btn"
                    title="Görüntülü ara"
                    onClick={() => void startCall(person, true)}
                  >
                    <Video size={17} />
                  </button>
                  <button
                    className={`icon-btn ${isFollowing ? "active" : ""}`}
                    title={isFollowing ? "Takibi bırak" : "Takip et"}
                    onClick={() => void toggleFollowUser(db, effectiveMe, person, isFollowing)}
                  >
                    <UserPlus size={17} />
                  </button>
                </div>
              );
            })
          ) : null}

          {tab === "status" ? (
            <div style={{ display: "flex", flexDirection: "column", gap: 4 }}>
              <div className="story-ring-row">
                <button
                  type="button"
                  className="story-ring-item"
                  onClick={() => {
                    const mine = groupedStatuses.find((g) => g.authorUid === uid);
                    if (mine) setActiveStoryId(mine.stories[0].id);
                    else setShowCreateStatus(true);
                  }}
                >
                  <span className="story-ring-avatar own">
                    <Avatar name={effectiveMe.displayName} photoUrl={effectiveMe.photoUrl} />
                    <span
                      className="story-ring-add"
                      onClick={(e) => {
                        e.stopPropagation();
                        setShowCreateStatus(true);
                      }}
                    >
                      <Plus size={12} />
                    </span>
                  </span>
                  <span className="story-ring-name">Durumum</span>
                </button>
                {groupedStatuses
                  .filter((g) => g.authorUid !== uid)
                  .map((g) => (
                    <button
                      key={g.authorUid}
                      type="button"
                      className={`story-ring-item ${activeStory?.authorUid === g.authorUid ? "active" : ""}`}
                      onClick={() => setActiveStoryId(g.stories[0].id)}
                    >
                      <span className="story-ring-avatar unviewed">
                        <Avatar
                          name={g.latest.authorDisplayName}
                          photoUrl={g.latest.authorPhotoUrl}
                        />
                      </span>
                      <span className="story-ring-name">{g.latest.authorDisplayName}</span>
                    </button>
                  ))}
              </div>

              {groupedStatuses.length === 0 ? (
                <div style={{ padding: 24, textAlign: "center", fontSize: 13.5, color: "var(--text-muted)" }}>
                  Aktif durum bulunmuyor. İlk durumu sen paylaş!
                </div>
              ) : (
                groupedStatuses.map((g) => (
                  <button
                    key={g.authorUid}
                    className={`list-row ${activeStory?.authorUid === g.authorUid ? "active" : ""}`}
                    onClick={() => setActiveStoryId(g.stories[0].id)}
                  >
                    <span className="story-list-ring">
                      <Avatar name={g.latest.authorDisplayName} photoUrl={g.latest.authorPhotoUrl} />
                    </span>
                    <div className="row-meta">
                      <span className="row-name">
                        {g.authorUid === uid ? "Durumum" : g.latest.authorDisplayName}
                      </span>
                      <span className="row-preview">
                        {g.stories.length} durum •{" "}
                        {formatRelativeTime(timestampToMs(g.latest.createdAt))}
                      </span>
                    </div>
                  </button>
                ))
              )}
            </div>
          ) : null}

          {tab === "channels" ? (
            filteredChannels.length === 0 ? (
              <div style={{ padding: 24, textAlign: "center", fontSize: 13.5, color: "var(--text-muted)" }}>
                Henüz kanal yok. Sağ üstteki + butonuyla kanal oluşturabilirsiniz.
              </div>
            ) : (
              filteredChannels.map((ch) => {
                const sub = subscribedChannelIds.has(ch.id);
                return (
                  <button
                    key={ch.id}
                    className={`list-row ${activeChannelId === ch.id ? "active" : ""}`}
                    onClick={() => setActiveChannelId(ch.id)}
                  >
                    <Avatar name={ch.name} photoUrl={ch.photoUrl} />
                    <div className="row-meta">
                      <div className="row-top">
                        <span className="row-name">{ch.name}</span>
                        {sub ? <span className="unread-pill" style={{ background: "var(--primary)" }}>Abone</span> : null}
                      </div>
                      <span className="row-preview">
                        {ch.lastMessageText || ch.description || `${ch.subscribersCount || 0} abone`}
                      </span>
                    </div>
                  </button>
                );
              })
            )
          ) : null}

          {tab === "posts" ? (
            <div style={{ padding: 14, display: "flex", flexDirection: "column", gap: 10 }}>
              <button
                type="button"
                className="btn btn-primary"
                style={{ width: "100%" }}
                onClick={() => setShowCreatePost(true)}
              >
                <Plus size={16} /> Yeni Gönderi Oluştur
              </button>
              <div className="card" style={{ padding: 12, gap: 6 }}>
                <strong style={{ fontSize: 13.5 }}>Akış Özeti</strong>
                <span style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                  {posts.length} gönderi • {savedPostIds.size} kaydedilen
                </span>
              </div>
            </div>
          ) : null}

          {tab === "calls" ? (
            calls.length === 0 ? (
              <div style={{ padding: 24, textAlign: "center", fontSize: 13.5, color: "var(--text-muted)" }}>
                Henüz arama kaydı yok.
              </div>
            ) : (
              calls.map((c) => {
                const outgoing = c.callerUid === uid;
                const otherName = outgoing
                  ? c.calleeDisplayName || c.calleeUsername || "Kullanıcı"
                  : c.callerDisplayName || c.callerUsername || "Kullanıcı";
                const otherPhoto = outgoing ? c.calleePhotoUrl : c.callerPhotoUrl;
                const otherUid = outgoing ? c.calleeUid : c.callerUid;
                const missed = !outgoing && (c.status === "MISSED" || c.status === "REJECTED");
                return (
                  <div key={c.id} className="list-row">
                    <Avatar name={otherName} photoUrl={otherPhoto} />
                    <div className="row-meta">
                      <span className="row-name">{otherName}</span>
                      <span className="row-preview" style={{ display: "inline-flex", alignItems: "center", gap: 4 }}>
                        {missed ? (
                          <PhoneMissed size={13} color="var(--danger)" />
                        ) : outgoing ? (
                          <PhoneOutgoing size={13} />
                        ) : (
                          <PhoneIncoming size={13} />
                        )}
                        {c.mediaType === "VIDEO" ? "Görüntülü" : "Sesli"}
                        {c.durationSec ? ` • ${formatCallDuration(c.durationSec)}` : ""}
                        {" • "}
                        {formatRelativeTime(timestampToMs(c.createdAt))}
                      </span>
                    </div>
                    <button
                      className="icon-btn"
                      title="Tekrar ara"
                      onClick={() => {
                        const target = directoryMap.get(otherUid) || {
                          uid: otherUid,
                          username: "kullanici",
                          usernameLower: "kullanici",
                          displayName: otherName,
                          photoUrl: otherPhoto || "",
                          privateAccount: false,
                          allowMessageWithoutFollow: true,
                          onlineNow: false,
                          followersCount: 0,
                          followingCount: 0,
                          accountFrozen: false,
                        };
                        void startCall(target, c.mediaType === "VIDEO");
                      }}
                    >
                      {c.mediaType === "VIDEO" ? <Video size={17} /> : <Phone size={17} />}
                    </button>
                  </div>
                );
              })
            )
          ) : null}

          {tab === "profile" || tab === "settings" ? (
            <div style={{ padding: 14, display: "flex", flexDirection: "column", gap: 10 }}>
              <div className="list-row active">
                <Avatar name={effectiveMe.displayName} photoUrl={effectiveMe.photoUrl} online />
                <div className="row-meta">
                  <span className="row-name">{effectiveMe.displayName}</span>
                  <span className="row-preview">@{effectiveMe.username}</span>
                </div>
              </div>
              <p style={{ fontSize: 12.5, color: "var(--text-muted)", padding: "0 8px" }}>
                Sağ panelden {tab === "profile" ? "profil bilgilerinizi" : "tema, gizlilik ve bağlı cihaz ayarlarınızı"} yönetebilirsiniz.
              </p>
            </div>
          ) : null}
        </div>
      </aside>

      {/* Main Content Pane */}
      {tab === "profile" || tab === "settings" ? (
        <ProfileSettingsPane
          mode={tab}
          auth={auth}
          db={db}
          me={effectiveMe}
          settings={settings}
          theme={theme}
          onToggleTheme={onToggleTheme}
          onSetTheme={onSetTheme}
        />
      ) : tab === "posts" ? (
        <PostsFeedPane
          db={db}
          me={effectiveMe}
          posts={posts}
          followingIds={followingIds}
          savedPostIds={savedPostIds}
          onOpenCreate={() => setShowCreatePost(true)}
        />
      ) : tab === "channels" && activeChannel ? (
        <ChannelDetailPane
          db={db}
          me={effectiveMe}
          channel={activeChannel}
          isSubscribed={subscribedChannelIds.has(activeChannel.id)}
          onBack={() => setActiveChannelId(null)}
        />
      ) : tab === "status" && activeStory ? (
        <StatusViewerPane
          db={db}
          me={effectiveMe}
          story={activeStory}
          stories={activeAuthorStories}
          onSelectStory={(id) => setActiveStoryId(id)}
          onBack={() => setActiveStoryId(null)}
        />
      ) : tab === "chats" && activeChat ? (
        <ChatView
          db={db}
          chat={activeChat}
          me={effectiveMe}
          directoryMap={directoryMap}
          enterToSend={settings?.enterToSend ?? true}
          onBack={() => setActiveChatId(null)}
          onStartCall={(target, isVideo) => void startCall(target, isVideo)}
        />
      ) : (
        <main className="main-pane">
          <div className="empty-pane">
            <div className="brand-mark" style={{ width: 64, height: 64, borderRadius: 20 }}>
              <img src="./imachat-logo.png" alt="İmaChat" className="brand-logo-img" />
            </div>
            <h2 style={{ fontSize: 22, fontWeight: 800, color: "var(--text-primary)" }}>
              İmaChat Web&apos;e Hoş Geldiniz
            </h2>
            <p style={{ maxWidth: 380, fontSize: 14, lineHeight: 1.55 }}>
              Sol listeden bir sohbet, kanal, gönderi veya durum seçin. Tüm mesajlarınız, dosyalarınız,
              durumlarınız ve aramalarınız telefonunuzla anlık senkronize edilir.
            </p>
          </div>
        </main>
      )}

      {/* Mobile Bottom Navigation */}
      <nav className="mobile-bottom-nav" aria-label="Alt menü">
        {navItems.map((item) => (
          <button
            key={item.id}
            className={`icon-btn ${tab === item.id ? "active" : ""}`}
            aria-label={item.label}
            title={item.label}
            onClick={() => {
              setTab(item.id);
              setActiveChatId(null);
              setActiveStoryId(null);
              setActiveChannelId(null);
            }}
          >
            {item.icon}
            {item.badge && item.badge > 0 ? (
              <span className="badge">{item.badge > 99 ? "99+" : item.badge}</span>
            ) : null}
          </button>
        ))}
      </nav>

      {showCreateStatus ? (
        <CreateStatusModal
          db={db}
          me={effectiveMe}
          defaultPrivacy={settings?.statusPrivacyDefault || "PUBLIC"}
          onClose={() => setShowCreateStatus(false)}
        />
      ) : null}

      {showCreatePost ? (
        <CreatePostModal
          db={db}
          me={effectiveMe}
          onClose={() => setShowCreatePost(false)}
        />
      ) : null}

      {showCreateChannel ? (
        <CreateChannelModal
          db={db}
          me={effectiveMe}
          onClose={() => setShowCreateChannel(false)}
          onCreated={(channelId) => {
            setShowCreateChannel(false);
            setTab("channels");
            setActiveChannelId(channelId);
          }}
        />
      ) : null}

      {showNewGroup ? (
        <NewGroupModal
          db={db}
          me={effectiveMe}
          directory={directory.filter((p) => p.uid !== uid)}
          onClose={() => setShowNewGroup(false)}
          onCreated={(chatId) => {
            setShowNewGroup(false);
            setTab("chats");
            setActiveChatId(chatId);
          }}
        />
      ) : null}

      {activeCall ? (
        <CallOverlay
          db={db}
          myUid={uid}
          call={activeCall.call}
          direction={activeCall.direction}
          onClose={() => {
            setDismissedCallIds((prev) => new Set(prev).add(activeCall.call.id));
            setActiveCall(null);
          }}
        />
      ) : null}
    </div>
  );
}

function NewGroupModal({
  db,
  me,
  directory,
  onClose,
  onCreated,
}: {
  db: FirebaseBundle["db"];
  me: PublicProfile;
  directory: PublicProfile[];
  onClose: () => void;
  onCreated: (chatId: string) => void;
}) {
  const [name, setName] = useState("");
  const [desc, setDesc] = useState("");
  const [selected, setSelected] = useState<Set<string>>(new Set());
  const [busy, setBusy] = useState(false);

  const toggle = (id: string) => {
    setSelected((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  const handleSubmit = async (ev: React.FormEvent) => {
    ev.preventDefault();
    if (!name.trim()) return;
    setBusy(true);
    try {
      const members = directory.filter((p) => selected.has(p.uid));
      const chatId = await createGroupChat(db, me, name, desc, members);
      onCreated(chatId);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3>Yeni Grup Oluştur</h3>
          <button className="icon-btn" onClick={onClose} aria-label="Kapat">
            <X size={18} />
          </button>
        </div>
        <form onSubmit={handleSubmit} style={{ display: "flex", flexDirection: "column", gap: 12 }}>
          <div className="field">
            <label>Grup adı</label>
            <input className="input" value={name} onChange={(e) => setName(e.target.value)} required maxLength={80} />
          </div>
          <div className="field">
            <label>Açıklama</label>
            <input className="input" value={desc} onChange={(e) => setDesc(e.target.value)} maxLength={300} />
          </div>
          <div style={{ maxHeight: 200, overflowY: "auto", display: "flex", flexDirection: "column", gap: 4 }}>
            {directory.map((p) => (
              <label key={p.uid} className="list-row" style={{ cursor: "pointer" }}>
                <input
                  type="checkbox"
                  checked={selected.has(p.uid)}
                  onChange={() => toggle(p.uid)}
                />
                <Avatar name={p.displayName} photoUrl={p.photoUrl} size="sm" />
                <span className="row-name">{p.displayName}</span>
              </label>
            ))}
          </div>
          <button className="btn btn-primary" type="submit" disabled={busy || !name.trim()}>
            {busy ? "Oluşturuluyor..." : "Grubu Oluştur"}
          </button>
        </form>
      </div>
    </div>
  );
}
