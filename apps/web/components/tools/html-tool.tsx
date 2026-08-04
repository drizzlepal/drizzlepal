"use client";

import { useState } from "react";
import { Button } from "@workspace/ui/components/button";
import { Textarea } from "@workspace/ui/components/textarea";
import { ToolCardShell } from "@workspace/ui/components/tool-card-shell";
import { htmlEscape, htmlUnescape } from "@/app/(dashboard)/toolbox/lib/tool-api";

export function HtmlTool() {
  const [input, setInput] = useState("");
  const [output, setOutput] = useState("");
  const [mode, setMode] = useState<"escape" | "unescape">("escape");

  const handleEscape = () => setOutput(htmlEscape(input));
  const handleUnescape = () => setOutput(htmlUnescape(input));

  return (
    <ToolCardShell title="HTML 转义">
      <div className="flex gap-2">
        <Button variant={mode === "escape" ? "default" : "outline"} onClick={() => setMode("escape")}>转义</Button>
        <Button variant={mode === "unescape" ? "default" : "outline"} onClick={() => setMode("unescape")}>反转义</Button>
      </div>
      <Textarea placeholder="输入文本..." value={input} onChange={(e) => setInput(e.target.value)} rows={4} />
      <div className="flex gap-2">
        <Button onClick={mode === "escape" ? handleEscape : handleUnescape}>转换</Button>
        <Button variant="outline" onClick={() => { setInput(""); setOutput(""); }}>清空</Button>
      </div>
      <Textarea placeholder="结果..." value={output} readOnly rows={4} />
    </ToolCardShell>
  );
}
