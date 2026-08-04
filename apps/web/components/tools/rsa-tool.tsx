"use client";

import { useState } from "react";
import { Button } from "@workspace/ui/components/button";
import { Textarea } from "@workspace/ui/components/textarea";
import { ToolCardShell } from "@workspace/ui/components/tool-card-shell";
import { generateRsaKey } from "@/app/(dashboard)/toolbox/lib/tool-api";

export function RsaTool() {
  const [keySize, setKeySize] = useState(2048);
  const [publicKey, setPublicKey] = useState("");
  const [privateKey, setPrivateKey] = useState("");
  const [loading, setLoading] = useState(false);

  const handleGenerate = async () => {
    setLoading(true);
    try { const res = await generateRsaKey(keySize); setPublicKey(res.publicKey); setPrivateKey(res.privateKey); }
    catch (e) { console.error(e); }
    finally { setLoading(false); }
  };

  return (
    <ToolCardShell title="RSA 密钥生成">
      <div className="flex gap-2 items-center">
        <span>密钥长度:</span>
        <select value={keySize} onChange={(e) => setKeySize(Number(e.target.value))} className="border rounded px-2 py-1">
          <option value={1024}>1024</option>
          <option value={2048}>2048</option>
          <option value={4096}>4096</option>
        </select>
      </div>
      <Button onClick={handleGenerate} disabled={loading}>{loading ? "生成中..." : "生成密钥对"}</Button>
      {publicKey && (
        <>
          <div><p className="font-medium mb-1">公钥:</p><Textarea value={publicKey} readOnly rows={6} className="font-mono text-xs" /></div>
          <div><p className="font-medium mb-1">私钥:</p><Textarea value={privateKey} readOnly rows={6} className="font-mono text-xs" /></div>
        </>
      )}
    </ToolCardShell>
  );
}
