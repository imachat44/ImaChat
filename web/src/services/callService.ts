import {
  addDoc,
  arrayUnion,
  collection,
  doc,
  getDoc,
  onSnapshot,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  writeBatch,
  type Firestore,
  type Unsubscribe,
} from "firebase/firestore";
import { ICE_SERVERS } from "../firebase";
import type { CallMediaType, CallStatus, PublicProfile, VoiceCall } from "../types";
import { timestampToMs } from "../utils/media";

export function observeCallHistory(
  db: Firestore,
  uid: string,
  onChange: (calls: VoiceCall[]) => void
): Unsubscribe {
  const q = query(
    collection(db, "calls"),
    where("participantUids", "array-contains", uid)
  );
  return onSnapshot(
    q,
    (snap) => {
      const list = snap.docs
        .map((d) => ({ id: d.id, ...(d.data() as Omit<VoiceCall, "id">) }))
        .filter((c) => !(c.hiddenForUids || []).includes(uid))
        .sort((a, b) => timestampToMs(b.createdAt) - timestampToMs(a.createdAt));
      onChange(list);
    },
    () => {}
  );
}

export async function hideCallsFromHistory(
  db: Firestore,
  uid: string,
  callIds: string[]
): Promise<void> {
  if (callIds.length === 0) return;
  const batch = writeBatch(db);
  for (const id of callIds) {
    batch.update(doc(db, "calls", id), {
      hiddenForUids: arrayUnion(uid),
      updatedAt: serverTimestamp(),
    });
  }
  await batch.commit();
}

