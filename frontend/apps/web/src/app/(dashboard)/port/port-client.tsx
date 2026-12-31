"use client";

import * as React from "react";
import { useRouter } from "next/navigation";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";
import { Table, TableHeader, TableBody, TableRow, TableHead, TableCell } from "@workspace/ui/components/table";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@workspace/ui/components/select";
import { Dialog, DialogContent, DialogHeader, DialogTitle } from "@workspace/ui/components/dialog";
import { Textarea } from "@workspace/ui/components/textarea";
import { Plus, Search, Filter, Edit, Trash2, Play, Copy, Loader2, Check } from "lucide-react";
import type { Port, PortType, PortCategory } from "@workspace/domains-port/domain";
import { PORT_CATEGORY_LABELS, PORT_TYPE_LABELS } from "@workspace/domains-port/domain";
import { createPort, updatePort, deletePort, invokePort } from "@/lib/client/apis/port-api";
import { cn } from "@workspace/ui/lib/utils";
import { Label } from "@workspace/ui/components/label";

// 下拉「全部」选项的哨兵值：Radix Select 禁止 SelectItem 使用空字符串 value
// （空串被保留用于清空选择、显示 placeholder），此前空串导致页面水合崩溃。
const PORT_ALL_VALUE = "__all__";

// ==================== Types ====================

type Tab = "list" | "test";

interface Props {
  ports: Port[];
  portsTotal: number;
  page: number;
  size: number;
  keyword: string;
  type: string;
  category: string;
  enabled: boolean | undefined;
}

// ==================== Port List Component ====================

