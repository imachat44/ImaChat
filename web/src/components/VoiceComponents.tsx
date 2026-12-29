import { useEffect, useMemo, useRef, useState } from "react";
import { Pause, Play, RotateCcw, Scissors, Send, Trash2 } from "lucide-react";

const SPEEDS = [1, 1.25, 1.5, 2];

function formatSpeed(s: number): string {
  return `${s}x`;
}

function formatClock(sec: number): string {
  const safe = Math.max(0, Math.floor(sec));
  const m = Math.floor(safe / 60);
  const s = safe % 60;
  return `${m}:${s.toString().padStart(2, "0")}`;
}

function formatPrecise(sec: number): string {
  const safe = Math.max(0, sec);
  const m = Math.floor(safe / 60);
  const s = Math.floor(safe % 60);
  const tenths = Math.floor((safe % 1) * 10);
  return `${m}:${s.toString().padStart(2, "0")}.${tenths}`;
}

function buildDeterministicBars(seed: string, count = 30): number[] {
  let hash = 2166136261;
  for (let i = 0; i < seed.length; i++) {
    hash ^= seed.charCodeAt(i);
    hash = Math.imul(hash, 16777619);
  }
  const bars: number[] = [];
  for (let i = 0; i < count; i++) {
    hash ^= hash << 13;
    hash ^= hash >>> 17;
    hash ^= hash << 5;
    const r = ((hash >>> 0) % 1000) / 1000;
    const env = Math.sin((i / Math.max(1, count - 1)) * Math.PI);
    bars.push(Math.max(0.18, Math.min(0.98, 0.24 + env * 0.36 + r * 0.38)));
  }
  return bars;
}

function encodeWavFromAudioBuffer(
  buffer: AudioBuffer,
  startSec: number,
  endSec: number,
  targetSampleRate: number
): Blob {
  const numChannels = buffer.numberOfChannels;
  const srcRate = buffer.sampleRate;
  const startSample = Math.max(0, Math.floor(startSec * srcRate));
  const endSample = Math.min(buffer.length, Math.floor(endSec * srcRate));
  const srcLen = Math.max(1, endSample - startSample);
  const ratio = srcRate / targetSampleRate;
  const outLen = Math.max(1, Math.floor(srcLen / ratio));

  const pcm = new Int16Array(outLen);
  for (let i = 0; i < outLen; i++) {
    const srcIdx = Math.min(endSample - 1, startSample + Math.floor(i * ratio));
    let sum = 0;
    for (let ch = 0; ch < numChannels; ch++) {
      sum += buffer.getChannelData(ch)[srcIdx] || 0;
    }
    const sample = Math.max(-1, Math.min(1, sum / numChannels));
    pcm[i] = sample < 0 ? sample * 0x8000 : sample * 0x7fff;
  }

  const dataByteLen = pcm.length * 2;
  const arrayBuf = new ArrayBuffer(44 + dataByteLen);
  const view = new DataView(arrayBuf);
  const writeStr = (offset: number, s: string) => {
    for (let i = 0; i < s.length; i++) view.setUint8(offset + i, s.charCodeAt(i));
  };

  writeStr(0, "RIFF");
  view.setUint32(4, 36 + dataByteLen, true);
  writeStr(8, "WAVE");
  writeStr(12, "fmt ");
  view.setUint32(16, 16, true);
  view.setUint16(20, 1, true); // PCM
  view.setUint16(22, 1, true); // mono
  view.setUint32(24, targetSampleRate, true);
  view.setUint32(28, targetSampleRate * 2, true);
  view.setUint16(32, 2, true);
  view.setUint16(34, 16, true);
  writeStr(36, "data");
  view.setUint32(40, dataByteLen, true);

  let offset = 44;
  for (let i = 0; i < pcm.length; i++, offset += 2) {
    view.setInt16(offset, pcm[i], true);
  }
  return new Blob([arrayBuf], { type: "audio/wav" });
}