export async function createCallDocument(
  db: Firestore,
  caller: PublicProfile,
  callee: PublicProfile,
  mediaType: CallMediaType
): Promise<string> {
  const ref = doc(collection(db, "calls"));
  await setDoc(ref, {
    callerUid: caller.uid,
    calleeUid: callee.uid,
    participantUids: [caller.uid, callee.uid],
    callerUsername: (caller.username || "kullanici").slice(0, 30),
    callerDisplayName: (caller.displayName || caller.username).slice(0, 60),
    callerPhotoUrl: (caller.photoUrl || "").slice(0, 350000),
    calleeUsername: (callee.username || "kullanici").slice(0, 30),
    calleeDisplayName: (callee.displayName || callee.username).slice(0, 60),
    calleePhotoUrl: (callee.photoUrl || "").slice(0, 350000),
    mediaType,
    status: "RINGING",
    offerSdp: "",
    answerSdp: "",
    durationSec: 0,
    endedByUid: "",
    hiddenForUids: [],
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  return ref.id;
}

export async function updateCallStatus(
  db: Firestore,
  callId: string,
  uid: string,
  status: CallStatus,
  durationSec = 0
): Promise<void> {
  const patch: Record<string, unknown> = {
    status,
    endedByUid: uid,
    updatedAt: serverTimestamp(),
  };
  if (status !== "RINGING" && status !== "ACCEPTED") {
    patch.endedAt = serverTimestamp();
    patch.durationSec = Math.max(0, Math.min(86400, Math.round(durationSec)));
  }
  await updateDoc(doc(db, "calls", callId), patch).catch(() => {});
}

export class WebRtcCallController {
  private pc: RTCPeerConnection | null = null;
  private localStream: MediaStream | null = null;
  private screenStream: MediaStream | null = null;
  private remoteStream: MediaStream = new MediaStream();
  private unsubCall: Unsubscribe | null = null;
  private unsubCandidates: Unsubscribe | null = null;
  private seenCandidates = new Set<string>();
  private hasRemoteDescription = false;
  private pendingCandidates: RTCIceCandidateInit[] = [];
  private disposed = false;

  constructor(
    private db: Firestore,
    private callId: string,
    private myUid: string,
    private callbacks: {
      onLocalStream: (stream: MediaStream) => void;
      onRemoteStream: (stream: MediaStream) => void;
      onCallDoc: (call: VoiceCall | null) => void;
      onConnectionState: (state: RTCPeerConnectionState) => void;
      onScreenShareEnded: () => void;
    }
  ) {}

  private async ensureMedia(mediaType: CallMediaType): Promise<MediaStream> {
    const stream = await navigator.mediaDevices.getUserMedia({
      audio: {
        echoCancellation: true,
        noiseSuppression: true,
        autoGainControl: true,
      },
      video: mediaType === "VIDEO" ? { facingMode: "user", width: { ideal: 1280 }, height: { ideal: 720 } } : false,
    });
    this.localStream = stream;
    this.callbacks.onLocalStream(stream);
    return stream;
  }

  private createPeerConnection(): RTCPeerConnection {
    const pc = new RTCPeerConnection({ iceServers: ICE_SERVERS });

    pc.onicecandidate = (ev) => {
      if (!ev.candidate || this.disposed) return;
      addDoc(collection(this.db, "calls", this.callId, "candidates"), {
        senderUid: this.myUid,
        sdpMid: (ev.candidate.sdpMid || "").slice(0, 128),
        sdpMLineIndex: Math.max(0, Math.min(16, ev.candidate.sdpMLineIndex ?? 0)),
        candidate: ev.candidate.candidate.slice(0, 4096),
        createdAt: serverTimestamp(),
      }).catch(() => {});
    };

    pc.ontrack = (ev) => {
      ev.streams[0]?.getTracks().forEach((track) => {
        if (!this.remoteStream.getTracks().some((t) => t.id === track.id)) {
          this.remoteStream.addTrack(track);
        }
      });
      if (!ev.streams.length) {
        this.remoteStream.addTrack(ev.track);
      }
      this.callbacks.onRemoteStream(new MediaStream(this.remoteStream.getTracks()));
    };

    pc.onconnectionstatechange = () => {
      this.callbacks.onConnectionState(pc.connectionState);
    };

    this.pc = pc;
    return pc;
  }

  private async flushPendingCandidates() {
    if (!this.pc || !this.hasRemoteDescription) return;
    while (this.pendingCandidates.length > 0) {
      const c = this.pendingCandidates.shift();
      if (c) await this.pc.addIceCandidate(new RTCIceCandidate(c)).catch(() => {});
    }
  }

  private listenCandidates() {
    this.unsubCandidates = onSnapshot(
      collection(this.db, "calls", this.callId, "candidates"),
      (snap) => {
        for (const change of snap.docChanges()) {
          if (change.type !== "added") continue;
          if (this.seenCandidates.has(change.doc.id)) continue;
          this.seenCandidates.add(change.doc.id);
          const data = change.doc.data();
          if (data.senderUid === this.myUid) continue;
          const init: RTCIceCandidateInit = {
            candidate: data.candidate,
            sdpMid: data.sdpMid || null,
            sdpMLineIndex: typeof data.sdpMLineIndex === "number" ? data.sdpMLineIndex : 0,
          };
          if (this.hasRemoteDescription && this.pc) {
            this.pc.addIceCandidate(new RTCIceCandidate(init)).catch(() => {});
          } else {
            this.pendingCandidates.push(init);
          }
        }
      },
      () => {}
    );
  }

  async startAsCaller(mediaType: CallMediaType): Promise<void> {
    const stream = await this.ensureMedia(mediaType);
    const pc = this.createPeerConnection();
    for (const track of stream.getTracks()) {
      pc.addTrack(track, stream);
    }

    const offer = await pc.createOffer({
      offerToReceiveAudio: true,
      offerToReceiveVideo: mediaType === "VIDEO",
    });
    await pc.setLocalDescription(offer);
    await updateDoc(doc(this.db, "calls", this.callId), {
      offerSdp: (offer.sdp || "").slice(0, 59000),
      updatedAt: serverTimestamp(),
    });

    this.listenCandidates();
    this.unsubCall = onSnapshot(doc(this.db, "calls", this.callId), async (snap) => {
      if (!snap.exists()) {
        this.callbacks.onCallDoc(null);
        return;
      }
      const data = { id: snap.id, ...(snap.data() as Omit<VoiceCall, "id">) };
      this.callbacks.onCallDoc(data);

      if (data.answerSdp && !this.hasRemoteDescription && this.pc) {
        await this.pc.setRemoteDescription({ type: "answer", sdp: data.answerSdp });
        this.hasRemoteDescription = true;
        await this.flushPendingCandidates();
      }
    });
  }

  async answerAsCallee(mediaType: CallMediaType): Promise<void> {
    const stream = await this.ensureMedia(mediaType);
    const pc = this.createPeerConnection();
    for (const track of stream.getTracks()) {
      pc.addTrack(track, stream);
    }

    const callSnap = await getDoc(doc(this.db, "calls", this.callId));
    const callData = callSnap.data() as VoiceCall | undefined;
    if (callData?.offerSdp) {
      await pc.setRemoteDescription({ type: "offer", sdp: callData.offerSdp });
      this.hasRemoteDescription = true;
      const answer = await pc.createAnswer();
      await pc.setLocalDescription(answer);
      await updateDoc(doc(this.db, "calls", this.callId), {
        status: "ACCEPTED",
        answerSdp: (answer.sdp || "").slice(0, 59000),
        answeredAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
      await this.flushPendingCandidates();
    } else {
      await updateDoc(doc(this.db, "calls", this.callId), {
        status: "ACCEPTED",
        answeredAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    }

    this.listenCandidates();
    this.unsubCall = onSnapshot(doc(this.db, "calls", this.callId), async (snap) => {
      if (!snap.exists()) {
        this.callbacks.onCallDoc(null);
        return;
      }
      const data = { id: snap.id, ...(snap.data() as Omit<VoiceCall, "id">) };
      this.callbacks.onCallDoc(data);

      if (data.offerSdp && !this.hasRemoteDescription && this.pc) {
        await this.pc.setRemoteDescription({ type: "offer", sdp: data.offerSdp });
        this.hasRemoteDescription = true;
        const answer = await this.pc.createAnswer();
        await this.pc.setLocalDescription(answer);
        await updateDoc(doc(this.db, "calls", this.callId), {
          answerSdp: (answer.sdp || "").slice(0, 59000),
          updatedAt: serverTimestamp(),
        });
        await this.flushPendingCandidates();
      }
    });
  }

  setMuted(muted: boolean) {
    this.localStream?.getAudioTracks().forEach((t) => {
      t.enabled = !muted;
    });
  }

  setVideoEnabled(enabled: boolean) {
    this.localStream?.getVideoTracks().forEach((t) => {
      t.enabled = enabled;
    });
  }

  async toggleScreenShare(enable: boolean): Promise<boolean> {
    if (!this.pc) return false;
    const videoSender = this.pc.getSenders().find((s) => s.track?.kind === "video");

    if (enable) {
      const displayStream = await navigator.mediaDevices.getDisplayMedia({
        video: true,
        audio: false,
      });
      const screenTrack = displayStream.getVideoTracks()[0];
      if (!screenTrack) return false;
      this.screenStream = displayStream;

      screenTrack.onended = () => {
        this.toggleScreenShare(false).catch(() => {});
        this.callbacks.onScreenShareEnded();
      };

      if (videoSender) {
        await videoSender.replaceTrack(screenTrack);
      } else {
        this.pc.addTrack(screenTrack, displayStream);
      }
      this.callbacks.onLocalStream(displayStream);
      return true;
    } else {
      this.screenStream?.getTracks().forEach((t) => t.stop());
      this.screenStream = null;
      const camTrack = this.localStream?.getVideoTracks()[0] || null;
      if (videoSender) {
        await videoSender.replaceTrack(camTrack);
      }
      if (this.localStream) this.callbacks.onLocalStream(this.localStream);
      return false;
    }
  }

  dispose() {
    this.disposed = true;
    this.unsubCall?.();
    this.unsubCandidates?.();
    this.unsubCall = null;
    this.unsubCandidates = null;
    this.screenStream?.getTracks().forEach((t) => t.stop());
    this.localStream?.getTracks().forEach((t) => t.stop());
    this.screenStream = null;
    this.localStream = null;
    this.pc?.close();
    this.pc = null;
  }
}
