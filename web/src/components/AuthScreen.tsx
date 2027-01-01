import { useEffect, useRef, useState } from "react";
import QRCode from "qrcode";
import type { Auth } from "firebase/auth";
import type { Firestore } from "firebase/firestore";
import {
  CheckCircle2,
  KeyRound,
  Moon,
  QrCode,
  RefreshCw,
  ShieldCheck,
  Sun,
} from "lucide-react";
import {
  createWebLinkSession,
  mapAuthError,
  observeWebLinkSession,
  signInWithGoogle,
  signInWithIdentifier,
  tryCompleteQrSignIn,
} from "../services/authService";
import type { WebLinkSession } from "../types";

import {
  DEFAULT_PROJECT_ID,
  hasSavedCustomFirebaseOptions,
  resetCustomFirebaseOptions,
  saveCustomFirebaseOptions,
} from "../firebase";

interface AuthScreenProps {
  auth: Auth;
  db: Firestore;
  projectId?: string;
  theme: "light" | "dark";
  onToggleTheme: () => void;
  notice?: string | null;
}

export function AuthScreen({
  auth,
  db,
  projectId,
  theme,
  onToggleTheme,
  notice,
}: AuthScreenProps) {
  const [mode, setMode] = useState<"qr" | "password">("password");
  const [session, setSession] = useState<WebLinkSession | null>(null);
  const [qrLoading, setQrLoading] = useState(false);
  const [secondsLeft, setSecondsLeft] = useState(300);
  const [qrStatusText, setQrStatusText] = useState<string>("");
  const [qrApprovedHint, setQrApprovedHint] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [showApiKeyOverride, setShowApiKeyOverride] = useState(false);
  const [overrideApiKey, setOverrideApiKey] = useState("");
  const [pendingSessionId, setPendingSessionId] = useState<string | undefined>(undefined);

  const [identifier, setIdentifier] = useState("");
  const [password, setPassword] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [googleSubmitting, setGoogleSubmitting] = useState(false);

  const [qrApprovedUser, setQrApprovedUser] = useState<{
    displayName: string;
    username: string;
  } | null>(null);

  const qrCanvasRef = useRef<HTMLCanvasElement | null>(null);
  const passwordInputRef = useRef<HTMLInputElement | null>(null);
  const handledApprovalRef = useRef<string | null>(null);

  const startNewQrSession = async () => {
    setError(null);
    setQrApprovedHint(null);
    setQrApprovedUser(null);
    setQrStatusText("");
    setQrLoading(true);
    handledApprovalRef.current = null;
    try {
      const created = await createWebLinkSession(db);
      setSession(created);
      setSecondsLeft(300);
      setPendingSessionId(created.sessionId);
    } catch (err) {
      setError(`QR oturumu oluşturulamadı. ${mapAuthError(err)}`);
    } finally {
      setQrLoading(false);
    }
  };

  useEffect(() => {
    if (mode === "qr" && !session && !qrApprovedUser) {
      void startNewQrSession();
    }
  }, [mode]);

  useEffect(() => {
    if (!session || !qrCanvasRef.current) return;
    const payload = `imachat-web://link?session=${encodeURIComponent(session.sessionId)}&code=${encodeURIComponent(session.pairingCode)}`;
    QRCode.toCanvas(qrCanvasRef.current, payload, {
      width: 212,
      margin: 2,
      errorCorrectionLevel: "M",
      color: { dark: "#000000", light: "#ffffff" },
    }).catch(() => {});
  }, [session, mode, qrApprovedUser]);

  useEffect(() => {
    if (!session || qrApprovedUser) return;
    const timer = window.setInterval(() => {
      setSecondsLeft((prev) => {
        if (prev <= 1) {
          window.clearInterval(timer);
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
    return () => window.clearInterval(timer);
  }, [session, qrApprovedUser]);

  useEffect(() => {
    if (!session) return;
    const unsub = observeWebLinkSession(
      db,
      session.sessionId,
      async (updated) => {
        if (!updated) return;
        if (updated.status === "APPROVED" && handledApprovalRef.current !== updated.sessionId) {
          handledApprovalRef.current = updated.sessionId;
          const approvedName =
            updated.approvedByDisplayName || updated.approvedByUsername || "Telefonunuz";
          setQrStatusText(`${approvedName} oturumu onayladı, doğrulanıyor...`);
          const exchange = await tryCompleteQrSignIn(
            auth,
            updated.sessionId,
            updated.pairingCode,
            projectId
          );
          if (!exchange.ok) {
            setQrStatusText("");
            setQrApprovedUser({
              displayName: approvedName,
              username: updated.approvedByUsername || "",
            });
            setQrApprovedHint(exchange.message);
            if (updated.approvedByUsername) {
              setIdentifier(updated.approvedByUsername);
            }
          }
        } else if (updated.status === "EXPIRED") {
          setSecondsLeft(0);
          setQrStatusText("QR kodunun süresi doldu. Yeni kod oluşturun.");
        } else if (updated.status === "REVOKED") {
          setQrStatusText("Oturum telefondan iptal edildi.");
          setQrApprovedUser(null);
          setSession(null);
        }
      },
      (err) => {
        setError(`QR oturumu dinlenemedi. ${mapAuthError(err)}`);
      }
    );
    return () => unsub();
  }, [auth, db, projectId, session]);

  const handlePasswordSubmit = async (ev: React.FormEvent) => {
    ev.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await signInWithIdentifier(
        auth,
        db,
        identifier,
        password,
        qrApprovedHint ? "QR" : "PASSWORD",
        qrApprovedHint ? pendingSessionId : undefined
      );
    } catch (err) {
      setError(mapAuthError(err));
    } finally {
      setSubmitting(false);
    }
  };

  const handleGoogleSignIn = async () => {
    setError(null);
    setGoogleSubmitting(true);
    try {
      await signInWithGoogle(
        auth,
        db,
        qrApprovedHint ? "QR" : "PASSWORD",
        qrApprovedHint ? pendingSessionId : undefined
      );
    } catch (err) {
      setError(mapAuthError(err));
    } finally {
      setGoogleSubmitting(false);
    }
  };

  const mins = Math.floor(secondsLeft / 60);
  const secs = String(secondsLeft % 60).padStart(2, "0");

  return (
    <div className="auth-page">
      <div
        style={{
          width: "100%",
          maxWidth: 900,
          display: "flex",
          alignItems: "center",
          justifyContent: "space-between",
          marginBottom: 18,
        }}
      >
        <div className="auth-brand" style={{ marginBottom: 0 }}>
          <div className="brand-mark">
            <img src="./imachat-logo.png" alt="İmaChat" className="brand-logo-img" />
          </div>
          <div>
            <h1>İmaChat Web</h1>
            <p style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
              Telefonunuzla gerçek zamanlı senkronize mesajlaşma
            </p>
          </div>
        </div>
        <button
          className="icon-btn"
          onClick={onToggleTheme}
          title={theme === "dark" ? "Açık tema" : "Koyu tema"}
          aria-label={theme === "dark" ? "Açık tema" : "Koyu tema"}
        >
          {theme === "dark" ? <Sun size={19} /> : <Moon size={19} />}
        </button>
      </div>

      {notice ? (
        <div className="alert alert-info" style={{ width: "100%", maxWidth: 900, marginBottom: 14 }}>
          {notice}
        </div>
      ) : null}

      <div className="auth-card">
        <div className="auth-left">
          <div className="auth-tabs" role="tablist">
            <button
              className={`auth-tab ${mode === "password" ? "active" : ""}`}
              onClick={() => {
                setMode("password");
                setError(null);
              }}
              role="tab"
              aria-selected={mode === "password"}
            >
              <span style={{ display: "inline-flex", alignItems: "center", gap: 6 }}>
                <KeyRound size={15} /> Giriş Yap
              </span>
            </button>
            <button
              className={`auth-tab ${mode === "qr" ? "active" : ""}`}
              onClick={() => {
                setMode("qr");
                setError(null);
              }}
              role="tab"
              aria-selected={mode === "qr"}
            >
              <span style={{ display: "inline-flex", alignItems: "center", gap: 6 }}>
                <QrCode size={15} /> QR ile Bağla
              </span>
            </button>
          </div>

          {mode === "qr" ? (
            <>
              <div>
                <h2 style={{ fontSize: 22, fontWeight: 800, marginBottom: 6 }}>
                  Telefonunuzu İmaChat Web&apos;e bağlayın
                </h2>
                <p style={{ fontSize: 14, color: "var(--text-secondary)", lineHeight: 1.55 }}>
                  Tüm sohbetleriniz, durumlarınız, aramalarınız ve okundu bilgileriniz
                  aynı hesap üzerinden anında eşitlenir.
                </p>
              </div>
              <div className="step-list">
                <div className="step-item">
                  <span className="step-num">1</span>
                  <span>Telefonunuzda <strong>İmaChat</strong> uygulamasını açın.</span>
                </div>
                <div className="step-item">
                  <span className="step-num">2</span>
                  <span><strong>Profil → Bağlı Cihazlar</strong> bölümüne dokunun.</span>
                </div>
                <div className="step-item">
                  <span className="step-num">3</span>
                  <span><strong>QR Kodu Tara</strong> ile sağdaki kodu okutun ya da 8 haneli bağlantı kodunu girin.</span>
                </div>
              </div>
              {qrStatusText ? (
                <div className="alert alert-info" style={{ display: "flex", alignItems: "center", gap: 8 }}>
                  <CheckCircle2 size={17} /> {qrStatusText}
                </div>
              ) : null}
              {error ? <div className="alert alert-error">{error}</div> : null}
              <div style={{ display: "flex", alignItems: "center", gap: 8, fontSize: 12.5, color: "var(--text-muted)", marginTop: "auto" }}>
                <ShieldCheck size={16} color="var(--primary)" />
                <span>Bağlı cihazınızı telefonunuzdan tek dokunuşla çıkarabilirsiniz.</span>
              </div>
            </>
          ) : (
            <form onSubmit={handlePasswordSubmit} style={{ display: "flex", flexDirection: "column", gap: 14 }}>
              <div>
                <h2 style={{ fontSize: 22, fontWeight: 800, marginBottom: 4 }}>
                  Hesabınıza giriş yapın
                </h2>
                <p style={{ fontSize: 13.5, color: "var(--text-secondary)" }}>
                  Google hesabınızla tek tıkla ya da kullanıcı adı/e-posta ve şifrenizle giriş yapın.
                </p>
              </div>

              {qrApprovedHint ? (
                <div className="alert alert-info">{qrApprovedHint}</div>
              ) : null}
              {error ? (
                <div className="alert alert-error" style={{ display: "flex", flexDirection: "column", gap: 8 }}>
                  <span>{error}</span>
                  {/anahtar|kısıtlanmış|invalid-api-key|api-key/i.test(error) ? (
                    showApiKeyOverride ? (
                      <div style={{ display: "flex", flexDirection: "column", gap: 6, marginTop: 4 }}>
                        <input
                          type="text"
                          className="input"
                          placeholder="Web API Anahtarı (AIza...)"
                          value={overrideApiKey}
                          onChange={(e) => setOverrideApiKey(e.target.value)}
                        />
                        <div style={{ display: "flex", gap: 6 }}>
                          <button
                            type="button"
                            className="btn btn-primary"
                            style={{ padding: "6px 12px", fontSize: 12.5 }}
                            onClick={() => {
                              if (!overrideApiKey.trim()) return;
                              saveCustomFirebaseOptions(overrideApiKey, projectId || DEFAULT_PROJECT_ID);
                              window.location.reload();
                            }}
                          >
                            Kaydet ve Yenile
                          </button>
                          <button
                            type="button"
                            className="btn btn-secondary"
                            style={{ padding: "6px 12px", fontSize: 12.5 }}
                            onClick={() => setShowApiKeyOverride(false)}
                          >
                            İptal
                          </button>
                        </div>
                      </div>
                    ) : (
                      <button
                        type="button"
                        className="btn btn-secondary"
                        style={{ alignSelf: "flex-start", padding: "6px 12px", fontSize: 12.5 }}
                        onClick={() => setShowApiKeyOverride(true)}
                      >
                        Web API Anahtarını Güncelle
                      </button>
                    )
                  ) : null}
                  {hasSavedCustomFirebaseOptions() ? (
                    <button
                      type="button"
                      className="btn btn-secondary"
                      style={{ alignSelf: "flex-start", padding: "6px 12px", fontSize: 12.5 }}
                      onClick={() => {
                        resetCustomFirebaseOptions();
                        window.location.reload();
                      }}
                    >
                      Kayıtlı bağlantı ayarını sıfırla
                    </button>
                  ) : null}
                </div>
              ) : null}

              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => void handleGoogleSignIn()}
                disabled={googleSubmitting || submitting}
                style={{
                  width: "100%",
                  display: "inline-flex",
                  alignItems: "center",
                  justifyContent: "center",
                  gap: 10,
                  fontWeight: 700,
                }}
              >
                <svg width="18" height="18" viewBox="0 0 24 24" aria-hidden="true">
                  <path fill="#4285F4" d="M23.52 12.27c0-.85-.08-1.68-.22-2.48H12v4.69h6.46a5.52 5.52 0 0 1-2.4 3.62v3h3.88c2.27-2.09 3.58-5.17 3.58-8.83z" />
                  <path fill="#34A853" d="M12 24c3.24 0 5.95-1.08 7.93-2.91l-3.88-3c-1.08.72-2.45 1.15-4.05 1.15-3.12 0-5.76-2.11-6.7-4.94H1.29v3.1A12 12 0 0 0 12 24z" />
                  <path fill="#FBBC05" d="M5.3 14.3a7.2 7.2 0 0 1 0-4.6V6.6H1.29a12 12 0 0 0 0 10.8l4.01-3.1z" />
                  <path fill="#EA4335" d="M12 4.75c1.76 0 3.34.61 4.58 1.8l3.44-3.44C17.95 1.19 15.24 0 12 0A12 12 0 0 0 1.29 6.6L5.3 9.7c.94-2.83 3.58-4.95 6.7-4.95z" />
                </svg>
                {googleSubmitting ? "Google açılıyor..." : "Google ile Giriş Yap"}
              </button>

              <div
                style={{
                  display: "flex",
                  alignItems: "center",
                  gap: 10,
                  fontSize: 12,
                  color: "var(--text-muted)",
                }}
              >
                <span style={{ flex: 1, height: 1, background: "var(--border)" }} />
                <span>veya</span>
                <span style={{ flex: 1, height: 1, background: "var(--border)" }} />
              </div>

              <div className="field">
                <label htmlFor="auth-identifier">Kullanıcı adı veya e-posta</label>
                <input
                  id="auth-identifier"
                  className="input"
                  type="text"
                  autoComplete="username"
                  placeholder="@kullaniciadi veya ornek@mail.com"
                  value={identifier}
                  onChange={(e) => setIdentifier(e.target.value)}
                  required
                />
              </div>

              <div className="field">
                <label htmlFor="auth-password">Şifre</label>
                <input
                  ref={passwordInputRef}
                  id="auth-password"
                  className="input"
                  type="password"
                  autoComplete="current-password"
                  placeholder="Şifreniz"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                />
              </div>

              <button
                type="submit"
                className="btn btn-primary"
                disabled={submitting || googleSubmitting}
                style={{ width: "100%", marginTop: 4 }}
              >
                {submitting ? "Giriş yapılıyor..." : "Giriş Yap"}
              </button>
            </form>
          )}
        </div>

        <div className="auth-right">
          {mode === "qr" ? (
            qrApprovedUser ? (
              <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 14, maxWidth: 280 }}>
                <div
                  style={{
                    width: 68,
                    height: 68,
                    borderRadius: 20,
                    background: "rgba(16, 185, 129, 0.14)",
                    color: "#059669",
                    display: "grid",
                    placeItems: "center",
                  }}
                >
                  <CheckCircle2 size={34} />
                </div>
                <h3 style={{ fontSize: 17, fontWeight: 800 }}>Telefon Onayladı!</h3>
                <p style={{ fontSize: 13.5, color: "var(--text-secondary)", lineHeight: 1.5 }}>
                  <strong>{qrApprovedUser.displayName}</strong>
                  {qrApprovedUser.username ? ` (@${qrApprovedUser.username})` : ""} hesabı için bağlantı onaylandı.
                  {qrApprovedHint ? ` ${qrApprovedHint}` : ""}
                </p>
                <button
                  type="button"
                  className="btn btn-primary"
                  style={{ width: "100%" }}
                  disabled={googleSubmitting}
                  onClick={() => void handleGoogleSignIn()}
                >
                  {googleSubmitting ? "Google açılıyor..." : "Google ile Tamamla"}
                </button>
                <button
                  type="button"
                  className="btn btn-secondary"
                  style={{ width: "100%" }}
                  onClick={() => {
                    setMode("password");
                    window.setTimeout(() => passwordInputRef.current?.focus(), 60);
                  }}
                >
                  <KeyRound size={15} /> Şifre ile Tamamla
                </button>
              </div>
            ) : (
              <>
                <div className="qr-frame">
                  {qrLoading ? (
                    <span style={{ fontSize: 13, color: "#475569" }}>QR hazırlanıyor...</span>
                  ) : (
                    <>
                      <canvas
                        ref={qrCanvasRef}
                        style={{ opacity: secondsLeft === 0 ? 0.2 : 1 }}
                      />
                      {secondsLeft === 0 && session ? (
                        <div
                          style={{
                            position: "absolute",
                            inset: 0,
                            display: "flex",
                            flexDirection: "column",
                            alignItems: "center",
                            justifyContent: "center",
                            gap: 10,
                            background: "rgba(255,255,255,0.82)",
                            borderRadius: 20,
                            padding: 16,
                          }}
                        >
                          <span style={{ fontSize: 13, fontWeight: 700, color: "#0f172a" }}>
                            Süresi doldu
                          </span>
                          <button
                            className="btn btn-primary"
                            onClick={startNewQrSession}
                            disabled={qrLoading}
                          >
                            <RefreshCw size={14} /> Yenile
                          </button>
                        </div>
                      ) : null}
                    </>
                  )}
                </div>
                {session ? (
                  <>
                    <div>
                      <div style={{ fontSize: 11.5, color: "var(--text-muted)", marginBottom: 6 }}>
                        Tek kullanımlık bağlantı kodu
                      </div>
                      <div className="pairing-code-pill">{session.pairingCode}</div>
                    </div>
                    <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                      {secondsLeft > 0
                        ? `Geçerlilik süresi: ${mins}:${secs}`
                        : "QR kodunun süresi doldu"}
                    </div>
                  </>
                ) : null}
                <button
                  className="btn btn-secondary"
                  onClick={startNewQrSession}
                  disabled={qrLoading}
                >
                  <RefreshCw size={15} /> Kodu Yenile
                </button>
              </>
            )
          ) : (
            <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 14, maxWidth: 260 }}>
              <div
                style={{
                  width: 72,
                  height: 72,
                  borderRadius: 22,
                  background: "var(--bg-active)",
                  color: "var(--primary)",
                  display: "grid",
                  placeItems: "center",
                }}
              >
                <ShieldCheck size={34} />
              </div>
              <h3 style={{ fontSize: 17, fontWeight: 750 }}>Aynı Hesap, Anlık Senkronizasyon</h3>
              <p style={{ fontSize: 13.5, color: "var(--text-secondary)", lineHeight: 1.55 }}>
                Şifrenizle giriş yaptığınızda bu tarayıcı telefonunuzdaki
                <strong> Bağlı Cihazlar</strong> listesine anında eklenir.
              </p>
              <button className="btn btn-secondary" onClick={() => setMode("qr")}>
                <QrCode size={15} /> QR Kodu Göster
              </button>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
