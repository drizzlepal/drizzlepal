"use client";

import { useState } from "react";
import { Button } from "@workspace/ui/components/button";
import { Textarea } from "@workspace/ui/components/textarea";
import { ToolCardShell } from "@workspace/ui/components/tool-card-shell";
import { formatJson, minifyJson } from "@/app/(dashboard)/toolbox/lib/tool-api";

export function JsonTool() {
  const [input, setInput] = useState("");
  const [output, setOutput] = useState("");
  const [error, setError] = useState("");
  const [mode, setMode] = useState<"format" | "minify">("format");

  const handleFormat = () => { try { setOutput(formatJson(input)); setError(""); } catch { setError("无效的 JSON"); setOutput(""); } };
  const handleMinify = () => { try { setOutput(minifyJson(input)); setError(""); } catch { setError("无效的 JSON"); setOutput(""); } };

  return (
    <ToolCardShell title="JSON 格式化">
      <div className="flex gap-2">
        <Button variant={mode === "format" ? "default" : "outline"} onClick={() => setMode("format")}>格式化</Button>
        <Button variant={mode === "minify" ? "default" : "outline"} onClick={() => setMode("minify")}>压缩</Button>
      </div>
      <Textarea placeholder='{"key": "value"}' value={input} onChange={(e) => setInput(e.target.value)} rows={4} />
      <div className="flex gap-2">
        <Button onClick={mode === "format" ? handleFormat : handleMinify}>转换</Button>
        <Button variant="outline" onClick={() => { setInput(""); setOutput(""); setError(""); }}>清空</Button>
      </div>
      {error && <p className="text-red-500 text-sm">{error}</p>}
      <Textarea placeholder="结果..." value={output} readOnly rows={4} />
    </ToolCardShell>
  );
}
