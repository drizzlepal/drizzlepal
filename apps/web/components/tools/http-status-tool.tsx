"use client";

import { useState } from "react";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { ToolCardShell } from "@workspace/ui/components/tool-card-shell";
import { HTTP_STATUS_CODES } from "@/app/(dashboard)/toolbox/lib/tool-api";

export function HttpStatusTool() {
  const [code, setCode] = useState("");
  const [result, setResult] = useState<{ name: string; description: string } | null>(null);

  const handleLookup = () => {
    const codeNum = parseInt(code, 10);
    setResult(HTTP_STATUS_CODES[codeNum as keyof typeof HTTP_STATUS_CODES] || null);
  };

  return (
    <ToolCardShell title="HTTP 状态码查询">
      <div className="flex gap-2">
        <Input type="number" placeholder="状态码 (如 404)..." value={code} onChange={(e) => setCode(e.target.value)} />
        <Button onClick={handleLookup}>查询</Button>
      </div>
      {result && (
        <div className="p-4 border rounded-lg">
          <p className="font-medium">{code}: {result.name}</p>
          <p className="text-muted-foreground text-sm">{result.description}</p>
        </div>
      )}
      <div className="grid grid-cols-2 md:grid-cols-3 gap-2 text-xs">
        {Object.entries(HTTP_STATUS_CODES).map(([code, info]) => (
          <div key={code} className="p-2 border rounded">
            <span className="font-medium">{code}</span>: {info.name}
          </div>
        ))}
      </div>
    </ToolCardShell>
  );
}