function PortList({
  ports,
  total,
  page,
  size,
  keyword,
  type,
  category,
  enabled,
  onRefresh,
  onEdit,
  onCreate,
  onDelete,
  onTest,
}: {
  ports: Port[];
  total: number;
  page: number;
  size: number;
  keyword: string;
  type: string;
  category: string;
  enabled: boolean | undefined;
  onRefresh: () => void;
  onEdit: (port: Port) => void;
  onCreate: () => void;
  onDelete: (id: string) => void;
  onTest: (port: Port) => void;
}) {
  return (
    <div className="flex flex-col gap-3">
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-2">
          <Button onClick={onCreate}>
            <Plus className="h-4 w-4 mr-2" />
            新建端口
          </Button>
          <Button variant="outline" onClick={onRefresh}>
            <Loader2 className="h-4 w-4 mr-2 animate-spin" />
            刷新
          </Button>
        </div>
        <div className="flex items-center gap-2">
          <Input
            placeholder="搜索名称/代码..."
            value={keyword}
            onChange={(e) => {
              const params = new URLSearchParams(window.location.search);
              if (e.target.value) params.set("keyword", e.target.value);
              else params.delete("keyword");
              params.set("page", "1");
              window.location.search = params.toString();
            }}
            className="w-64"
          />
          <Select value={type || PORT_ALL_VALUE} onValueChange={(v) => {
            const params = new URLSearchParams(window.location.search);
            if (v !== PORT_ALL_VALUE) params.set("type", v);
            else params.delete("type");
            params.set("page", "1");
            window.location.search = params.toString();
          }}>
            <SelectTrigger className="w-40"><SelectValue placeholder="类型" /></SelectTrigger>
            <SelectContent>
              <SelectItem value={PORT_ALL_VALUE}>全部</SelectItem>
              <SelectItem value="INTERNAL">内部</SelectItem>
              <SelectItem value="EXTERNAL">外部</SelectItem>
            </SelectContent>
          </Select>
          <Select value={category || PORT_ALL_VALUE} onValueChange={(v) => {
            const params = new URLSearchParams(window.location.search);
            if (v !== PORT_ALL_VALUE) params.set("category", v);
            else params.delete("category");
            params.set("page", "1");
            window.location.search = params.toString();
          }}>
            <SelectTrigger className="w-40"><SelectValue placeholder="分类" /></SelectTrigger>
            <SelectContent>
              <SelectItem value={PORT_ALL_VALUE}>全部</SelectItem>
              <SelectItem value="CRYPTO">加密</SelectItem>
              <SelectItem value="ENCODING">编码</SelectItem>
              <SelectItem value="HTTP">HTTP</SelectItem>
              <SelectItem value="CRAWLER">爬虫</SelectItem>
            </SelectContent>
          </Select>
          <Select value={enabled === undefined ? PORT_ALL_VALUE : String(enabled)} onValueChange={(v) => {
            const params = new URLSearchParams(window.location.search);
            if (v !== PORT_ALL_VALUE) params.set("enabled", v);
            else params.delete("enabled");
            params.set("page", "1");
            window.location.search = params.toString();
          }}>
            <SelectTrigger className="w-32"><SelectValue placeholder="状态" /></SelectTrigger>
            <SelectContent>
              <SelectItem value={PORT_ALL_VALUE}>全部</SelectItem>
              <SelectItem value="true">启用</SelectItem>
              <SelectItem value="false">禁用</SelectItem>
            </SelectContent>
          </Select>
        </div>
      </div>

      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>名称</TableHead>
            <TableHead>代码</TableHead>
            <TableHead>类型</TableHead>
            <TableHead>分类</TableHead>
            <TableHead>状态</TableHead>
            <TableHead>操作</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {ports.map((port) => (
            <TableRow key={port.id}>
              <TableCell><span className="font-medium">{port.name}</span></TableCell>
              <TableCell><code className="text-sm bg-muted px-1.5 py-0.5 rounded">{port.code}</code></TableCell>
              <TableCell>
                <span className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs ${port.type === "INTERNAL" ? "bg-blue-100 text-blue-800" : "bg-green-100 text-green-800"}`}>
                  {PORT_TYPE_LABELS[port.type]}
                </span>
              </TableCell>
              <TableCell>
                <span className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs ${port.category === "CRYPTO" ? "bg-purple-100 text-purple-800" : port.category === "ENCODING" ? "bg-orange-100 text-orange-800" : port.category === "HTTP" ? "bg-cyan-100 text-cyan-800" : "bg-pink-100 text-pink-800"}`}>
                  {PORT_CATEGORY_LABELS[port.category]}
                </span>
              </TableCell>
              <TableCell>
                <input type="checkbox" checked={port.enabled} disabled className="h-4 w-4" />
              </TableCell>
              <TableCell>
                <div className="flex items-center gap-2">
                  <Button variant="ghost" size="icon" onClick={() => onTest(port)}>
                    <Play className="h-4 w-4" />
                  </Button>
                  <Button variant="ghost" size="icon" onClick={() => onEdit(port)}>
                    <Edit className="h-4 w-4" />
                  </Button>
                  <Button variant="ghost" size="icon" className="text-red-600 hover:text-red-700" onClick={() => onDelete(port.id)}>
                    <Trash2 className="h-4 w-4" />
                  </Button>
                </div>
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>

      <div className="flex items-center justify-between text-sm text-muted-foreground">
        <span>第 {page} 页，共 {Math.ceil(total / size)} 页，总计 {total} 条</span>
        <div className="flex items-center gap-2">
          <Button
            variant="outline"
            size="sm"
            onClick={() => {
              const params = new URLSearchParams(window.location.search);
              params.set("page", String(page - 1));
              window.location.search = params.toString();
            }}
            disabled={page <= 1}
          >
            上一页
          </Button>
          <Button
            variant="outline"
            size="sm"
            onClick={() => {
              const params = new URLSearchParams(window.location.search);
              params.set("page", String(page + 1));
              window.location.search = params.toString();
            }}
            disabled={page >= Math.ceil(total / size)}
          >
            下一页
          </Button>
        </div>
      </div>
    </div>
  );
}

// ==================== Port Form Dialog ====================

interface PortFormDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  editing: Port | null;
  onSubmit: (data: Partial<Port>) => Promise<void>;
  isSubmitting: boolean;
}

function PortFormDialog({ open, onOpenChange, editing, onSubmit, isSubmitting }: PortFormDialogProps) {
  const [formData, setFormData] = React.useState<Partial<Port>>({
    name: "",
    code: "",
    type: "INTERNAL",
    category: "CRYPTO",
    configJson: "{}",
    enabled: true,
  });

  React.useEffect(() => {
    if (editing) {
      setFormData({
        name: editing.name,
        code: editing.code,
        type: editing.type,
        category: editing.category,
        configJson: editing.configJson,
        enabled: editing.enabled,
      });
    } else {
      setFormData({ name: "", code: "", type: "INTERNAL", category: "CRYPTO", configJson: "{}", enabled: true });
    }
  }, [editing]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await onSubmit(formData);
      onOpenChange(false);
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-2xl max-h-[90vh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{editing ? "编辑端口" : "新建端口"}</DialogTitle>
        </DialogHeader>
        <form onSubmit={handleSubmit} className="space-y-4 p-4">
          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-2">
              <Label htmlFor="name">名称 *</Label>
              <Input
                id="name"
                value={formData.name || ""}
                onChange={(e) => setFormData({ ...formData, name: e.target.value })}
                required
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="code">代码 *</Label>
              <Input
                id="code"
                value={formData.code || ""}
                onChange={(e) => setFormData({ ...formData, code: e.target.value })}
                required
                disabled={!!editing}
              />
            </div>
            <div className="space-y-2">
              <Label htmlFor="type">类型 *</Label>
              <Select value={formData.type || "INTERNAL"} onValueChange={(v) => setFormData({ ...formData, type: v as PortType })}>
                <SelectTrigger><SelectValue /></SelectTrigger>
                <SelectContent>
                  <SelectItem value="INTERNAL">内部</SelectItem>
                  <SelectItem value="EXTERNAL">外部</SelectItem>
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-2">
              <Label htmlFor="category">分类 *</Label>
              <Select value={formData.category || "CRYPTO"} onValueChange={(v) => setFormData({ ...formData, category: v as PortCategory })}>
                <SelectTrigger><SelectValue /></SelectTrigger>
                <SelectContent>
                  <SelectItem value="CRYPTO">加密</SelectItem>
                  <SelectItem value="ENCODING">编码</SelectItem>
                  <SelectItem value="HTTP">HTTP</SelectItem>
                  <SelectItem value="CRAWLER">爬虫</SelectItem>
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-2 col-span-2">
              <Label htmlFor="configJson">配置 (JSON) *</Label>
              <Textarea
                id="configJson"
                value={formData.configJson || "{}"}
                onChange={(e) => setFormData({ ...formData, configJson: e.target.value })}
                rows={8}
                className="font-mono text-sm"
                placeholder='{"key": "base64-encoded-key", "mode": "CBC", "encoding": "base64"}'
              />
            </div>
            <div className="flex items-center gap-2 col-span-2">
              <input
                type="checkbox"
                id="enabled"
                checked={formData.enabled ?? true}
                onChange={(e) => setFormData({ ...formData, enabled: e.target.checked })}
                className="h-4 w-4 rounded border-gray-300 text-primary focus:ring-primary"
              />
              <Label htmlFor="enabled" className="cursor-pointer">
                启用
              </Label>
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-4 border-t">
            <Button type="button" variant="outline" onClick={() => onOpenChange(false)} disabled={isSubmitting}>
              取消
            </Button>
            <Button type="submit" disabled={isSubmitting}>
              {isSubmitting ? <Loader2 className="h-4 w-4 mr-2 animate-spin" /> : null}
              {editing ? "更新" : "创建"}
            </Button>
          </div>
        </form>
      </DialogContent>
    </Dialog>
  );
}

// ==================== Test Invoke Dialog ====================

interface TestInvokeDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  port: Port | null;
  isTesting: boolean;
}

function TestInvokeDialog({ open, onOpenChange, port, isTesting }: TestInvokeDialogProps) {
  const [input, setInput] = React.useState("{}");
  const [output, setOutput] = React.useState<string | null>(null);
  const [error, setError] = React.useState<string | null>(null);

  const handleTest = async () => {
    setOutput(null);
    setError(null);
    try {
      const parsed = JSON.parse(input);
      const result = await invokePort(port!.id, parsed);
      if (result.success) {
        setOutput(JSON.stringify(result.data, null, 2));
      } else {
        throw new Error(result.error || "未知错误");
      }
    } catch (err) {
      setError(getErrorMessage(err));
    }
  };

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-3xl max-h-[90vh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>测试调用: {port?.name} ({port?.code})</DialogTitle>
        </DialogHeader>
        <div className="p-4 space-y-4">
          <div className="space-y-2">
            <Label htmlFor="test-input">输入 (JSON)</Label>
            <Textarea
              id="test-input"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              rows={10}
              className="font-mono text-sm"
              placeholder='{"plaintext": "hello world"}'
            />
          </div>
          <Button onClick={handleTest} disabled={isTesting} className="w-full">
            {isTesting ? <Loader2 className="h-4 w-4 mr-2 animate-spin" /> : null}
            执行测试
          </Button>
          {error && (
            <div className="space-y-2 p-4 bg-red-50 border border-red-200 rounded-lg text-red-800">
              <div className="font-medium">错误</div>
              <pre className="text-sm whitespace-pre-wrap">{error}</pre>
            </div>
          )}
          {output !== null && (
            <div className="space-y-2 p-4 bg-green-50 border border-green-200 rounded-lg text-green-800">
              <div className="flex items-center justify-between">
                <div className="font-medium">输出</div>
                <Button variant="ghost" size="icon" onClick={() => navigator.clipboard.writeText(output)}>
                  <Copy className="h-4 w-4" />
                </Button>
              </div>
              <pre className="text-sm whitespace-pre-wrap bg-white p-3 rounded border">{output}</pre>
            </div>
          )}
        </div>
      </DialogContent>
    </Dialog>
  );
}

// ==================== Main Port Client ====================

export function PortClient(props: Props) {
  const router = useRouter();
  const [, startTransition] = React.useTransition();
  const [isSubmitting, setIsSubmitting] = React.useState(false);
  const [isTesting, setIsTesting] = React.useState(false);
  const [editing, setEditing] = React.useState<Port | null>(null);
  const [dialogOpen, setDialogOpen] = React.useState(false);
  const [testPort, setTestPort] = React.useState<Port | null>(null);
  const [testDialogOpen, setTestDialogOpen] = React.useState(false);

  const refresh = React.useCallback(() => startTransition(() => router.refresh()), [router]);

  const handleCreate = React.useCallback(() => {
    setEditing(null);
    setDialogOpen(true);
  }, []);

  const handleEdit = React.useCallback((port: Port) => {
    setEditing(port);
    setDialogOpen(true);
  }, []);

  const handleDelete = async (id: string) => {
    if (!confirm("确定要删除这个端口吗？")) return;
    try {
      await deletePort(id);
      toast.success("删除成功");
      refresh();
    } catch (err) {
      toast.error(getErrorMessage(err));
    }
  };

  const handleSubmit = async (data: Partial<Port>) => {
    setIsSubmitting(true);
    try {
      if (editing) {
        await updatePort(editing.id, data);
        toast.success("更新成功");
      } else {
        await createPort(data as Omit<Port, "id" | "createdAt" | "updatedAt" | "createdBy" | "updatedBy">);
        toast.success("创建成功");
      }
      refresh();
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleTest = React.useCallback((port: Port) => {
    setTestPort(port);
    setTestDialogOpen(true);
  }, []);

  return (
    <div className="flex min-h-0 flex-1 flex-col gap-4">
      <PortList
        ports={props.ports}
        total={props.portsTotal}
        page={props.page}
        size={props.size}
        keyword={props.keyword}
        type={props.type}
        category={props.category}
        enabled={props.enabled}
        onRefresh={refresh}
        onEdit={handleEdit}
        onCreate={handleCreate}
        onDelete={handleDelete}
        onTest={handleTest}
      />
      <PortFormDialog
        open={dialogOpen}
        onOpenChange={setDialogOpen}
        editing={editing}
        onSubmit={handleSubmit}
        isSubmitting={isSubmitting}
      />
      <TestInvokeDialog
        open={testDialogOpen}
        onOpenChange={setTestDialogOpen}
        port={testPort}
        isTesting={isTesting}
      />
    </div>
  );
}