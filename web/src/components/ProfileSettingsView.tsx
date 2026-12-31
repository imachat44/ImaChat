import { useEffect, useState } from "react";
import { sendPasswordResetEmail, type Auth } from "firebase/auth";
import type { Firestore } from "firebase/firestore";
import {
  Bell,
  Camera,
  KeyRound,
  Laptop,
  LogOut,
  Palette,
  Phone,
  Save,
  Shield,
  ShieldOff,
  Sun,
  Moon,
  Unlink,
} from "lucide-react";
import { signOutWeb } from "../services/authService";
import {
  observeBlockedUsers,
  observeLinkedDevices,
  revokeLinkedDevice,
  unblockUser,
  updateAccountPrivacy,
  updateMyProfile,
  updateUserSettings,
} from "../services/socialService";
import type { BlockedUser, LinkedDevice, PublicProfile, ThemeMode, UserSettings } from "../types";
import {
  compressImageToDataUrl,
  formatRelativeTime,
  getOrCreateDeviceId,
  timestampToMs,
} from "../utils/media";
import { Avatar } from "./Avatar";

const WALLPAPER_OPTIONS = [
  { id: "default", label: "Varsayılan", swatch: "linear-gradient(135deg,#e2e8f0,#f8fafc)" },
  { id: "ocean", label: "Okyanus", swatch: "linear-gradient(135deg,#0ea5e9,#1d4ed8)" },
  { id: "slate", label: "Arduvaz", swatch: "linear-gradient(135deg,#334155,#64748b)" },
  { id: "midnight", label: "Gece", swatch: "linear-gradient(135deg,#0f172a,#1e3a8a)" },
  { id: "sky", label: "Gökyüzü", swatch: "linear-gradient(135deg,#dbeafe,#eff6ff)" },
];

interface ProfileSettingsPaneProps {
  mode: "profile" | "settings";
  auth: Auth;
  db: Firestore;
  me: PublicProfile;
  settings: UserSettings | null;
  theme: "light" | "dark";
  onToggleTheme: () => void;
  onSetTheme?: (mode: "light" | "dark") => void;
}

