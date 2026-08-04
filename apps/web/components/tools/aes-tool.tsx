"use client";

import { useState } from "react";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Textarea } from "@workspace/ui/components/textarea";
import { ToolCardShell } from "@workspace/ui/components/tool-card-shell";
import { encryptAes, decryptAes } from "@/app/(dashboard)/toolbox/lib/tool-api";

export function AesTool() {
  const [plaintext, setPlaintext] = useState("");
  const [key, setKey] = useState("");
  const [ciphertext, setCiphertext] = useState("");
  const [iv, setIv] = useState("");
  const [result, setResult] = useState("");
  const [loading, setLoading] = useState(false);
  const [mode, setMode] = useState<"encrypt" | "decrypt">("encrypt");

  const handleEncrypt = async () => {
    setLoading(true);
    try { const res = await encryptAes({ plaintext, key }); setCiphertext(res.ciphertext); setIv(res.iv); setResult(""); }
    catch { setResult("加密失败"); }
    finally { setLoading(false); }
  };

  const handleDecrypt = async () => {
    setLoading(true);
    try { const res = await decryptAes({ ciphertext, key, iv }); setResult(res.plaintext); }
    catch { setResult("解密失败"); }
    finally { setLoading(false); }
  };

  return (
    <ToolCardShell title="AES 加密/解密">
      <div className="flex gap-2">
        <Button variant={mode === "encrypt" ? "default" : "outline"} onClick={() => setMode("encrypt")}>加密</Button>
        <Button variant={mode === "decrypt" ? "default" : "outline"} onClick={() => setMode("decrypt")}>解密</Button>
      </div>
      {mode === "encrypt" ? (
        <>
          <Textarea placeholder="明文..." value={plaintext} onChange={(e) => setPlaintext(e.target.value)} rows={3} />
          <Input placeholder="密钥 (16字符)..." value={key} onChange={(e) => setKey(e.target.value)} />
          <Button onClick={handleEncrypt} disabled={loading || !plaintext || !key}>{loading ? "处理中..." : "加密"}</Button>
          {ciphertext && (
            <div className="space-y-2">
              <Input placeholder="密文 (Base64)..." value={ciphertext} readOnly />
              <Input placeholder="IV (Base64)..." value={iv} readOnly />
            </div>
          )}
        </>
      ) : (
        <>
          <Textarea placeholder="密文 (Base64)..." value={ciphertext} onChange={(e) => setCiphertext(e.target.value)} rows={3} />
          <Input placeholder="密钥..." value={key} onChange={(e) => setKey(e.target.value)} />
          <Input placeholder="IV (Base64)..." value={iv} onChange={(e) => setIv(e.target.value)} />
          <Button onClick={handleDecrypt} disabled={loading || !ciphertext || !key || !iv}>{loading ? "处理中..." : "解密"}</Button>
          {result && <Textarea placeholder="明文..." value={result} readOnly rows={3} />}
        </>
      )}
      {(result === "加密失败" || result === "解密失败") && <p className="text-red-500 text-sm">{result}</p>}
    </ToolCardShell>
  );
}
