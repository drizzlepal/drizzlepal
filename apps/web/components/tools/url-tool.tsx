"use client";

import { useState } from "react";
import { Button } from "@workspace/ui/components/button";
import { Textarea } from "@workspace/ui/components/textarea";
import { ToolCardShell } from "@workspace/ui/components/tool-card-shell";
import { urlEncode, urlDecode } from "@/app/(dashboard)/toolbox/lib/tool-api";

export function UrlTool() {
  const [input, setInput] = useState("");
  const [output, setOutput] = useState("");
  const [mode, setMode] = useState<"encode" | "decode">("encode");

  const handleEncode = () => setOutput(urlEncode(input));
  const handleDecode = () => { try { setOutput(urlDecode(input)); } catch { setOutput("解码错误"); } };

  return (
    <ToolCardShell title="URL 编码/解码">
      <div className="flex gap-2">
        <Button variant={mode === "encode" ? "default" : "outline"} onClick={() => setMode("encode")}>编码</Button>
        <Button variant={mode === "decode" ? "default" : "outline"} onClick={() => setMode("decode")}>解码</Button>
      </div>
      <Textarea placeholder="输入文本..." value={input} onChange={(e) => setInput(e.target.value)} rows={4} />
      <div className="flex gap-2">
        <Button onClick={mode === "encode" ? handleEncode : handleDecode}>转换</Button>
        <Button variant="outline" onClick={() => { setInput(""); setOutput(""); }}>清空</Button>
      </div>
      <Textarea placeholder="结果..." value={output} readOnly rows={4} />
    </ToolCardShell>
  );
}
