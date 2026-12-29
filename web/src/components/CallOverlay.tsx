import { useEffect, useRef, useState } from "react";
import type { Firestore } from "firebase/firestore";
import {
  Mic,
  MicOff,
  MonitorUp,
  Phone,
  PhoneOff,
  Video,
  VideoOff,
} from "lucide-react";
import { updateCallStatus, WebRtcCallController } from "../services/callService";
import type { VoiceCall } from "../types";
import { formatCallDuration } from "../utils/media";
import { Avatar } from "./Avatar";

interface CallOverlayProps {
  db: Firestore;
  myUid: string;
  call: VoiceCall;
  direction: "incoming" | "outgoing";
  onClose: () => void;
}

export function CallOverlay({
  db,
  myUid,
  call,
  direction,
  onClose,
}: CallOverlayProps) {
  const isVideo = (call.mediaType || "AUDIO") === "VIDEO";
  const otherName =
    call.callerUid === myUid
      ? call.calleeDisplayName || call.calleeUsername || "Kullanıcı"
      : call.callerDisplayName || call.callerUsername || "Kullanıcı";
  const otherPhoto =
    call.callerUid === myUid ? call.calleePhotoUrl : call.callerPhotoUrl;

  const [accepted, setAccepted] = useState(direction === "outgoing");
  const [connState, setConnState] = useState<string>(
    direction === "incoming" ? "Gelen arama..." : "Aranıyor..."
  );
  const [muted, setMuted] = useState(false);
  const [camOff, setCamOff] = useState(false);
  const [sharingScreen, setSharingScreen] = useState(false);
  const [elapsedSec, setElapsedSec] = useState(0);
  const [callError, setCallError] = useState<string | null>(null);

  const localVideoRef = useRef<HTMLVideoElement | null>(null);
  const remoteVideoRef = useRef<HTMLVideoElement | null>(null);
  const remoteAudioRef = useRef<HTMLAudioElement | null>(null);
  const controllerRef = useRef<WebRtcCallController | null>(null);
  const connectedAtRef = useRef<number | null>(null);

  useEffect(() => {
    if (!accepted) return;
    const ctrl = new WebRtcCallController(db, call.id, myUid, {
      onLocalStream: (stream) => {
        if (localVideoRef.current) localVideoRef.current.srcObject = stream;
      },
      onRemoteStream: (stream) => {
        if (remoteVideoRef.current) remoteVideoRef.current.srcObject = stream;
        if (remoteAudioRef.current) {
          remoteAudioRef.current.srcObject = stream;
          remoteAudioRef.current.play().catch(() => {});
        }
      },
      onCallDoc: (updated) => {
        if (!updated) {
          onClose();
          return;
        }
        if (
          updated.status === "ENDED" ||
          updated.status === "REJECTED" ||
          updated.status === "CANCELLED" ||
          updated.status === "MISSED" ||
          updated.status === "BUSY"
        ) {
          onClose();
        } else if (updated.status === "ACCEPTED" && !connectedAtRef.current) {
          connectedAtRef.current = Date.now();
          setConnState("Bağlandı");
        }
      },
      onConnectionState: (state) => {
        if (state === "connected") {
          if (!connectedAtRef.current) connectedAtRef.current = Date.now();
          setConnState("Bağlandı");
        } else if (state === "connecting") {
          setConnState("Bağlanıyor...");
        } else if (state === "failed" || state === "disconnected") {
          setConnState("Bağlantı kesildi");
        }
      },
      onScreenShareEnded: () => setSharingScreen(false),
    });

    controllerRef.current = ctrl;
    const start =
      direction === "outgoing"
        ? ctrl.startAsCaller(call.mediaType || "AUDIO")
        : ctrl.answerAsCallee(call.mediaType || "AUDIO");

    start.catch(() => {
      setCallError("Mikrofon/kamera erişimi sağlanamadı. Tarayıcı izinlerini kontrol edin.");
    });

    return () => {
      ctrl.dispose();
      controllerRef.current = null;
    };
  }, [accepted, call.id, call.mediaType, db, direction, myUid]);

  useEffect(() => {
    if (connState !== "Bağlandı") return;
    const id = window.setInterval(() => {
      setElapsedSec((prev) => prev + 1);
    }, 1000);
    return () => window.clearInterval(id);
  }, [connState]);

  const handleHangup = async () => {
    const finalStatus =
      direction === "outgoing" && connState !== "Bağlandı"
        ? "CANCELLED"
        : "ENDED";
    await updateCallStatus(db, call.id, myUid, finalStatus, elapsedSec);
    controllerRef.current?.dispose();
    onClose();
  };

  const handleReject = async () => {
    await updateCallStatus(db, call.id, myUid, "REJECTED", 0);
    onClose();
  };

  const handleToggleMute = () => {
    const next = !muted;
    setMuted(next);
    controllerRef.current?.setMuted(next);
  };

  const handleToggleCam = () => {
    const next = !camOff;
    setCamOff(next);
    controllerRef.current?.setVideoEnabled(!next);
  };

  const handleToggleScreenShare = async () => {
    try {
      const next = !sharingScreen;
      const active = await controllerRef.current?.toggleScreenShare(next);
      setSharingScreen(Boolean(active));
    } catch {
      setSharingScreen(false);
    }
  };

  return (
    <div className="call-overlay" role="dialog" aria-modal="true" aria-label="Görüşme">
      <audio ref={remoteAudioRef} autoPlay playsInline />
      <div className="call-stage">
        {isVideo && accepted ? (
          <video
            ref={remoteVideoRef}
            autoPlay
            playsInline
            className="call-remote-video"
          />
        ) : (
          <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 16, padding: 24, textAlign: "center" }}>
            <Avatar name={otherName} photoUrl={otherPhoto} size="lg" />
            <div>
              <h2 style={{ fontSize: 24, fontWeight: 800 }}>{otherName}</h2>
              <p style={{ fontSize: 14, color: "#94a3b8", marginTop: 4 }}>
                {isVideo ? "Görüntülü arama" : "Sesli arama"} •{" "}
                {connState === "Bağlandı" ? formatCallDuration(elapsedSec) : connState}
              </p>
            </div>
            {callError ? (
              <div className="alert alert-error" style={{ maxWidth: 360 }}>
                {callError}
              </div>
            ) : null}
          </div>
        )}

        {isVideo && accepted ? (
          <>
            <div
              style={{
                position: "absolute",
                top: 16,
                left: 16,
                background: "rgba(15, 23, 42, 0.65)",
                padding: "6px 12px",
                borderRadius: 999,
                fontSize: 13,
                fontWeight: 600,
              }}
            >
              {otherName} • {connState === "Bağlandı" ? formatCallDuration(elapsedSec) : connState}
            </div>
            <video
              ref={localVideoRef}
              autoPlay
              playsInline
              muted
              className="call-local-video"
            />
          </>
        ) : null}
      </div>

      <div className="call-controls">
        {direction === "incoming" && !accepted ? (
          <>
            <button
              className="call-btn danger"
              onClick={handleReject}
              title="Reddet"
              aria-label="Reddet"
            >
              <PhoneOff size={24} />
            </button>
            <button
              className="call-btn active"
              onClick={() => setAccepted(true)}
              title="Yanıtla"
              aria-label="Yanıtla"
            >
              <Phone size={24} />
            </button>
          </>
        ) : (
          <>
            <button
              className={`call-btn ${muted ? "active" : ""}`}
              onClick={handleToggleMute}
              title={muted ? "Mikrofonu aç" : "Sessize al"}
              aria-label={muted ? "Mikrofonu aç" : "Sessize al"}
            >
              {muted ? <MicOff size={22} /> : <Mic size={22} />}
            </button>
            {isVideo ? (
              <>
                <button
                  className={`call-btn ${camOff ? "active" : ""}`}
                  onClick={handleToggleCam}
                  title={camOff ? "Kamerayı aç" : "Kamerayı kapat"}
                  aria-label={camOff ? "Kamerayı aç" : "Kamerayı kapat"}
                >
                  {camOff ? <VideoOff size={22} /> : <Video size={22} />}
                </button>
                <button
                  className={`call-btn ${sharingScreen ? "active" : ""}`}
                  onClick={handleToggleScreenShare}
                  title="Ekran paylaş"
                  aria-label="Ekran paylaş"
                >
                  <MonitorUp size={22} />
                </button>
              </>
            ) : null}
            <button
              className="call-btn danger"
              onClick={handleHangup}
              title="Aramayı sonlandır"
              aria-label="Aramayı sonlandır"
            >
              <PhoneOff size={24} />
            </button>
          </>
        )}
      </div>
    </div>
  );
}
