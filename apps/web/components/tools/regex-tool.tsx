"use client";

import { useState } from "react";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Textarea } from "@workspace/ui/components/textarea";
import { ToolCardShell } from "@workspace/ui/components/tool-card-shell";

export function RegexTool() {
  const [pattern, setPattern] = useState("");
  const [flags, setFlags] = useState("g");
  const [testString, setTestString] = useState("");
  const [matches, setMatches] = useState<string[]>([]);
  const [error, setError] = useState("");

  const handleTest = () => {
    setError("");
    setMatches([]);
    try { const regex = new RegExp(pattern, flags); const results = testString.match(regex); setMatches(results || []); }
    catch { setError("无效的正则表达式"); }
  };

  return (
    <ToolCardShell title="正则测试">
      <div className="flex gap-2">
        <Input placeholder="正则表达式..." value={pattern} onChange={(e) => setPattern(e.target.value)} className="font-mono" />
        <Input placeholder="标志..." value={flags} onChange={(e) => setFlags(e.target.value)} className="w-20" />
      </div>
      <Textarea placeholder="测试字符串..." value={testString} onChange={(e) => setTestString(e.target.value)} rows={4} />
      <Button onClick={handleTest}>测试</Button>
      {error && <p className="text-red-500 text-sm">{error}</p>}
      <div>
        <p className="font-medium mb-2">匹配结果 ({matches.length} 个):</p>
        <Textarea value={matches.join("\n")} readOnly rows={4} />
      </div>
    </ToolCardShell>
  );
}
