"use client";

import * as React from "react";
import { usePathname, useRouter } from "next/navigation";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";
import { DefinitionList } from "./components/definition/definition-list";
import { InstanceList } from "./components/instance/instance-list";
import { WorkflowDefinitionDialog } from "./definition-dialog";
import type { WorkflowDefinition } from "./lib/workflow-types";

// ==================== Props ====================

type Tab = "definitions" | "instances";

interface Props {
  definitions: WorkflowDefinition[];
  definitionsTotal: number;
  page: number;
  size: number;
  keyword: string;
  status: string;
  activeTab: Tab;
}

// ==================== 主组件 ====================

export function WorkflowClient(props: Props) {
  const router = useRouter();
  const pathname = usePathname();
  const [, startTransition] = React.useTransition();

  // 定义相关状态
  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [editing, setEditing] = React.useState<WorkflowDefinition | null>(null);

  // 更新 URL 参数
  const updateParams = React.useCallback(
    (patch: Record<string, string | number | null>) => {
      const params = new URLSearchParams();
      const values = {
        tab: props.activeTab === "definitions" ? null : props.activeTab,
        page: props.page === 1 ? null : props.page,
        size: props.size === 20 ? null : props.size,
        keyword: props.keyword || null,
        status: props.status || null,
        ...patch,
      };
      Object.entries(values).forEach(([key, value]) => {
        if (value !== null && value !== "" && value !== undefined) params.set(key, String(value));
      });
      startTransition(() => router.replace(`${pathname}${params.toString() ? `?${params}` : ""}`, { scroll: false }));
    },
    [pathname, props.activeTab, props.keyword, props.page, props.size, props.status, router]
  );

  // 刷新页面
  const refresh = React.useCallback(() => startTransition(() => router.refresh()), [router]);

  // 打开创建对话框
  const handleCreate = React.useCallback(() => {
    setEditing(null);
    setDialogOpen(true);
  }, []);

  // 打开编辑对话框
  const handleEdit = React.useCallback((definition: WorkflowDefinition) => {
    setEditing(definition);
    setDialogOpen(true);
  }, []);

  return (
    <div className="flex min-h-0 flex-1 flex-col gap-4">
      <Tabs
        value={props.activeTab}
        onValueChange={(tab) => updateParams({ tab: tab === "definitions" ? null : tab, page: 1, status: null })}
        className="flex min-h-0 flex-1"
      >
        <TabsList>
          <TabsTrigger value="definitions">流程定义</TabsTrigger>
          <TabsTrigger value="instances">运行记录</TabsTrigger>
        </TabsList>

        {/* 流程定义 Tab */}
        <TabsContent value="definitions" className="flex min-h-0 flex-1 flex-col gap-3">
          <DefinitionList
            definitions={props.definitions}
            total={props.definitionsTotal}
            page={props.page}
            size={props.size}
            keyword={props.keyword}
            onRefresh={refresh}
            onEdit={handleEdit}
            onCreate={handleCreate}
          />
        </TabsContent>

        {/* 运行记录 Tab */}
        <TabsContent value="instances" className="flex min-h-0 flex-1 flex-col gap-3">
          <InstanceList />
        </TabsContent>
      </Tabs>

      {/* 定义编辑对话框 */}
      <WorkflowDefinitionDialog
        open={dialogOpen}
        onOpenChange={setDialogOpen}
        editing={editing}
        onSaved={() => {
          setDialogOpen(false);
          refresh();
        }}
      />
    </div>
  );
}
