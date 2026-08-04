"use client";

import Image from "next/image";
import { useState } from "react";
import { Button } from "@workspace/ui/components/button";
import { Textarea } from "@workspace/ui/components/textarea";
import { ToolCardShell } from "@workspace/ui/components/tool-card-shell";
import { generateQrCode } from "@/app/(dashboard)/toolbox/lib/tool-api";

export function QrCodeTool() {
  const [content, setContent] = useState("");
  const [imageBase64, setImageBase64] = useState("");
  const [loading, setLoading] = useState(false);

  const handleGenerate = async () => {
    setLoading(true);
    try { const res = await generateQrCode(content, 200, 200); setImageBase64(res.imageBase64); }
    catch (e) { console.error(e); }
    finally { setLoading(false); }
  };

  return (
    <ToolCardShell title="二维码生成">
      <Textarea placeholder="输入内容..." value={content} onChange={(e) => setContent(e.target.value)} rows={3} />
      <Button onClick={handleGenerate} disabled={loading || !content}>{loading ? "生成中..." : "生成二维码"}</Button>
      {imageBase64 && (
        <div className="flex justify-center">
          <Image
            src={`data:image/png;base64,${imageBase64}`}
            alt="QR Code"
            width={200}
            height={200}
            className="border rounded"
            unoptimized
          />
        </div>
      )}
    </ToolCardShell>
  );
}
