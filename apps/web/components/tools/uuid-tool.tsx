"use client";

import { useState } from "react";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { ToolCardShell } from "@workspace/ui/components/tool-card-shell";
import { generateUuid } from "@/app/(dashboard)/toolbox/lib/tool-api";

export function UuidTool() {
  const [uuid, setUuid] = useState("");
  const [loading, setLoading] = useState(false);

  const handleGenerate = async () => {
    setLoading(true);
    try { const res = await generateUuid(); setUuid(res.uuid); }
    catch (e) { console.error(e); }
    finally { setLoading(false); }
  };

  return (
    <ToolCardShell title="UUID 生成">
      <Button onClick={handleGenerate} disabled={loading}>{loading ? "生成中..." : "生成 UUID"}</Button>
      {uuid && <Input value={uuid} readOnly className="font-mono" />}
    </ToolCardShell>
  );
}