export async function trimAudioBlob(
  blob: Blob,
  startSec: number,
  endSec: number,
  totalSec: number,
  maxBytes = 650_000
): Promise<{ blob: Blob; durationSec: number; ext: string }> {
  const isTrimmed = startSec > 0.08 || endSec < totalSec - 0.08;
  const safeDur = Math.max(1, Math.round(endSec - startSec));
  if (!isTrimmed) {
    const ext = blob.type.includes("ogg") ? "ogg" : blob.type.includes("mp4") ? "m4a" : "webm";
    return { blob, durationSec: safeDur, ext };
  }

  const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
  const ctx = new AudioCtx();
  try {
    const arr = await blob.arrayBuffer();
    const decoded = await ctx.decodeAudioData(arr.slice(0));
    let wav = encodeWavFromAudioBuffer(decoded, startSec, endSec, 16000);
    if (wav.size > maxBytes) {
      wav = encodeWavFromAudioBuffer(decoded, startSec, endSec, 11025);
    }
    if (wav.size > maxBytes) {
      wav = encodeWavFromAudioBuffer(decoded, startSec, endSec, 8000);
    }
    return { blob: wav, durationSec: safeDur, ext: "wav" };
  } finally {
    void ctx.close();
  }
}

interface VoicePreviewTrimProps {
  blob: Blob;
  initialDurationSec: number;
  sending: boolean;
  onDiscard: () => void;
  onSend: (startSec: number, endSec: number, totalSec: number) => void;
}

