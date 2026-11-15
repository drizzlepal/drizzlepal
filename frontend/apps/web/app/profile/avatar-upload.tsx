"use client";

import * as React from "react";
import { useRouter } from "next/navigation";
import { Loader2, UserRound } from "lucide-react";
import { cn } from "@workspace/ui/lib/utils";
import { getErrorMessage } from "@workspace/commons/errors";
import { toast } from "@workspace/ui/lib/sonner";
import { uploadAvatar, type ProfileDTO } from "@/lib/profile-api";
import { handleAuthError } from "./profile-page-client";
import { PixelAvatar } from "@/components/pixel-avatar";

/** 头像尺寸上限（与后端一致）。 */
const MAX_AVATAR_BYTES = 2 * 1024 * 1024;

const ACCEPTED_TYPES = ["image/jpeg", "image/png", "image/webp", "image/gif"];

export function AvatarUpload({
  profile,
  onUpdated,
}: {
  profile: ProfileDTO | null;
  onUpdated: (profile: ProfileDTO) => void;
}) {
  const router = useRouter();
  const inputRef = React.useRef<HTMLInputElement>(null);
  const [uploading, setUploading] = React.useState(false);
  const [previewUrl, setPreviewUrl] = React.useState<string | null>(null);
  const [avatarLoadFailed, setAvatarLoadFailed] = React.useState(false);

  // 头像 URL 变化时重置加载失败标记（新预览/上传成功/回滚都会触发）
  React.useEffect(() => {
    setAvatarLoadFailed(false);
  }, [previewUrl, profile?.avatarUrl]);

  const avatarUrl = previewUrl ?? profile?.avatarUrl ?? null;
  const displayAvatarUrl = avatarUrl && !avatarLoadFailed ? avatarUrl : null;

  const handleFile = async (file: File) => {
    if (!ACCEPTED_TYPES.includes(file.type)) {
      toast("仅支持 JPG/PNG/WEBP/GIF 图片");
      return;
    }
    if (file.size > MAX_AVATAR_BYTES) {
      toast("头像文件不能超过 2MB");
      return;
    }
    setUploading(true);
    setAvatarLoadFailed(false);
    // 本地预览（object URL），上传成功后由服务端 URL 替换
    const preview = URL.createObjectURL(file);
    setPreviewUrl(preview);
    try {
      const updated = await uploadAvatar(file);
      onUpdated(updated);
      toast("头像已更新");
    } catch (err) {
      if (handleAuthError(err, router)) return;
      toast(getErrorMessage(err, "头像上传失败"));
      // 回滚本地预览
      setPreviewUrl(null);
    } finally {
      URL.revokeObjectURL(preview);
      setPreviewUrl(null);
      setUploading(false);
    }
  };

  return (
    <div className="relative">
      <button
        type="button"
        aria-label="更换头像"
        disabled={uploading}
        onClick={() => inputRef.current?.click()}
        className={cn(
          "flex size-20 items-center justify-center overflow-hidden rounded-full border border-border/60 bg-muted/40",
          "transition-colors hover:border-foreground/30",
          uploading && "cursor-not-allowed opacity-70",
        )}
      >
        {uploading ? (
          <Loader2 className="size-6 animate-spin text-muted-foreground" />
        ) : displayAvatarUrl ? (
          // eslint-disable-next-line @next/next/no-img-element -- 头像 URL 来自本站对象存储
          <img
            src={displayAvatarUrl}
            alt="头像"
            className="size-full object-cover"
            onError={() => setAvatarLoadFailed(true)}
          />
        ) : (
          <PixelAvatar
            seed={profile?.nickname || profile?.username || "default"}
            size={20}
            className="size-full"
          />
        )}
      </button>
      <input
        ref={inputRef}
        type="file"
        accept={ACCEPTED_TYPES.join(",")}
        className="hidden"
        onChange={(e) => {
          const file = e.target.files?.[0];
          e.target.value = "";
          if (file) void handleFile(file);
        }}
      />
      {!profile?.avatarUrl && !uploading ? (
        <UserRound className="pointer-events-none absolute -bottom-1 -right-1 size-4 rounded-full border border-border/60 bg-background p-0.5 text-muted-foreground" />
      ) : null}
    </div>
  );
}
