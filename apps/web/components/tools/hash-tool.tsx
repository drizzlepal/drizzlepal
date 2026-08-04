"use client";

import { useState } from "react";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Textarea } from "@workspace/ui/components/textarea";
import { ToolCardShell } from "@workspace/ui/components/tool-card-shell";
import { computeMd5, computeSha256 } from "@/app/(dashboard)/toolbox/lib/tool-api";

export function HashTool() {
  const [input, setInput] = useState("");
  const [md5Result, setMd5Result] = useState("");
  const [sha256Result, setSha256Result] = useState("");
  const [loading, setLoading] = useState(false);

  const handleCompute = async () => {
    setLoading(true);
    try { const [md5Res, sha256Res] = await Promise.all([computeMd5(input), computeSha256(input)]); setMd5Result(md5Res.hash); setSha256Result(sha256Res.hash); }
    catch (e) { console.error(e); }
    finally { setLoading(false); }
  };

  return (
    <ToolCardShell title="哈希计算">
      <Textarea placeholder="输入文本..." value={input} onChange={(e) => setInput(e.target.value)} rows={3} />
      <Button onClick={handleCompute} disabled={loading || !input}>{loading ? "计算中..." : "计算"}</Button>
      {md5Result && <div><p className="font-medium mb-1">MD5:</p><Input value={md5Result} readOnly className="font-mono text-xs" /></div>}
      {sha256Result && <div><p className="font-medium mb-1">SHA-256:</p><Input value={sha256Result} readOnly className="font-mono text-xs" /></div>}
    </ToolCardShell>
  );
}