export function VoicePreviewTrim({
  blob,
  initialDurationSec,
  sending,
  onDiscard,
  onSend,
}: VoicePreviewTrimProps) {
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const [audioUrl, setAudioUrl] = useState("");
  const [duration, setDuration] = useState(Math.max(1, initialDurationSec));
  const [startSec, setStartSec] = useState(0);
  const [endSec, setEndSec] = useState(Math.max(1, initialDurationSec));
  const [currentTime, setCurrentTime] = useState(0);
  const [playing, setPlaying] = useState(false);
  const [speedIdx, setSpeedIdx] = useState(0);
  const [bars, setBars] = useState<number[]>(() => buildDeterministicBars("preview", 36));

  useEffect(() => {
    const url = URL.createObjectURL(blob);
    setAudioUrl(url);
    return () => URL.revokeObjectURL(url);
  }, [blob]);

  useEffect(() => {
    let cancelled = false;
    const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
    if (!AudioCtx) return;
    const ctx = new AudioCtx();
    blob
      .arrayBuffer()
      .then((buf) => ctx.decodeAudioData(buf.slice(0)))
      .then((decoded) => {
        if (cancelled) return;
        const realDur = Math.max(0.5, decoded.duration);
        setDuration(realDur);
        setStartSec(0);
        setEndSec(realDur);
        const raw = decoded.getChannelData(0);
        const count = 36;
        const step = Math.max(1, Math.floor(raw.length / count));
        const nextBars: number[] = [];
        for (let i = 0; i < count; i++) {
          let peak = 0;
          const off = i * step;
          for (let j = 0; j < step && off + j < raw.length; j++) {
            const v = Math.abs(raw[off + j]);
            if (v > peak) peak = v;
          }
          nextBars.push(Math.max(0.14, Math.min(1, Math.sqrt(peak * 1.4))));
        }
        setBars(nextBars);
      })
      .catch(() => {})
      .finally(() => {
        void ctx.close();
      });
    return () => {
      cancelled = true;
    };
  }, [blob]);

  const speed = SPEEDS[speedIdx];
  const isTrimmed = startSec > 0.08 || endSec < duration - 0.08;
  const selectedDur = Math.max(0.5, endSec - startSec);

  const togglePlay = () => {
    const a = audioRef.current;
    if (!a) return;
    if (playing) {
      a.pause();
      setPlaying(false);
    } else {
      a.playbackRate = speed;
      if (a.currentTime < startSec || a.currentTime >= endSec - 0.05) {
        a.currentTime = startSec;
      }
      void a.play().then(() => setPlaying(true)).catch(() => {});
    }
  };

  const cycleSpeed = () => {
    const nextIdx = (speedIdx + 1) % SPEEDS.length;
    setSpeedIdx(nextIdx);
    if (audioRef.current) {
      audioRef.current.playbackRate = SPEEDS[nextIdx];
    }
  };

  return (
    <div className="voice-trim-card" role="region" aria-label="Ses kaydı önizleme ve kırpma">
      <audio
        ref={audioRef}
        src={audioUrl}
        onTimeUpdate={() => {
          const a = audioRef.current;
          if (!a) return;
          if (a.currentTime >= endSec) {
            a.pause();
            a.currentTime = startSec;
            setCurrentTime(startSec);
            setPlaying(false);
          } else {
            setCurrentTime(a.currentTime);
          }
        }}
        onEnded={() => {
          setPlaying(false);
          setCurrentTime(startSec);
        }}
      />

      <div className="voice-trim-header">
        <span className="voice-trim-title">
          <Scissors size={14} /> Önizle ve Kırp
        </span>
        <div className="voice-trim-header-right">
          {isTrimmed ? (
            <button
              type="button"
              className="voice-mini-chip"
              onClick={() => {
                setStartSec(0);
                setEndSec(duration);
                if (audioRef.current) audioRef.current.currentTime = 0;
                setCurrentTime(0);
              }}
            >
              <RotateCcw size={12} /> Sıfırla
            </button>
          ) : null}
          <button
            type="button"
            className="voice-speed-chip"
            onClick={cycleSpeed}
            title="Oynatma hızını değiştir"
          >
            {formatSpeed(speed)}
          </button>
        </div>
      </div>

      <div className="voice-trim-body">
        <button
          type="button"
          className="voice-play-btn"
          onClick={togglePlay}
          aria-label={playing ? "Duraklat" : "Önizlemeyi dinle"}
        >
          {playing ? <Pause size={18} /> : <Play size={18} />}
        </button>

        <div className="voice-trim-wave-wrap">
          <div className="voice-wave-bars">
            {bars.map((amp, i) => {
              const frac = bars.length > 1 ? i / (bars.length - 1) : 0;
              const startF = startSec / Math.max(0.5, duration);
              const endF = endSec / Math.max(0.5, duration);
              const playF = currentTime / Math.max(0.5, duration);
              const inside = frac >= startF && frac <= endF;
              const played = inside && frac <= playF;
              return (
                <span
                  key={i}
                  className={`voice-wave-bar ${played ? "played" : inside ? "inside" : "dim"}`}
                  style={{ height: `${Math.round(amp * 100)}%` }}
                />
              );
            })}
          </div>
          <div className="voice-trim-ranges">
            <label className="voice-range-label">
              <span>Başlangıç {formatPrecise(startSec)}</span>
              <input
                type="range"
                min={0}
                max={Math.max(0, duration - 0.5)}
                step={0.1}
                value={startSec}
                onChange={(e) => {
                  const v = Math.min(Number(e.target.value), endSec - 0.5);
                  const next = Math.max(0, v);
                  setStartSec(next);
                  if (audioRef.current && audioRef.current.currentTime < next) {
                    audioRef.current.currentTime = next;
                    setCurrentTime(next);
                  }
                }}
              />
            </label>
            <label className="voice-range-label">
              <span>Bitiş {formatPrecise(endSec)}</span>
              <input
                type="range"
                min={Math.min(duration, startSec + 0.5)}
                max={duration}
                step={0.1}
                value={endSec}
                onChange={(e) => {
                  const v = Math.max(Number(e.target.value), startSec + 0.5);
                  const next = Math.min(duration, v);
                  setEndSec(next);
                  if (audioRef.current && audioRef.current.currentTime > next) {
                    audioRef.current.currentTime = startSec;
                    setCurrentTime(startSec);
                  }
                }}
              />
            </label>
          </div>
        </div>
      </div>

      <div className="voice-trim-footer">
        <button
          type="button"
          className="icon-btn"
          style={{ color: "var(--danger)" }}
          onClick={onDiscard}
          disabled={sending}
          aria-label="Kaydı sil"
          title="Kaydı sil"
        >
          <Trash2 size={18} />
        </button>
        <span className="voice-trim-summary">Seçili süre: {formatPrecise(selectedDur)}</span>
        <button
          type="button"
          className="btn btn-primary"
          style={{ borderRadius: 999, padding: "8px 16px", display: "inline-flex", alignItems: "center", gap: 6 }}
          disabled={sending}
          onClick={() => onSend(startSec, endSec, duration)}
        >
          <span>{sending ? "Hazırlanıyor..." : isTrimmed ? "Kırp ve Gönder" : "Gönder"}</span>
          <Send size={15} />
        </button>
      </div>
    </div>
  );
}

