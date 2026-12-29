import { useEffect, useState } from "react";
import type { Auth } from "firebase/auth";
import type { Firestore } from "firebase/firestore";
import {
  Camera,
  Laptop,
  LogOut,
  Moon,
  Save,
  Sun,
  Unlink,
} from "lucide-react";
import { signOutWeb } from "../services/authService";
import {
  observeLinkedDevices,
  revokeLinkedDevice,
  updateMyProfile,
  updateUserSettings,
} from "../services/socialService";
import type { LinkedDevice, PublicProfile, UserSettings } from "../types";
import {
  compressImageToDataUrl,
  formatRelativeTime,
  getOrCreateDeviceId,
  timestampToMs,
} from "../utils/media";
import { Avatar } from "./Avatar";

interface ProfileSettingsPaneProps {
  mode: "profile" | "settings";
  auth: Auth;
  db: Firestore;
  me: PublicProfile;
  settings: UserSettings | null;
  theme: "light" | "dark";
  onToggleTheme: () => void;
}

export function ProfileSettingsPane({
  mode,
  auth,
  db,
  me,
  settings,
  theme,
  onToggleTheme,
}: ProfileSettingsPaneProps) {
  const [displayName, setDisplayName] = useState(me.displayName || "");
  const [bio, setBio] = useState(me.bio || "");
  const [city, setCity] = useState(me.city || "");
  const [website, setWebsite] = useState(me.website || "");
  const [photoUrl, setPhotoUrl] = useState(me.photoUrl || "");
  const [saving, setSaving] = useState(false);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [devices, setDevices] = useState<LinkedDevice[]>([]);
  const ownDeviceId = getOrCreateDeviceId();

  useEffect(() => {
    setDisplayName(me.displayName || "");
    setBio(me.bio || "");
    setCity(me.city || "");
    setWebsite(me.website || "");
    setPhotoUrl(me.photoUrl || "");
  }, [me.uid, me.displayName, me.bio, me.city, me.website, me.photoUrl]);

  useEffect(() => {
    const unsub = observeLinkedDevices(db, me.uid, setDevices);
    return () => unsub();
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
    try {
      await updateUserSettings(db, me.uid, settings, patch);
    } catch {
      setFeedback("Ayar kaydedilemedi.");
    }
  };

  return (
    <div className="main-pane" style={{ background: "var(--bg-app)", overflowY: "auto" }}>
      <div
        style={{
          width: "100%",
          maxWidth: 640,
          margin: "0 auto",
          padding: 20,
          display: "flex",
          flexDirection: "column",
          gap: 16,
        }}
      >
        <h2 style={{ fontSize: 22, fontWeight: 800 }}>
          {mode === "profile" ? "Profilim" : "Ayarlar & Bağlı Cihazlar"}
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
                <label className="btn btn-secondary" style={{ minHeight: 36, padding: "6px 12px", width: "fit-content", cursor: "pointer" }}>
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
            <div className="card">
              <h3 style={{ fontSize: 15, fontWeight: 700 }}>Görünüm & Bildirimler</h3>
              <div className="setting-row">
                <div>
                  <strong>Tema</strong>
                  <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                    {theme === "dark" ? "Koyu tema aktif" : "Açık tema aktif"}
                  </div>
                </div>
                <button className="btn btn-secondary" onClick={onToggleTheme}>
                  {theme === "dark" ? <Sun size={16} /> : <Moon size={16} />}
                  {theme === "dark" ? "Açık" : "Koyu"}
                </button>
              </div>
              <div className="setting-row">
                <div>
                  <strong>Okundu bilgisi</strong>
                  <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                    Diğer kullanıcılar mesajı okuduğunuzu görsün
                  </div>
                </div>
                <input
                  type="checkbox"
                  checked={settings?.readReceiptsEnabled ?? true}
                  onChange={(e) => void handleSettingChange({ readReceiptsEnabled: e.target.checked })}
                />
              </div>
              <div className="setting-row">
                <div>
                  <strong>Çevrimiçi durumu</strong>
                  <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                    Aktif olduğunuzda diğerlerine göster
                  </div>
                </div>
                <input
                  type="checkbox"
                  checked={settings?.onlineStatusVisible ?? true}
                  onChange={(e) => void handleSettingChange({ onlineStatusVisible: e.target.checked })}
                />
              </div>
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
            </div>

            <div className="card">
              <h3 style={{ fontSize: 15, fontWeight: 700 }}>Bağlı Cihazlar ({devices.length})</h3>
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
                          <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                            {dev.browser} • {dev.os} •{" "}
                            {formatRelativeTime(timestampToMs(dev.lastActiveAt))}
                          </div>
                        </div>
                      </div>
                      <button
                        className="btn btn-danger-soft"
                        style={{ minHeight: 34, padding: "4px 10px" }}
                        onClick={() => void revokeLinkedDevice(db, me.uid, dev)}
                      >
                        <Unlink size={14} /> Çıkar
                      </button>
                    </div>
                  );
                })
              )}
            </div>

            <button
              className="btn btn-danger"
              onClick={() => void signOutWeb(auth, db)}
              style={{ width: "fit-content" }}
            >
              <LogOut size={16} /> Oturumu Kapat
            </button>
          </>
        )}
      </div>
    </div>
  );
}
