import { getInitials, isSafeMediaUrl } from "../utils/media";

interface AvatarProps {
  name?: string;
  photoUrl?: string;
  size?: "sm" | "md" | "lg";
  online?: boolean;
}

export function Avatar({ name, photoUrl, size = "md", online }: AvatarProps) {
  const cls = size === "sm" ? "avatar sm" : size === "lg" ? "avatar lg" : "avatar";
  const safeSrc = isSafeMediaUrl(photoUrl) ? photoUrl : undefined;
  return (
    <span className="avatar-wrap">
      <span className={cls}>
        {safeSrc ? <img src={safeSrc} alt={name || "Profil"} /> : getInitials(name)}
      </span>
      {online ? <span className="online-dot" aria-label="Çevrimiçi" /> : null}
    </span>
  );
}
