"use client";

import * as React from "react";
import { Server, Wrench } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { fetchProviders } from "@/lib/agentic-api";
import type { Provider } from "@workspace/domains-agentic/domain";
import { ChatPanel } from "./chat-panel";
import { ProviderDrawer } from "./provider-drawer";
import { ToolDrawer } from "./tool-drawer";

interface AgenticWorkspaceProps {
  initialProviders: Provider[];
}

export function AgenticWorkspace({ initialProviders }: AgenticWorkspaceProps) {
  const [providers, setProviders] = React.useState(initialProviders);
  const [providerOpen, setProviderOpen] = React.useState(false);
  const [toolOpen, setToolOpen] = React.useState(false);

  const refreshProviders = React.useCallback(() => {
    fetchProviders({ page: 1, size: 100 })
      .then((res) => setProviders(res.records))
      .catch(() => undefined);
  }, []);

  return (
    <div className="flex h-full flex-col">
      <header className="flex shrink-0 items-center justify-between gap-4 border-b px-6 py-3">
        <div>
          <h1 className="text-lg font-semibold">智能体</h1>
          <p className="text-sm text-muted-foreground">与模型对话，管理模型提供商与工具调用</p>
        </div>
        <div className="flex items-center gap-2">
          <Button
            variant="outline"
            onClick={() => setProviderOpen(true)}
            data-testid="open-provider-drawer"
          >
            <Server />
            模型提供商
          </Button>
          <Button variant="outline" onClick={() => setToolOpen(true)} data-testid="open-tool-drawer">
            <Wrench />
            工具调用
          </Button>
        </div>
      </header>

      <div className="min-h-0 flex-1">
        <ChatPanel providers={providers} />
      </div>

      <ProviderDrawer
        open={providerOpen}
        onOpenChange={setProviderOpen}
        providers={providers}
        onChanged={refreshProviders}
      />
      <ToolDrawer open={toolOpen} onOpenChange={setToolOpen} />
    </div>
  );
}