export function ProfileSettingsPane({
  mode,
  auth,
  db,
  me,
  settings,
  theme,
  onToggleTheme,
  onSetTheme,
}: ProfileSettingsPaneProps) {
  const [displayName, setDisplayName] = useState(me.displayName || "");
  const [bio, setBio] = useState(me.bio || "");
  const [city, setCity] = useState(me.city || "");
  const [website, setWebsite] = useState(me.website || "");
  const [photoUrl, setPhotoUrl] = useState(me.photoUrl || "");
  const [saving, setSaving] = useState(false);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [devices, setDevices] = useState<LinkedDevice[]>([]);
  const [blockedUsers, setBlockedUsers] = useState<BlockedUser[]>([]);
  const [resetBusy, setResetBusy] = useState(false);
  const ownDeviceId = getOrCreateDeviceId();

  useEffect(() => {
    setDisplayName(me.displayName || "");
    setBio(me.bio || "");
    setCity(me.city || "");
    setWebsite(me.website || "");
    setPhotoUrl(me.photoUrl || "");
  }, [me.uid, me.displayName, me.bio, me.city, me.website, me.photoUrl]);

  useEffect(() => {
    const unsubDevices = observeLinkedDevices(db, me.uid, setDevices);
    const unsubBlocked = observeBlockedUsers(db, me.uid, setBlockedUsers);
    return () => {
      unsubDevices();
      unsubBlocked();
    };
  }, [db, me.uid]);

  const handleSaveProfile = async (ev: React.FormEvent) => {
    ev.preventDefault();
    setSaving(true);
    setFeedback(null);
    try {
      await updateMyProfile(db, me.uid, { displayName, bio, city, website, photoUrl });
      setFeedback("Profil bilgileri güncellendi.");
    } catch {
      setFeedback("Profil güncellenemedi.");
    } finally {
      setSaving(false);
    }
  };

  const handlePickAvatar = async (file: File) => {
    try {
      const compressed = await compressImageToDataUrl(file, 512, 220_000);
      setPhotoUrl(compressed);
    } catch {
      setFeedback("Görsel sıkıştırılamadı.");
    }
  };

  const handleSettingChange = async (patch: Partial<UserSettings>) => {
    setFeedback(null);
    try {
      await updateUserSettings(db, me.uid, settings, patch);
    } catch {
      setFeedback("Ayar kaydedilemedi.");
    }
  };

  const handlePrivacyToggle = async (patch: {
    privateAccount?: boolean;
    allowMessageWithoutFollow?: boolean;
  }) => {
    setFeedback(null);
    try {
      await updateAccountPrivacy(db, me.uid, patch);
      setFeedback("Gizlilik ayarı güncellendi.");
    } catch {
      setFeedback("Gizlilik ayarı kaydedilemedi.");
    }
  };

  const handleThemeSelect = async (next: ThemeMode) => {
    if (next === "LIGHT") onSetTheme?.("light");
    else if (next === "DARK") onSetTheme?.("dark");
    else if (next === "SYSTEM") {
      const prefersDark = window.matchMedia("(prefers-color-scheme: dark)").matches;
      onSetTheme?.(prefersDark ? "dark" : "light");
    }
    await handleSettingChange({ themeMode: next });
  };

  const handleSendPasswordReset = async () => {
    const email = auth.currentUser?.email;
    if (!email) {
      setFeedback("Bu hesapta kayıtlı bir e-posta adresi bulunamadı.");
      return;
    }
    setResetBusy(true);
    setFeedback(null);
    try {
      await sendPasswordResetEmail(auth, email);
      setFeedback(`Şifre sıfırlama bağlantısı ${email} adresine gönderildi.`);
    } catch {
      setFeedback("Şifre sıfırlama e-postası gönderilemedi.");
    } finally {
      setResetBusy(false);
    }
  };

  const email = auth.currentUser?.email || "";

  return (
    <div className="main-pane" style={{ background: "var(--bg-app)", overflowY: "auto" }}>
      <div className="settings-container">
        <h2 style={{ fontSize: 22, fontWeight: 800 }}>
          {mode === "profile" ? "Profilim" : "Ayarlar"}
        </h2>

        {feedback ? <div className="alert alert-info">{feedback}</div> : null}

        {mode === "profile" ? (
          <form className="card" onSubmit={handleSaveProfile}>
            <div style={{ display: "flex", alignItems: "center", gap: 16 }}>
              <Avatar name={displayName || me.username} photoUrl={photoUrl} size="lg" />
              <div style={{ display: "flex", flexDirection: "column", gap: 6 }}>
                <strong>@{me.username}</strong>
                <span style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                  {me.followersCount || 0} takipçi • {me.followingCount || 0} takip
                </span>
                <label
                  className="btn btn-secondary"
                  style={{ minHeight: 38, padding: "6px 12px", width: "fit-content", cursor: "pointer" }}
                >
                  <Camera size={15} /> Fotoğraf Değiştir
                  <input
                    type="file"
                    accept="image/*"
                    hidden
                    onChange={(e) => {
                      const f = e.target.files?.[0];
                      if (f) void handlePickAvatar(f);
                    }}
                  />
                </label>
              </div>
            </div>

            <div className="field">
              <label>Görünen ad</label>
              <input className="input" value={displayName} onChange={(e) => setDisplayName(e.target.value)} maxLength={60} />
            </div>
            <div className="field">
              <label>Hakkımda</label>
              <textarea className="textarea" rows={3} value={bio} onChange={(e) => setBio(e.target.value)} maxLength={300} />
            </div>
            <div className="field">
              <label>Şehir</label>
              <input className="input" value={city} onChange={(e) => setCity(e.target.value)} maxLength={80} />
            </div>
            <div className="field">
              <label>Web sitesi</label>
              <input className="input" value={website} onChange={(e) => setWebsite(e.target.value)} maxLength={200} />
            </div>
            <button className="btn btn-primary" type="submit" disabled={saving}>
              <Save size={16} /> {saving ? "Kaydediliyor..." : "Değişiklikleri Kaydet"}
            </button>
          </form>
        ) : (
          <>
            {/* 1. Appearance & Chat */}
            <div className="card">
              <h3 className="settings-card-title">
                <Palette size={17} /> Görünüm & Sohbet
              </h3>
              <div className="setting-row">
                <div>
                  <strong>Tema</strong>
                  <div className="setting-sub">
                    {theme === "dark" ? "Koyu tema aktif" : "Açık tema aktif"}
                  </div>
                </div>
                <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                  <button
                    type="button"
                    className={`pill ${(settings?.themeMode || (theme === "dark" ? "DARK" : "LIGHT")) === "LIGHT" ? "active" : ""}`}
                    onClick={() => void handleThemeSelect("LIGHT")}
                  >
                    <Sun size={13} /> Açık
                  </button>
                  <button
                    type="button"
                    className={`pill ${(settings?.themeMode || (theme === "dark" ? "DARK" : "LIGHT")) === "DARK" ? "active" : ""}`}
                    onClick={() => void handleThemeSelect("DARK")}
                  >
                    <Moon size={13} /> Koyu
                  </button>
                  <button
                    type="button"
                    className={`pill ${settings?.themeMode === "SYSTEM" ? "active" : ""}`}
                    onClick={() => void handleThemeSelect("SYSTEM")}
                  >
                    Sistem
                  </button>
                </div>
              </div>

              <div className="setting-row">
                <div>
                  <strong>Hızlı tema geçişi</strong>
                  <div className="setting-sub">Arayüzü anında açık/koyu değiştir</div>
                </div>
                <button type="button" className="btn btn-secondary" onClick={onToggleTheme}>
                  {theme === "dark" ? <Sun size={15} /> : <Moon size={15} />}
                  {theme === "dark" ? "Açık" : "Koyu"}
                </button>
              </div>

              <div className="setting-row">
                <div>
                  <strong>Yazı boyutu</strong>
                  <div className="setting-sub">Mesaj ve sohbet metin boyutunu ayarlar</div>
                </div>
                <select
                  className="select"
                  style={{ width: 140 }}
                  value={settings?.fontScale || "MEDIUM"}
                  onChange={(e) =>
                    void handleSettingChange({
                      fontScale: e.target.value as "SMALL" | "MEDIUM" | "LARGE",
                    })
                  }
                >
                  <option value="SMALL">Küçük</option>
                  <option value="MEDIUM">Orta</option>
                  <option value="LARGE">Büyük</option>
                </select>
              </div>

              <div className="field">
                <label>Sohbet duvar kağıdı</label>
                <div className="wallpaper-grid">
                  {WALLPAPER_OPTIONS.map((wp) => {
                    const active = (settings?.chatWallpaper || "default") === wp.id;
                    return (
                      <button
                        type="button"
                        key={wp.id}
                        className={`wallpaper-chip ${active ? "active" : ""}`}
                        onClick={() => void handleSettingChange({ chatWallpaper: wp.id })}
                      >
                        <span className="wallpaper-swatch" style={{ background: wp.swatch }} />
                        <span>{wp.label}</span>
                      </button>
                    );
                  })}
                </div>
              </div>

              <ToggleRow
                title="Enter tuşu ile gönder"
                sub="Kapalıyken yeni satır ekler, göndermek için butona basın"
                checked={settings?.enterToSend ?? true}
                onChange={(v) => void handleSettingChange({ enterToSend: v })}
              />
              <ToggleRow
                title="Medyayı otomatik indir"
                sub="Fotoğraf ve sesli mesajları otomatik yükle"
                checked={settings?.autoDownloadMedia ?? true}
                onChange={(v) => void handleSettingChange({ autoDownloadMedia: v })}
              />
              <ToggleRow
                title="Sohbet yedekleme"
                sub="Bulut yedekleme tercihini etkinleştir"
                checked={settings?.chatBackupEnabled ?? false}
                onChange={(v) => void handleSettingChange({ chatBackupEnabled: v })}
              />
              <ToggleRow
                title="Kanallar sekmesini gizle"
                sub="Alt ve yan menüde Kanallar sekmesini gizler"
                checked={settings?.hideChannelsTab ?? false}
                onChange={(v) => void handleSettingChange({ hideChannelsTab: v })}
              />
            </div>

            {/* 2. Notifications */}
            <div className="card">
              <h3 className="settings-card-title">
                <Bell size={17} /> Bildirimler
              </h3>
              <ToggleRow
                title="Mesaj bildirimleri"
                sub="Birebir sohbet bildirimleri"
                checked={settings?.msgNotifications ?? true}
                onChange={(v) => void handleSettingChange({ msgNotifications: v })}
              />
              <ToggleRow
                title="Grup bildirimleri"
                sub="Grup mesajları için uyarı al"
                checked={settings?.groupNotifications ?? true}
                onChange={(v) => void handleSettingChange({ groupNotifications: v })}
              />
              <ToggleRow
                title="Arama bildirimleri"
                sub="Gelen sesli ve görüntülü aramaları bildir"
                checked={settings?.callNotifications ?? true}
                onChange={(v) => void handleSettingChange({ callNotifications: v })}
              />
              <ToggleRow
                title="Durum bildirimleri"
                sub="Takip ettiğin kişilerin yeni durumları"
                checked={settings?.statusNotifications ?? true}
                onChange={(v) => void handleSettingChange({ statusNotifications: v })}
              />
              <ToggleRow
                title="Takip istekleri"
                sub="Yeni takip isteği geldiğinde bildir"
                checked={settings?.followRequestNotifications ?? true}
                onChange={(v) => void handleSettingChange({ followRequestNotifications: v })}
              />
              <ToggleRow
                title="Yeni takipçiler"
                sub="Biri seni takip ettiğinde bildir"
                checked={settings?.newFollowerNotifications ?? true}
                onChange={(v) => void handleSettingChange({ newFollowerNotifications: v })}
              />
              <ToggleRow
                title="Beğeni ve yorumlar"
                sub="Gönderi ve durum etkileşimlerini bildir"
                checked={settings?.likeCommentNotifications ?? true}
                onChange={(v) => void handleSettingChange({ likeCommentNotifications: v })}
              />
              <ToggleRow
                title="Bildirim sesi"
                sub="Tarayıcı içinde gelen mesaj ve arama sesi çal"
                checked={settings?.soundEnabled ?? true}
                onChange={(v) => void handleSettingChange({ soundEnabled: v })}
              />
              <ToggleRow
                title="Titreşim"
                sub="Desteklenen cihazlarda titreşimli bildirim"
                checked={settings?.vibrateEnabled ?? true}
                onChange={(v) => void handleSettingChange({ vibrateEnabled: v })}
              />
            </div>

            {/* 3. Privacy & Security */}
            <div className="card">
              <h3 className="settings-card-title">
                <Shield size={17} /> Gizlilik & Güvenlik
              </h3>
              <ToggleRow
                title="Gizli hesap"
                sub="Sadece onayladığınız takipçiler paylaşımlarınızı görsün"
                checked={Boolean(me.privateAccount)}
                onChange={(v) => void handlePrivacyToggle({ privateAccount: v })}
              />
              <ToggleRow
                title="Takip etmeden mesaja izin ver"
                sub="Kapalıyken sadece takipçileriniz size yazabilir"
                checked={me.allowMessageWithoutFollow ?? true}
                onChange={(v) => void handlePrivacyToggle({ allowMessageWithoutFollow: v })}
              />
              <ToggleRow
                title="Son görülme"
                sub="Son aktif olduğunuz zamanı diğerlerine göster"
                checked={settings?.lastSeenVisible ?? true}
                onChange={(v) => void handleSettingChange({ lastSeenVisible: v })}
              />
              <ToggleRow
                title="Çevrimiçi durumu"
                sub="Aktif olduğunuzda yeşil nokta göster"
                checked={settings?.onlineStatusVisible ?? true}
                onChange={(v) => void handleSettingChange({ onlineStatusVisible: v })}
              />
              <ToggleRow
                title="Okundu bilgisi"
                sub="Mavi tik ile mesajı okuduğunuzu paylaşın"
                checked={settings?.readReceiptsEnabled ?? true}
                onChange={(v) => void handleSettingChange({ readReceiptsEnabled: v })}
              />
              <div className="setting-row">
                <div>
                  <strong>Kimler mesaj atabilir?</strong>
                </div>
                <select
                  className="select"
                  style={{ width: 160 }}
                  value={settings?.whoCanMessage || "EVERYONE"}
                  onChange={(e) =>
                    void handleSettingChange({
                      whoCanMessage: e.target.value as "EVERYONE" | "FOLLOWERS" | "NOBODY",
                    })
                  }
                >
                  <option value="EVERYONE">Herkes</option>
                  <option value="FOLLOWERS">Takipçiler</option>
                  <option value="NOBODY">Hiç kimse</option>
                </select>
              </div>
              <div className="setting-row">
                <div>
                  <strong>Kimler arayabilir?</strong>
                </div>
                <select
                  className="select"
                  style={{ width: 160 }}
                  value={settings?.whoCanCall || "EVERYONE"}
                  onChange={(e) =>
                    void handleSettingChange({
                      whoCanCall: e.target.value as "EVERYONE" | "FOLLOWERS" | "NOBODY",
                    })
                  }
                >
                  <option value="EVERYONE">Herkes</option>
                  <option value="FOLLOWERS">Takipçiler</option>
                  <option value="NOBODY">Hiç kimse</option>
                </select>
              </div>
              <div className="setting-row">
                <div>
                  <strong>Varsayılan durum gizliliği</strong>
                </div>
                <select
                  className="select"
                  style={{ width: 160 }}
                  value={settings?.statusPrivacyDefault || "PUBLIC"}
                  onChange={(e) =>
                    void handleSettingChange({
                      statusPrivacyDefault: e.target.value as "PUBLIC" | "FOLLOWERS" | "CLOSE_FRIENDS",
                    })
                  }
                >
                  <option value="PUBLIC">Herkes</option>
                  <option value="FOLLOWERS">Takipçiler</option>
                  <option value="CLOSE_FRIENDS">Yakın Arkadaşlar</option>
                </select>
              </div>
            </div>

            {/* 4. Calls */}
            <div className="card">
              <h3 className="settings-card-title">
                <Phone size={17} /> Aramalar
              </h3>
              <ToggleRow
                title="Varsayılan hoparlör"
                sub="Mobil uygulamada aramaları hoparlörle başlat"
                checked={settings?.callSpeakerDefault ?? false}
                onChange={(v) => void handleSettingChange({ callSpeakerDefault: v })}
              />
              <ToggleRow
                title="Gürültü engelleme"
                sub="Görüşmelerde arka plan seslerini azalt"
                checked={settings?.callNoiseSuppression ?? true}
                onChange={(v) => void handleSettingChange({ callNoiseSuppression: v })}
              />
              <ToggleRow
                title="Arama titreşimi"
                sub="Gelen aramalarda titreşim kullan"
                checked={settings?.callVibrate ?? true}
                onChange={(v) => void handleSettingChange({ callVibrate: v })}
              />
            </div>

            {/* 5. Blocked Users */}
            <div className="card">
              <h3 className="settings-card-title">
                <ShieldOff size={17} /> Engellenen Kullanıcılar ({blockedUsers.length})
              </h3>
              {blockedUsers.length === 0 ? (
                <p style={{ fontSize: 13, color: "var(--text-muted)" }}>
                  Engellenmiş kullanıcı bulunmuyor.
                </p>
              ) : (
                blockedUsers.map((b) => (
                  <div key={b.blockedUid} className="setting-row">
                    <div>
                      <strong style={{ fontSize: 14 }}>{b.blockedDisplayName}</strong>
                      <div className="setting-sub">@{b.blockedUsername}</div>
                    </div>
                    <button
                      type="button"
                      className="btn btn-secondary"
                      style={{ minHeight: 36, padding: "4px 12px" }}
                      onClick={() => void unblockUser(db, me.uid, b.blockedUid)}
                    >
                      Engeli Kaldır
                    </button>
                  </div>
                ))
              )}
            </div>

            {/* 6. Linked Devices */}
            <div className="card">
              <h3 className="settings-card-title">
                <Laptop size={17} /> Bağlı Cihazlar ({devices.length})
              </h3>
              {devices.length === 0 ? (
                <p style={{ fontSize: 13, color: "var(--text-muted)" }}>
                  Kayıtlı bağlı cihaz bulunamadı.
                </p>
              ) : (
                devices.map((dev) => {
                  const isThis = dev.deviceId === ownDeviceId;
                  return (
                    <div key={dev.deviceId} className="setting-row">
                      <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
                        <Laptop size={18} color="var(--primary)" />
                        <div>
                          <strong style={{ fontSize: 14 }}>
                            {dev.deviceName} {isThis ? "(Bu tarayıcı)" : ""}
                          </strong>
                          <div className="setting-sub">
                            {dev.browser} • {dev.os} •{" "}
                            {formatRelativeTime(timestampToMs(dev.lastActiveAt))}
                          </div>
                        </div>
                      </div>
                      <button
                        type="button"
                        className="btn btn-danger-soft"
                        style={{ minHeight: 36, padding: "4px 10px" }}
                        onClick={() => void revokeLinkedDevice(db, me.uid, dev)}
                      >
                        <Unlink size={14} /> Çıkar
                      </button>
                    </div>
                  );
                })
              )}
            </div>

            {/* 7. Account */}
            <div className="card">
              <h3 className="settings-card-title">
                <KeyRound size={17} /> Hesap
              </h3>
              <div className="setting-row">
                <div>
                  <strong>@{me.username}</strong>
                  <div className="setting-sub">{email || "E-posta tanımlı değil"}</div>
                </div>
                {email ? (
                  <button
                    type="button"
                    className="btn btn-secondary"
                    disabled={resetBusy}
                    onClick={() => void handleSendPasswordReset()}
                  >
                    {resetBusy ? "Gönderiliyor..." : "Şifre Sıfırlama Bağlantısı"}
                  </button>
                ) : null}
              </div>
              <button
                type="button"
                className="btn btn-danger"
                onClick={() => void signOutWeb(auth, db)}
                style={{ width: "fit-content" }}
              >
                <LogOut size={16} /> Oturumu Kapat
              </button>
            </div>
          </>
        )}
      </div>
    </div>
  );
}

function ToggleRow({
  title,
  sub,
  checked,
  onChange,
}: {
  title: string;
  sub: string;
  checked: boolean;
  onChange: (next: boolean) => void;
}) {
  return (
    <label className="setting-row" style={{ cursor: "pointer" }}>
      <div>
        <strong>{title}</strong>
        <div className="setting-sub">{sub}</div>
      </div>
      <input
        type="checkbox"
        className="toggle-check"
        checked={checked}
        onChange={(e) => onChange(e.target.checked)}
      />
    </label>
  );
}