interface VoiceMessagePlayerProps {
  id: string;
  src: string;
  durationSec?: number;
  isOut: boolean;
}

export function VoiceMessagePlayer({
  id,
  src,
  durationSec = 0,
  isOut,
}: VoiceMessagePlayerProps) {
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const [playing, setPlaying] = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(Math.max(0, durationSec));
  const [speedIdx, setSpeedIdx] = useState(0);
  const bars = useMemo(() => buildDeterministicBars(id, 28), [id]);

  const effectiveDur = duration > 0 ? duration : Math.max(1, durationSec || 1);
  const progress = Math.max(0, Math.min(1, currentTime / effectiveDur));
  const speed = SPEEDS[speedIdx];

  const togglePlay = () => {
    const a = audioRef.current;
    if (!a) return;
    if (playing) {
      a.pause();
      setPlaying(false);
    } else {
      a.playbackRate = speed;
      void a.play().then(() => setPlaying(true)).catch(() => {});
    }
  };

  const cycleSpeed = () => {
    const nextIdx = (speedIdx + 1) % SPEEDS.length;
    setSpeedIdx(nextIdx);
    if (audioRef.current) {
      audioRef.current.playbackRate = SPEEDS[nextIdx];
    }
  };

  const seekByFraction = (frac: number) => {
    const clamped = Math.max(0, Math.min(1, frac));
    const target = clamped * effectiveDur;
    setCurrentTime(target);
    if (audioRef.current) {
      audioRef.current.currentTime = target;
    }
  };

  return (
    <div className={`voice-msg-player ${isOut ? "out" : "in"}`}>
      <audio
        ref={audioRef}
        src={src}
        preload="metadata"
        onLoadedMetadata={() => {
          const d = audioRef.current?.duration;
          if (d && Number.isFinite(d) && d > 0) setDuration(d);
        }}
        onTimeUpdate={() => {
          if (audioRef.current) setCurrentTime(audioRef.current.currentTime);
        }}
        onEnded={() => {
          setPlaying(false);
          setCurrentTime(0);
        }}
      />
      <button
        type="button"
        className="voice-play-btn sm"
        onClick={togglePlay}
        aria-label={playing ? "Duraklat" : "Sesli mesajı oynat"}
      >
        {playing ? <Pause size={16} /> : <Play size={16} />}
      </button>
      <div className="voice-msg-center">
        <div
          className="voice-wave-bars interactive"
          role="slider"
          aria-label="Ses konumu"
          aria-valuemin={0}
          aria-valuemax={Math.round(effectiveDur)}
          aria-valuenow={Math.round(currentTime)}
          tabIndex={0}
          onClick={(e) => {
            const rect = e.currentTarget.getBoundingClientRect();
            seekByFraction((e.clientX - rect.left) / Math.max(1, rect.width));
          }}
        >
          {bars.map((amp, i) => {
            const f = bars.length > 1 ? i / (bars.length - 1) : 0;
            return (
              <span
                key={i}
                className={`voice-wave-bar ${f <= progress && progress > 0.005 ? "played" : "inside"}`}
                style={{ height: `${Math.round(amp * 100)}%` }}
              />
            );
          })}
        </div>
        <div className="voice-msg-meta">
          <span>
            {playing || currentTime > 0
              ? `${formatClock(currentTime)} / ${formatClock(effectiveDur)}`
              : formatClock(effectiveDur)}
          </span>
          <button
            type="button"
            className="voice-speed-chip sm"
            onClick={cycleSpeed}
            title="Oynatma hızı"
          >
            {formatSpeed(speed)}
          </button>
        </div>
      </div>
    </div>
  );
}
