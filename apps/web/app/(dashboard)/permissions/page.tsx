"use client";

import { useState, useEffect, useMemo, useCallback } from "react";
import Link from "next/link";
import { Pencil, Plus, Trash2 } from "lucide-react";
import { DataTable, type DataTableColumn } from "@workspace/ui/components/data-table";
import { Button } from "@workspace/ui/components/button";
import { Confirm } from "@workspace/ui/components/confirm";
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Input } from "@workspace/ui/components/input";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import { TransferSelectModal } from "@/components/transfer-select-modal";
import { toast } from "@workspace/ui/lib/sonner";
import {
  createPermission,
  deletePermission,
  fetchPermissions,
  updatePermission,
} from "@/lib/user-api";
import { fetchResources } from "@/lib/resource-api";
import type {
  Permission,
  PermissionAction,
  PermissionResource,
  Resource,
} from "@/lib/models";
import { ResizableSidebar } from "@workspace/ui/components/resizable-sidebar";
import { MultiSelect } from "@workspace/ui/components/multi-select";
import { DropdownMenu, DropdownMenuTrigger, DropdownMenuContent, DropdownMenuItem } from "@workspace/ui/components/dropdown-menu";
import { TreeView, type TreeNode } from "@workspace/ui/components/tree-view";

type TabId = "users" | "roles" | "perms" | "resources" | "org";

interface PMUser {
  id: string; name: string; email: string;
  role: "admin" | "editor" | "viewer"; status: "on" | "off";
}
interface PMRole { id: string; name: string; key: string; desc: string; permIds: string[]; }
interface PMPerm { id: string; name: string; key: string; desc: string; resourceModuleIds?: string[]; resourceItemIds?: string[]; }
interface PMResourceNode { id: string; name: string; key: string; desc?: string; children?: PMResourceNode[]; }
interface PMItemCategory { id: string; name: string; key?: string; desc?: string; children?: PMItemCategory[]; }
interface PMItem { id: string; name: string; key?: string; categoryId: string; attrs: Record<string, string>; relatedItemIds?: string[]; }
interface PMOrgNode { id: string; name: string; parentId: string | null; sort: number; desc: string; }

const permissionResources: PermissionResource[] = [
  "users",
  "roles",
  "schedules",
  "tags",
  "categories",
];

const permissionActions: PermissionAction[] = ["view", "create", "edit", "delete"];

const permissionResourceLabel: Record<PermissionResource, string> = {
  users: "用户",
  roles: "角色",
  schedules: "日程",
  tags: "标签",
  categories: "类别",
};

const permissionActionLabel: Record<PermissionAction, string> = {
  view: "查看",
  create: "创建",
  edit: "编辑",
  delete: "删除",
};

type PermissionFormData = {
  name: string;
  description: string;
  resource: PermissionResource;
  action: PermissionAction;
  resourceIds: string[];
};

const EMPTY_PERMISSION_FORM: PermissionFormData = {
  name: "",
  description: "",
  resource: "users",
  action: "view",
  resourceIds: [],
};

function RealPermissionForm(props: {
  open: boolean;
  editingPermission: Permission | null;
  formData: PermissionFormData;
  onSubmit: (e: React.FormEvent) => void;
  onOpenChange: (open: boolean) => void;
  onDataChange: (data: PermissionFormData) => void;
  submitting: boolean;
  resourceItems: { id: string; name: string }[];
  resourceModalOpen: boolean;
  onResourceModalOpenChange: (open: boolean) => void;
}) {
  const {
    open,
    editingPermission,
    formData,
    onSubmit,
    onOpenChange,
    onDataChange,
    submitting,
    resourceItems,
    resourceModalOpen,
    onResourceModalOpenChange,
  } = props;

  const selectedNames = useMemo(() => {
    const map = new Map(resourceItems.map((item) => [item.id, item.name]));
    return formData.resourceIds.map((id) => map.get(id) || id).join(", ");
  }, [formData.resourceIds, resourceItems]);

  return (
    <>
      <Dialog open={open} onOpenChange={onOpenChange}>
        <DialogContent className="sm:max-w-lg" closeOnOverlayClick={false}>
          <DialogHeader>
            <DialogTitle>{editingPermission ? "编辑权限" : "新建权限"}</DialogTitle>
          </DialogHeader>
          <form onSubmit={onSubmit} className="space-y-4">
            <div>
              <label className="mb-1 block text-sm font-medium">名称</label>
              <Input
                value={formData.name}
                onChange={(e) => onDataChange({ ...formData, name: e.target.value })}
                placeholder="请输入权限名称"
                required
              />
            </div>
            <div>
              <label className="mb-1 block text-sm font-medium">描述</label>
              <Input
                value={formData.description}
                onChange={(e) => onDataChange({ ...formData, description: e.target.value })}
                placeholder="请输入权限描述"
              />
            </div>
            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label className="mb-1 block text-sm font-medium">资源</label>
                <select
                  value={formData.resource}
                  onChange={(e) => onDataChange({
                    ...formData,
                    resource: e.target.value as PermissionResource,
                  })}
                  className="flex h-10 w-full items-center rounded-md border border-input bg-background px-3 py-2 text-sm"
                >
                  {permissionResources.map((resource) => (
                    <option key={resource} value={resource}>
                      {permissionResourceLabel[resource]}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="mb-1 block text-sm font-medium">动作</label>
                <select
                  value={formData.action}
                  onChange={(e) => onDataChange({
                    ...formData,
                    action: e.target.value as PermissionAction,
                  })}
                  className="flex h-10 w-full items-center rounded-md border border-input bg-background px-3 py-2 text-sm"
                >
                  {permissionActions.map((action) => (
                    <option key={action} value={action}>
                      {permissionActionLabel[action]}
                    </option>
                  ))}
                </select>
              </div>
            </div>
            <div>
              <label className="mb-2 block text-sm font-medium">资源项</label>
              <Button type="button" variant="outline" onClick={() => onResourceModalOpenChange(true)}>
                {formData.resourceIds.length > 0
                  ? `已选择 ${formData.resourceIds.length} 个资源`
                  : "选择资源"}
              </Button>
              {selectedNames && (
                <p className="mt-1 truncate text-xs text-muted-foreground">{selectedNames}</p>
              )}
            </div>
            <div className="flex justify-end gap-2 pt-4">
              <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
                取消
              </Button>
              <Button type="submit" disabled={submitting}>
                {submitting ? "保存中..." : editingPermission ? "保存" : "创建"}
              </Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>
      <TransferSelectModal
        open={resourceModalOpen}
        onOpenChange={onResourceModalOpenChange}
        items={resourceItems}
        selectedValues={formData.resourceIds}
        onChange={(values) => onDataChange({ ...formData, resourceIds: values })}
        title="选择资源"
      />
    </>
  );
}

function RealPermissionsPage() {
  const [permissions, setPermissions] = useState<Permission[]>([]);
  const [resources, setResources] = useState<Resource[]>([]);
  const [loading, setLoading] = useState(true);
  const [keyword, setKeyword] = useState("");
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [formOpen, setFormOpen] = useState(false);
  const [resourceModalOpen, setResourceModalOpen] = useState(false);
  const [editingPermission, setEditingPermission] = useState<Permission | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [formData, setFormData] = useState<PermissionFormData>(EMPTY_PERMISSION_FORM);
  const [deleteConfirmOpen, setDeleteConfirmOpen] = useState(false);
  const [deletingPermission, setDeletingPermission] = useState<Permission | null>(null);
  const [deleteConfirming, setDeleteConfirming] = useState(false);

  const loadPermissions = useCallback(async () => {
    setLoading(true);
    try {
      setPermissions(await fetchPermissions());
    } catch (error) {
      console.error("Failed to fetch permissions:", error);
    } finally {
      setLoading(false);
    }
  }, []);

  const loadResources = useCallback(async () => {
    try {
      const response = await fetchResources({ page: 1, pageSize: 500 });
      setResources(response.data);
    } catch (error) {
      console.error("Failed to fetch resources:", error);
    }
  }, []);

  useEffect(() => {
    void loadPermissions();
    void loadResources();
  }, [loadPermissions, loadResources]);

  const filteredPermissions = useMemo(() => {
    const query = keyword.trim().toLowerCase();
    if (!query) return permissions;
    return permissions.filter((permission) => {
      const resourceText = permissionResourceLabel[permission.resource].toLowerCase();
      const actionText = permissionActionLabel[permission.action].toLowerCase();
      return (
        permission.name.toLowerCase().includes(query) ||
        permission.description.toLowerCase().includes(query) ||
        resourceText.includes(query) ||
        actionText.includes(query)
      );
    });
  }, [keyword, permissions]);

  const pagedPermissions = useMemo(() => {
    const start = (page - 1) * pageSize;
    return filteredPermissions.slice(start, start + pageSize);
  }, [filteredPermissions, page, pageSize]);

  const resourceNameMap = useMemo(
    () => new Map(resources.map((resource) => [resource.id, resource.name])),
    [resources],
  );

  const resourceItems = useMemo(
    () => resources.map((resource) => ({ id: resource.id, name: resource.name })),
    [resources],
  );

  const columns: DataTableColumn<Permission>[] = useMemo(() => [
    { key: "name", header: "名称", width: "w-44" },
    { key: "description", header: "描述" },
    {
      key: "resource",
      header: "资源",
      width: "w-24",
      render: (item) => permissionResourceLabel[item.resource],
    },
    {
      key: "action",
      header: "动作",
      width: "w-24",
      render: (item) => permissionActionLabel[item.action],
    },
    {
      key: "resourceIds",
      header: "资源项",
      render: (item) =>
        item.resourceIds && item.resourceIds.length > 0
          ? item.resourceIds.map((id) => resourceNameMap.get(id) || id).slice(0, 3).join(", ")
          : "-",
    },
  ], [resourceNameMap]);

  const handleCreate = () => {
    setEditingPermission(null);
    setFormData(EMPTY_PERMISSION_FORM);
    setFormOpen(true);
  };

  const handleEdit = (permission: Permission) => {
    setEditingPermission(permission);
    setFormData({
      name: permission.name,
      description: permission.description,
      resource: permission.resource,
      action: permission.action,
      resourceIds: permission.resourceIds ?? [],
    });
    setFormOpen(true);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const payload = {
        name: formData.name.trim(),
        description: formData.description.trim(),
        resource: formData.resource,
        action: formData.action,
        resourceIds: formData.resourceIds,
      };
      if (editingPermission) {
        await updatePermission(editingPermission.id, payload);
        toast.success("权限已更新");
      } else {
        await createPermission(payload);
        toast.success("权限已创建");
      }
      await loadPermissions();
      setFormOpen(false);
      setEditingPermission(null);
    } catch (error) {
      console.error("Failed to save permission:", error);
      toast.error("保存权限失败");
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = (permission: Permission) => {
    setDeletingPermission(permission);
    setDeleteConfirmOpen(true);
  };

  const handleDeleteConfirm = async () => {
    if (!deletingPermission) return;
    setDeleteConfirming(true);
    try {
      await deletePermission(deletingPermission.id);
      await loadPermissions();
      toast.success("权限已删除");
    } catch (error) {
      console.error("Failed to delete permission:", error);
      toast.error("删除权限失败");
    } finally {
      setDeleteConfirming(false);
      setDeleteConfirmOpen(false);
      setDeletingPermission(null);
    }
  };

  const permissionRowActions = (item: Permission) => (
    <div className="flex items-center gap-1">
      <TableRowAction
        icon={<Pencil className="size-3" />}
        label="编辑"
        tooltip="编辑"
        onClick={() => handleEdit(item)}
      />
      <TableRowAction
        icon={<Trash2 className="size-3" />}
        label="删除"
        tooltip="删除"
        onClick={() => handleDelete(item)}
      />
    </div>
  );

  return (
    <>
      <div className="mb-4 rounded-xl border bg-card p-4">
        <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h1 className="text-lg font-semibold">权限管理</h1>
            <p className="text-sm text-muted-foreground">管理权限定义，并关联资源与动作范围。</p>
          </div>
          <div className="flex flex-wrap gap-2 text-sm">
            <Link href="/users" className="rounded-md border px-3 py-1.5 text-muted-foreground transition hover:bg-muted hover:text-foreground">用户</Link>
            <Link href="/roles" className="rounded-md border px-3 py-1.5 text-muted-foreground transition hover:bg-muted hover:text-foreground">角色</Link>
            <Link href="/resources" className="rounded-md border px-3 py-1.5 text-muted-foreground transition hover:bg-muted hover:text-foreground">资源</Link>
          </div>
        </div>
      </div>

      <DataTable
        description="权限列表"
        data={pagedPermissions}
        loading={loading}
        total={filteredPermissions.length}
        page={page}
        pageSize={pageSize}
        onPageChange={setPage}
        onPageSizeChange={(size) => { setPageSize(size); setPage(1); }}
        onRefresh={loadPermissions}
        columns={columns}
        rowActions={permissionRowActions}
        actions={
          <Button onClick={handleCreate}>
            <Plus className="mr-1 h-4 w-4" />
            新建权限
          </Button>
        }
        filters={
          <Input
            placeholder="搜索名称、描述、资源或动作..."
            value={keyword}
            onChange={(e) => { setKeyword(e.target.value); setPage(1); }}
            className="w-64"
          />
        }
      />

      <RealPermissionForm
        open={formOpen}
        editingPermission={editingPermission}
        formData={formData}
        onSubmit={handleSubmit}
        onOpenChange={setFormOpen}
        onDataChange={setFormData}
        submitting={submitting}
        resourceItems={resourceItems}
        resourceModalOpen={resourceModalOpen}
        onResourceModalOpenChange={setResourceModalOpen}
      />

      <Confirm
        open={deleteConfirmOpen}
        onOpenChange={(open) => !open && setDeleteConfirmOpen(false)}
        title="确认删除"
        description={deletingPermission ? `确定要删除权限 \"${deletingPermission.name}\" 吗？此操作无法撤销。` : undefined}
        confirmText={deleteConfirming ? "删除中..." : "删除"}
        confirmVariant="destructive"
        onConfirm={handleDeleteConfirm}
        confirmDisabled={deleteConfirming}
      />
    </>
  );
}

function LegacyPermissionsPage() {
  return <RealPermissionsPage />;
}

const DEFAULT_USERS: PMUser[] = [
  { id: "pu1", name: "张三", email: "zhangsan@example.com", role: "admin", status: "on" },
  { id: "pu2", name: "李四", email: "lisi@example.com", role: "editor", status: "on" },
  { id: "pu3", name: "王五", email: "wangwu@example.com", role: "viewer", status: "on" },
  { id: "pu4", name: "赵六", email: "zhaoliu@example.com", role: "editor", status: "off" },
];
const DEFAULT_ROLES: PMRole[] = [
  { id: "pr1", name: "管理员", key: "admin", desc: "系统管理员，拥有全部权限", permIds: ["pp1","pp2","pp3","pp4","pp5","pp6","pp7","pp8"] },
  { id: "pr2", name: "编辑者", key: "editor", desc: "内容编辑，可管理用户和内容", permIds: ["pp1","pp2","pp3","pp4"] },
  { id: "pr3", name: "观察者", key: "viewer", desc: "只读访问，仅能查看数据", permIds: ["pp1","pp5"] },
];
const DEFAULT_PERMS: PMPerm[] = [
  { id: "pp1", name: "用户查看", key: "user:read", desc: "查看用户列表和基本信息" },
  { id: "pp2", name: "用户创建", key: "user:create", desc: "创建新用户账号" },
  { id: "pp3", name: "用户编辑", key: "user:update", desc: "编辑用户信息和角色" },
  { id: "pp4", name: "用户删除", key: "user:delete", desc: "删除用户账号" },
  { id: "pp5", name: "角色查看", key: "role:read", desc: "查看角色列表和权限" },
  { id: "pp6", name: "角色创建", key: "role:create", desc: "创建新角色" },
  { id: "pp7", name: "角色编辑", key: "role:update", desc: "编辑角色和权限分配" },
  { id: "pp8", name: "角色删除", key: "role:delete", desc: "删除角色" },
];
const DEFAULT_RESOURCES: PMResourceNode[] = [
  { id: "prs_c1", name: "业务模块", key: "module:biz", desc: "业务类页面模块", children: [
    { id: "prs1", name: "用户管理", key: "resource:user", desc: "用户管理模块" },
    { id: "prs2", name: "角色管理", key: "resource:role", desc: "角色管理模块" },
    { id: "prs3", name: "权限管理", key: "resource:perm", desc: "权限管理模块" },
  ]},
  { id: "prs_c2", name: "内容管理", key: "module:content", desc: "内容类页面模块", children: [
    { id: "prs4", name: "日程管理", key: "resource:schedule", desc: "日程管理模块" },
    { id: "prs5", name: "工具管理", key: "resource:tool", desc: "工具管理模块" },
  ]},
];
const DEFAULT_ITEM_CATS: PMItemCategory[] = [
  { id: "pic1", name: "通用配置", key: "system:config", desc: "系统通用配置项", children: [] },
  { id: "pic2", name: "业务参数", key: "biz:params", desc: "业务相关参数", children: [] },
  { id: "pic3", name: "界面文本", key: "ui:texts", desc: "界面多语言文本", children: [] },
];
const DEFAULT_ITEMS: PMItem[] = [
  { id: "pit1", categoryId: "pic1", name: "系统名称", key: "system:name", attrs: { "值": "Drizzlepal", "备注": "产品名称" } },
  { id: "pit2", categoryId: "pic1", name: "版本号", key: "system:version", attrs: { "值": "1.0.0", "更新日期": "2025-01-01" } },
  { id: "pit3", categoryId: "pic2", name: "税率", key: "biz:tax_rate", attrs: { "百分比": "13%", "说明": "增值税标准税率" } },
];
const DEFAULT_ORG: PMOrgNode[] = [
  { id: "po1", name: "总公司", parentId: null, sort: 1, desc: "" },
  { id: "po2", name: "技术部", parentId: "po1", sort: 1, desc: "负责产品研发与技术架构" },
  { id: "po3", name: "产品部", parentId: "po1", sort: 2, desc: "负责产品规划与设计" },
  { id: "po4", name: "市场部", parentId: "po1", sort: 3, desc: "负责品牌与市场推广" },
  { id: "po5", name: "前端组", parentId: "po2", sort: 1, desc: "" },
  { id: "po6", name: "后端组", parentId: "po2", sort: 2, desc: "" },
  { id: "po7", name: "设计组", parentId: "po3", sort: 1, desc: "" },
  { id: "po8", name: "运营组", parentId: "po4", sort: 1, desc: "" },
];

const ROLE_LABELS: Record<"admin"|"editor"|"viewer", string> = { admin: "管理员", editor: "编辑者", viewer: "观察者" };
const STATUS_LABELS: Record<string, string> = { on: "启用", off: "停用" };

let _lastId = Date.now();
function genId(): string { return `pm-${++_lastId}`; }

function omit<T extends Record<string, unknown>>(obj: T, keys: string[]): Record<string, unknown> {
  const r: Record<string, unknown> = {};
  for (const k of Object.keys(obj)) {
    if (!keys.includes(k)) r[k] = obj[k];
  }
  return r;
}


const SIDEBAR_TABS: { id: TabId; label: string; icon: React.ReactNode }[] = [
  { id: "users", label: "用户管理", icon: <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg> },
  { id: "roles", label: "角色管理", icon: <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg> },
  { id: "perms", label: "权限策略", icon: <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor"><rect x="3" y="11" width="18" height="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg> },
  { id: "resources", label: "资源管理", icon: <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor"><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/></svg> },
  { id: "org", label: "组织结构", icon: <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg> },
];

export default function PermissionsPage() {
  const [activeTab, setActiveTab] = useState<TabId>("users");
  const [filter, setFilter] = useState("");

  const [users, setUsers] = useState<PMUser[]>(DEFAULT_USERS);
  const [roles, setRoles] = useState<PMRole[]>(DEFAULT_ROLES);
  const [perms, setPerms] = useState<PMPerm[]>(DEFAULT_PERMS);
  const [resModules, setResModules] = useState<PMResourceNode[]>(DEFAULT_RESOURCES);
  const [resCollapsed, setResCollapsed] = useState<Set<string>>(new Set());
  const [resSubTab, setResSubTab] = useState<"modules" | "items">("modules");
  const [resFilter, setResFilter] = useState("");

  const [itemCats, setItemCats] = useState<PMItemCategory[]>(DEFAULT_ITEM_CATS);
  const [itemCatsCollapsed, setItemCatsCollapsed] = useState<Set<string>>(new Set());
  const [selItemCatId, setSelItemCatId] = useState<string | null>(null);
  const [items, setItems] = useState<PMItem[]>(DEFAULT_ITEMS);

  const [orgNodes, setOrgNodes] = useState<PMOrgNode[]>(DEFAULT_ORG);
  const [orgCollapsed, setOrgCollapsed] = useState<Set<string>>(new Set());

  const [modal, setModal] = useState<Record<string, unknown> | null>(null);
  const [confirmDialog, setConfirmDialog] = useState<{ title: string; message: string; onConfirm: () => void } | null>(null);
  const [resSelector, setResSelector] = useState<{ moduleIds: string[]; itemIds: string[] } | null>(null);
  const [resSelTab, setResSelTab] = useState<"modules" | "items">("modules");
  const [resSelModCollapsed, setResSelModCollapsed] = useState<Set<string>>(new Set());
  const [resSelItemCollapsed, setResSelItemCollapsed] = useState<Set<string>>(new Set());
  const [resSelSearch, setResSelSearch] = useState("");

  useEffect(() => { try { const v = localStorage.getItem("_pm_users"); if (v) setUsers(JSON.parse(v)); } catch { /* ignore */ } }, []);
  useEffect(() => { try { const v = localStorage.getItem("_pm_roles"); if (v) setRoles(JSON.parse(v)); } catch { /* ignore */ } }, []);
  useEffect(() => { try { const v = localStorage.getItem("_pm_perms"); if (v) setPerms(JSON.parse(v)); } catch { /* ignore */ } }, []);
  useEffect(() => { try { const v = localStorage.getItem("_pm_resources"); if (v) setResModules(JSON.parse(v)); } catch { /* ignore */ } }, []);
  useEffect(() => { try { const v = localStorage.getItem("_pm_item_cats"); if (v) setItemCats(JSON.parse(v)); } catch { /* ignore */ } }, []);
  useEffect(() => { try { const v = localStorage.getItem("_pm_items"); if (v) setItems(JSON.parse(v)); } catch { /* ignore */ } }, []);
  useEffect(() => { try { const v = localStorage.getItem("_pm_org"); if (v) setOrgNodes(JSON.parse(v)); } catch { /* ignore */ } }, []);

  useEffect(() => { try { localStorage.setItem("_pm_users", JSON.stringify(users)); } catch { /* ignore */ } }, [users]);
  useEffect(() => { try { localStorage.setItem("_pm_roles", JSON.stringify(roles)); } catch { /* ignore */ } }, [roles]);
  useEffect(() => { try { localStorage.setItem("_pm_perms", JSON.stringify(perms)); } catch { /* ignore */ } }, [perms]);
  useEffect(() => { try { localStorage.setItem("_pm_resources", JSON.stringify(resModules)); } catch { /* ignore */ } }, [resModules]);
  useEffect(() => { try { localStorage.setItem("_pm_item_cats", JSON.stringify(itemCats)); } catch { /* ignore */ } }, [itemCats]);
  useEffect(() => { try { localStorage.setItem("_pm_items", JSON.stringify(items)); } catch { /* ignore */ } }, [items]);
  useEffect(() => { try { localStorage.setItem("_pm_org", JSON.stringify(orgNodes)); } catch { /* ignore */ } }, [orgNodes]);

  const filteredUsers = useMemo(() => {
    if (!filter) return users;
    const q = filter.toLowerCase();
    return users.filter((u) => u.name.toLowerCase().includes(q) || u.email.toLowerCase().includes(q));
  }, [users, filter]);
  const filteredRoles = useMemo(() => {
    if (!filter) return roles;
    const q = filter.toLowerCase();
    return roles.filter((r) => r.name.toLowerCase().includes(q) || r.desc.toLowerCase().includes(q));
  }, [roles, filter]);
  const filteredPerms = useMemo(() => {
    if (!filter) return perms;
    const q = filter.toLowerCase();
    return perms.filter((p) => p.name.toLowerCase().includes(q) || p.key.toLowerCase().includes(q));
  }, [perms, filter]);

  const isRes = activeTab === "resources";
  const addBtnLabel = activeTab === "users" ? "新建用户" : activeTab === "roles" ? "新建角色" : activeTab === "perms" ? "新建权限" : activeTab === "org" ? "新建部门" : "";

  function getCatPath(id: string): string {
    function find(list: PMItemCategory[], path: string[]): string[] | null {
      for (const c of list) {
        if (c.id === id) return [...path, c.name];
        if (c.children) { const r = find(c.children, [...path, c.name]); if (r) return r; }
      }
      return null;
    }
    return find(itemCats, [])?.join(" > ") ?? "";
  }

  const itemOptions = useMemo(() => {
    const opts: { value: string; label: string; key?: string; group: string }[] = [];
    for (const item of items) {
      opts.push({ value: item.id, label: item.name, key: item.key, group: getCatPath(item.categoryId) });
    }
    return opts;
  }, [items, itemCats]);

  const itemResourceTree = useMemo((): TreeNode[] => {
    function build(list: PMItemCategory[]): TreeNode[] {
      return list.map((c) => ({
        id: c.id,
        label: c.name,
        children: [
          ...(c.children ? build(c.children) : []),
          ...items.filter((i) => i.categoryId === c.id).map((i) => ({ id: i.id, label: i.name })),
        ],
      }));
    }
    return build(itemCats);
  }, [itemCats, items]);

  function closeModal() { setModal(null); }

  function handleAdd() {
    if (activeTab === "users") openUserModal();
    else if (activeTab === "roles") openRoleModal();
    else if (activeTab === "perms") openPermModal();
    else if (activeTab === "org") openOrgAddChild(null);
  }

  // ===== User CRUD =====
  function openUserModal(id?: string) {
    if (id) { const u = users.find((x) => x.id === id)!; setModal({ type: "user", editId: id, name: u.name, email: u.email, role: u.role, status: u.status }); }
    else setModal({ type: "user", name: "", email: "", role: "editor", status: "on" });
  }
  function saveUser() {
    const d = modal as Record<string, string> | null; if (!d) return;
    const name = (d.name || "").trim(); const email = (d.email || "").trim();
    if (!name || !email) return;
    const role = d.role as "admin"|"editor"|"viewer"; const status = d.status as "on"|"off";
    if (d.editId) setUsers((p) => p.map((u) => u.id === d.editId ? { ...u, name, email, role, status } : u));
    else setUsers((p) => [...p, { id: genId(), name, email, role, status }]);
    closeModal();
  }
  function deleteUser(id: string) { setConfirmDialog({ title: "确认删除", message: "确定删除该用户？", onConfirm: () => setUsers((p) => p.filter((u) => u.id !== id)) }); }

  // ===== Role CRUD =====
  function openRoleModal(id?: string) {
    if (id) { const r = roles.find((x) => x.id === id)!; setModal({ type: "role", editId: id, name: r.name, key: r.key, desc: r.desc, permIds: r.permIds }); }
    else setModal({ type: "role", name: "", key: "", desc: "", permIds: [] as string[] });
  }
  function saveRole() {
    const d = modal as Record<string, unknown> | null; if (!d) return;
    const name = ((d.name as string) || "").trim(); const key = ((d.key as string) || "").trim(); const desc = ((d.desc as string) || "").trim();
    if (!name || !key) return;
    const permIds = (d.permIds as string[]) || [];
    if (d.editId) setRoles((p) => p.map((r) => r.id === d.editId ? { ...r, name, key, desc, permIds } : r));
    else setRoles((p) => [...p, { id: genId(), name, key, desc, permIds }]);
    closeModal();
  }
  function deleteRole(id: string) { setConfirmDialog({ title: "确认删除", message: "确定删除该角色？", onConfirm: () => setRoles((p) => p.filter((r) => r.id !== id)) }); }

  // ===== Permission CRUD =====
  function openPermModal(id?: string) {
    if (id) { const p = perms.find((x) => x.id === id)!; setModal({ type: "perm", editId: id, name: p.name, key: p.key, desc: p.desc, resourceModuleIds: p.resourceModuleIds || [], resourceItemIds: p.resourceItemIds || [] }); }
    else setModal({ type: "perm", name: "", key: "", desc: "", resourceModuleIds: [] as string[], resourceItemIds: [] as string[] });
  }
  function savePerm() {
    const d = modal as Record<string, unknown> | null; if (!d) return;
    const name = (d.name as string || "").trim(); const key = (d.key as string || "").trim(); const desc = (d.desc as string || "").trim();
    if (!name || !key) return;
    const resourceModuleIds = (d.resourceModuleIds as string[]) || [];
    const resourceItemIds = (d.resourceItemIds as string[]) || [];
    if (d.editId) setPerms((p) => p.map((x) => x.id === d.editId ? { ...x, name, key, desc, resourceModuleIds, resourceItemIds } : x));
    else setPerms((p) => [...p, { id: genId(), name, key, desc, resourceModuleIds, resourceItemIds }]);
    closeModal();
  }
  function deletePerm(id: string) { setConfirmDialog({ title: "确认删除", message: "确定删除该权限？", onConfirm: () => setPerms((p) => p.filter((x) => x.id !== id)) }); }

  // ===== Resource Module CRUD =====
  function findResNode(list: PMResourceNode[], id: string): PMResourceNode | null {
    for (const n of list) { if (n.id === id) return n; if (n.children) { const f = findResNode(n.children, id); if (f) return f; } }
    return null;
  }
  function removeResNode(list: PMResourceNode[], id: string): boolean {
    for (let i = list.length - 1; i >= 0; i--) {
      if (list[i]!.id === id) { list.splice(i, 1); return true; }
      if (list[i]!.children && removeResNode(list[i]!.children!, id)) return true;
    }
    return false;
  }
  function countResDesc(list: PMResourceNode[]): number {
    let c = 0;
    for (const n of list) { c++; if (n.children) c += countResDesc(n.children); }
    return c;
  }
  function openResModal(id?: string, parentId?: string) {
    if (id) {
      const n = findResNode(resModules, id);
      if (!n) return;
      setModal({ type: "resModule", editId: id, name: n.name, key: n.key, desc: n.desc || "" });
    } else if (parentId) {
      setModal({ type: "resModule", parentId, name: "", key: "", desc: "" });
    } else {
      setModal({ type: "resModule", name: "", key: "", desc: "" });
    }
  }
  function saveResModule() {
    const d = modal as Record<string, string> | null; if (!d) return;
    const name = (d.name || "").trim(); const key = (d.key || "").trim(); const desc = (d.desc || "").trim();
    if (!name || !key) return;
    if (d.editId) {
      setResModules((prev) => {
        const c = structuredClone(prev);
        const n = findResNode(c, d.editId as string);
        if (n) { n.name = name; n.key = key; n.desc = desc; }
        return c;
      });
    } else if (d.parentId) {
      setResModules((prev) => {
        const c = structuredClone(prev);
        const p = findResNode(c, d.parentId as string);
        if (p) { if (!p.children) p.children = []; p.children.push({ id: genId(), name, key, desc }); }
        return c;
      });
    } else {
      setResModules((prev) => [...prev, { id: genId(), name, key, desc }]);
    }
    closeModal();
  }
  function deleteResModule(id: string) {
    const n = findResNode(resModules, id);
    if (!n) return;
    const cnt = 1 + (n.children ? countResDesc(n.children) : 0);
    const msg = cnt > 1 ? `该模块包含 ${cnt} 个模块，确定全部删除？` : `确定删除页面模块「${n.name}」？`;
    setConfirmDialog({ title: "确认删除", message: msg, onConfirm: () => {
      setResModules((prev) => { const c = structuredClone(prev); removeResNode(c, id); return c; });
    }});
  }

  // ===== Item Category CRUD =====
  function findItemCat(list: PMItemCategory[], id: string): PMItemCategory | null {
    for (const c of list) { if (c.id === id) return c; if (c.children) { const f = findItemCat(c.children, id); if (f) return f; } }
    return null;
  }
  function removeItemCat(list: PMItemCategory[], id: string): boolean {
    for (let i = list.length - 1; i >= 0; i--) {
      if (list[i]!.id === id) { list.splice(i, 1); return true; }
      if (list[i]!.children && removeItemCat(list[i]!.children!, id)) return true;
    }
    return false;
  }
  function getAllDescCatIds(list: PMItemCategory[]): string[] {
    const ids: string[] = [];
    for (const c of list) { ids.push(c.id); if (c.children) ids.push(...getAllDescCatIds(c.children)); }
    return ids;
  }
  function getFlatCatList(): { id: string; name: string }[] {
    const out: { id: string; name: string }[] = [];
    function walk(list: PMItemCategory[]) { for (const c of list) { out.push({ id: c.id, name: c.name }); if (c.children) walk(c.children); } }
    walk(itemCats);
    return out;
  }
  function getItemCatParentId(id: string): string | null {
    function find(list: PMItemCategory[], pid: string | null): string | null {
      for (const c of list) { if (c.id === id) return pid; if (c.children) { const f = find(c.children, c.id); if (f !== null) return f; } }
      return null;
    }
    return find(itemCats, null);
  }

  function openItemCatModal(id?: string, parentId?: string) {
    if (id) {
      const c = findItemCat(itemCats, id);
      if (!c) return;
      setModal({ type: "itemCat", editId: id, name: c.name, key: c.key || "", desc: c.desc || "", parentId: getItemCatParentId(id) || "" });
    } else if (parentId) {
      setModal({ type: "itemCat", parentId, name: "", key: "", desc: "" });
    } else {
      setModal({ type: "itemCat", name: "", key: "", desc: "", parentId: "" });
    }
  }
  function saveItemCat() {
    const d = modal as Record<string, string> | null; if (!d) return;
    const name = (d.name || "").trim(); const key = (d.key || "").trim(); const desc = (d.desc || "").trim();
    if (!name) return;
    if (d.editId) {
      setItemCats((prev) => {
        const c = structuredClone(prev);
        const node = findItemCat(c, d.editId as string);
        if (!node) return prev;
        const newPid = (d.parentId as string) || "";
        const oldPid = getItemCatParentId(d.editId as string) || "";
        if (newPid !== oldPid) {
          if (oldPid) { const op = findItemCat(c, oldPid); if (op?.children) { const idx = op.children.indexOf(node); if (idx !== -1) op.children.splice(idx, 1); } }
          else { const idx = c.indexOf(node); if (idx !== -1) c.splice(idx, 1); }
          if (newPid) { const np = findItemCat(c, newPid); if (np) { if (!np.children) np.children = []; np.children.push(node); } }
          else c.push(node);
        }
        node.name = name; node.key = key || undefined; node.desc = desc;
        return c;
      });
    } else {
      const newNode: PMItemCategory = { id: genId(), name, key: key || undefined, desc, children: [] };
      const pid = (d.parentId as string) || "";
      if (pid) {
        setItemCats((prev) => {
          const c = structuredClone(prev);
          const p = findItemCat(c, pid);
          if (p) { if (!p.children) p.children = []; p.children.push(newNode); }
          return c;
        });
      } else {
        setItemCats((prev) => [...prev, newNode]);
      }
    }
    closeModal();
  }
  function deleteItemCat(id: string) {
    const cat = findItemCat(itemCats, id);
    if (!cat) return;
    const allDesc = getAllDescCatIds(cat.children || []);
    allDesc.push(id);
    const itemCount = items.filter((i) => allDesc.includes(i.categoryId)).length;
    const total = allDesc.length;
    const msg = total > 1 ? `该类别包含 ${total} 个子类别和 ${itemCount} 个资源细项，删除后所有子类别及其资源细项将一并永久移除，不可恢复。确定删除？` : `将永久删除类别「${cat.name}」及其下所有资源细项，不可恢复。确定删除？`;
    setConfirmDialog({ title: "确认删除", message: msg, onConfirm: () => {
      setItemCats((prev) => { const c = structuredClone(prev); removeItemCat(c, id); return c; });
      setItems((prev) => prev.filter((i) => !allDesc.includes(i.categoryId)));
      setSelItemCatId((prev) => findItemCat(itemCats, prev || "") ? prev : null);
    }});
  }

  // ===== Item CRUD =====
  function openItemModal(id?: string) {
    if (id) {
      const item = items.find((i) => i.id === id);
      if (!item) return;
      setModal({ type: "item", editId: id, name: item.name, key: item.key || "", categoryId: item.categoryId, attrsJson: JSON.stringify(item.attrs, null, 2), relatedItemIds: item.relatedItemIds || [] });
    } else {
      setModal({ type: "item", name: "", key: "", categoryId: selItemCatId || "", attrsJson: "", relatedItemIds: [] });
    }
  }
  function saveItem() {
    const d = modal as Record<string, string> | null; if (!d) return;
    const name = (d.name || "").trim();
    if (!name) return;
    const key = (d.key || "").trim();
    const catId = (d.categoryId as string) || "";
    let newAttrs: Record<string, string> = {};
    const rawJson = (d.attrsJson || "").trim();
    if (rawJson) { try { newAttrs = JSON.parse(rawJson); } catch { return; } }
    const relatedItemIds: string[] = (d.relatedItemIds as unknown as string[]) || [];
    if (d.editId) {
      setItems((prev) => prev.map((i) => i.id === d.editId ? { ...i, name, key: key || undefined, categoryId: catId, attrs: newAttrs, relatedItemIds } : i));
    } else {
      setItems((prev) => [...prev, { id: genId(), name, key: key || undefined, categoryId: catId, attrs: newAttrs, relatedItemIds }]);
    }
    closeModal();
  }
  function deleteItem(id: string) { setConfirmDialog({ title: "确认删除", message: "确定删除该资源细项？", onConfirm: () => setItems((prev) => prev.filter((i) => i.id !== id).map((i) => ({ ...i, relatedItemIds: i.relatedItemIds?.filter((rid) => rid !== id) }))) }); }

  // ===== Org CRUD =====
  function openOrgAddChild(parentId: string | null) { setModal({ type: "org", parentId, name: "", desc: "", sort: "0" }); }
  function openOrgEdit(id: string) {
    const node = orgNodes.find((o) => o.id === id);
    if (!node) return;
    setModal({ type: "org", editId: id, name: node.name, desc: node.desc, sort: String(node.sort), parentId: node.parentId || "" });
  }
  function saveOrg() {
    const d = modal as Record<string, string> | null; if (!d) return;
    const name = (d.name || "").trim(); if (!name) return;
    const desc = (d.desc || "").trim(); const sort = parseInt((d.sort || "0")) || 0; const parentId = (d.parentId as string) || null;
    if (d.editId) {
      setOrgNodes((prev) => prev.map((o) => o.id === d.editId ? { ...o, name, desc, sort, parentId } : o));
    } else {
      setOrgNodes((prev) => [...prev, { id: genId(), name, parentId, sort, desc }]);
    }
    closeModal();
  }
  function deleteOrg(id: string) {
    setConfirmDialog({ title: "确认删除", message: "确定删除该部门及其所有子部门？", onConfirm: () => {
      const ids = [id];
      function collect(cid: string) { for (const o of orgNodes) { if (o.parentId === cid) { ids.push(o.id); collect(o.id); } } }
      collect(id);
      setOrgNodes((prev) => prev.filter((o) => !ids.includes(o.id)));
    }});
  }

  // ===== Org Tree =====
  const orgTreeData = useMemo(() => {
    const map = new Map<string, TreeNode & { sort: number; desc: string }>();
    const roots: (TreeNode & { sort: number; desc: string })[] = [];
    for (const n of orgNodes) {
      const en = { id: n.id, label: n.name, sort: n.sort, desc: n.desc, children: [] as (TreeNode & { sort: number; desc: string })[] };
      map.set(n.id, en);
    }
    for (const n of map.values()) {
      const pn = orgNodes.find((o) => o.id === n.id);
      if (pn?.parentId && map.has(pn.parentId)) map.get(pn.parentId)!.children!.push(n);
      else roots.push(n);
    }
    const sortFn = (a: TreeNode & { sort: number }, b: TreeNode & { sort: number }) => a.sort - b.sort;
    roots.sort(sortFn);
    for (const n of map.values()) (n.children as (TreeNode & { sort: number })[])?.sort(sortFn);
    return roots as TreeNode[];
  }, [orgNodes]);

  // Filtered module tree
  function filterModuleTree(list: PMResourceNode[], q: string): PMResourceNode[] {
    if (!q) return list;
    const out: PMResourceNode[] = [];
    for (const r of list) {
      const match = r.name.toLowerCase().includes(q) || r.key.toLowerCase().includes(q) || (r.desc || "").toLowerCase().includes(q);
      const children = r.children ? filterModuleTree(r.children, q) : [];
      if (match || children.length > 0) out.push({ ...r, children: match ? (r.children || []) : children });
    }
    return out;
  }
  const filteredModules = useMemo(() => filterModuleTree(resModules, resFilter), [resModules, resFilter]);

  // Filtered items by category
  const filteredItems = useMemo(() => {
    const catId = selItemCatId;
    if (!catId) return items;
    const cat = findItemCat(itemCats, catId);
    const catIds = [catId];
    if (cat?.children) catIds.push(...getAllDescCatIds(cat.children));
    return items.filter((i) => catIds.includes(i.categoryId));
  }, [items, itemCats, selItemCatId]);

  // ===== Modal Render =====
  function renderConfirm() {
    if (!confirmDialog) return null;
    return (
      <div className="modal-overlay open" onClick={() => setConfirmDialog(null)}>
        <div className="modal-box" onClick={(e) => e.stopPropagation()} style={{ width: 460 }}>
          <div className="modal-title">{confirmDialog.title}</div>
          <div style={{ fontSize: 14, color: "var(--text)", lineHeight: 1.7, marginBottom: 8 }}>{confirmDialog.message}</div>
          <div className="modal-actions">
            <button className="modal-btn modal-btn-secondary" onClick={() => setConfirmDialog(null)}>取消</button>
            <button className="modal-btn modal-btn-primary" onClick={() => { confirmDialog.onConfirm(); setConfirmDialog(null); }}
              style={{ background: "oklch(62% 0.14 30)", color: "#fff" }}>确认删除</button>
          </div>
        </div>
      </div>
    );
  }

  function renderModal() {
    if (!modal) return null;
    const d = modal as Record<string, string>;
    const t = d.type as string;

    if (t === "user") {
      return (
        <div className="modal-overlay open" onClick={closeModal}>
          <div className="modal-box" onClick={(e) => e.stopPropagation()}>
            <div className="modal-title">{d.editId ? "编辑用户" : "新建用户"}</div>
            <div><div className="modal-field">
              <label className="modal-label">姓名</label>
              <input className="modal-input" placeholder="请输入姓名" value={d.name || ""} onChange={(e) => setModal({ ...d, name: e.target.value })} autoFocus />
            </div><div className="modal-field">
              <label className="modal-label">邮箱</label>
              <input className="modal-input" placeholder="请输入邮箱" value={d.email || ""} onChange={(e) => setModal({ ...d, email: e.target.value })} />
            </div><div className="modal-field">
              <label className="modal-label">角色</label>
              <MultiSelect
                value={d.role ? [d.role as string] : []}
                onValueChange={(ids) => setModal({...d, role: ids[0] || ""})}
                options={(["admin","editor","viewer"] as const).map((r) => ({ value: r, label: ROLE_LABELS[r] }))}
                placeholder="选择角色…"
              />
            </div><div className="modal-field">
              <label className="modal-label">状态</label>
              <div style={{ display: "flex", gap: 10, marginTop: 6 }}>
                {(["on","off"] as const).map((s) => (
                  <label key={s} style={{ display:"flex", alignItems:"center", gap:6, cursor:"pointer", fontSize:13, color:"var(--text)" }}>
                    <input type="radio" name="muStatus" checked={d.status === s} onChange={() => setModal({...d, status: s})} />
                    {STATUS_LABELS[s]}
                  </label>
                ))}
              </div>
            </div></div>
            <div className="modal-actions">
              <button className="modal-btn modal-btn-secondary" onClick={closeModal}>取消</button>
              <button className="modal-btn modal-btn-primary" onClick={saveUser}>{d.editId ? "保存" : "创建"}</button>
            </div>
          </div>
        </div>
      );
    }

    if (t === "role") {
      const permIds = (d.permIds as unknown as string[]) || [];
      return (
        <div className="modal-overlay open" onClick={closeModal}>
          <div className="modal-box" onClick={(e) => e.stopPropagation()}>
            <div className="modal-title">{d.editId ? "编辑角色" : "新建角色"}</div>
            <div><div className="modal-field">
              <label className="modal-label">角色名称</label>
              <input className="modal-input" placeholder="请输入角色名称" value={d.name || ""} onChange={(e) => setModal({...d, name: e.target.value})} autoFocus />
            </div><div className="modal-field">
              <label className="modal-label">标识</label>
              <input className="modal-input" placeholder="例如 admin, editor" value={d.key || ""} onChange={(e) => setModal({...d, key: e.target.value})} />
            </div><div className="modal-field">
              <label className="modal-label">描述</label>
              <input className="modal-input" placeholder="简要描述角色" value={d.desc || ""} onChange={(e) => setModal({...d, desc: e.target.value})} />
            </div><div className="modal-field">
              <label className="modal-label">权限</label>
              <MultiSelect
                value={permIds}
                onValueChange={(ids) => setModal({...d, permIds: ids})}
                options={perms.map((p) => ({ value: p.id, label: p.name, key: p.key }))}
                placeholder="搜索并选择权限…"
              />
            </div></div>
            <div className="modal-actions">
              <button className="modal-btn modal-btn-secondary" onClick={closeModal}>取消</button>
              <button className="modal-btn modal-btn-primary" onClick={saveRole}>{d.editId ? "保存" : "创建"}</button>
            </div>
          </div>
        </div>
      );
    }

    if (t === "perm") {
      return (
        <div className="modal-overlay open" onClick={closeModal}>
          <div className="modal-box" onClick={(e) => e.stopPropagation()}>
            <div className="modal-title">{d.editId ? "编辑权限" : "新建权限"}</div>
            <div><div className="modal-field">
              <label className="modal-label">权限名称</label>
              <input className="modal-input" placeholder="例如 用户查看" value={d.name || ""} onChange={(e) => setModal({...d, name: e.target.value})} autoFocus />
            </div><div className="modal-field">
              <label className="modal-label">标识</label>
              <input className="modal-input" placeholder="例如 user:read" value={d.key || ""} onChange={(e) => setModal({...d, key: e.target.value})} />
            </div><div className="modal-field">
              <label className="modal-label">描述</label>
              <input className="modal-input" placeholder="简要描述权限" value={d.desc || ""} onChange={(e) => setModal({...d, desc: e.target.value})} />
            </div>
            <div className="modal-field">
              <label className="modal-label">关联资源</label>
              <div style={{ display:"flex", alignItems:"center", gap:8, marginTop:4 }}>
                 <button type="button" onClick={() => {
                   setResSelTab("modules");
                   setResSelector({ moduleIds: (d.resourceModuleIds as unknown as string[]) || [], itemIds: (d.resourceItemIds as unknown as string[]) || [] });
                   setResSelSearch("");
                 }} style={{ fontSize:12, padding:"5px 12px", borderRadius:4, border:"1px solid var(--border)", background:"var(--neu-white)", color:"var(--text)", cursor:"pointer", whiteSpace:"nowrap" }}>
                  选择资源
                </button>
                {((d.resourceModuleIds as unknown as string[])?.length || 0) + ((d.resourceItemIds as unknown as string[])?.length || 0) > 0 && (
                  <span style={{ fontSize:12, color:"var(--text-muted)" }}>
                    已选 {((d.resourceModuleIds as unknown as string[])?.length || 0) + ((d.resourceItemIds as unknown as string[])?.length || 0)} 项
                  </span>
                )}
              </div>
            </div></div>
            <div className="modal-actions">
              <button className="modal-btn modal-btn-secondary" onClick={closeModal}>取消</button>
              <button className="modal-btn modal-btn-primary" onClick={savePerm}>{d.editId ? "保存" : "创建"}</button>
            </div>
          </div>
        </div>
      );
    }

    if (t === "resModule") {
      return (
        <div className="modal-overlay open" onClick={closeModal}>
          <div className="modal-box" onClick={(e) => e.stopPropagation()}>
            <div className="modal-title">{d.editId ? "编辑页面模块" : d.parentId ? "新建子页面模块" : "新建页面模块"}</div>
            <div><div className="modal-field">
              <label className="modal-label">名称</label>
              <input className="modal-input" placeholder="请输入模块名称" value={d.name || ""} onChange={(e) => setModal({...d, name: e.target.value})} autoFocus />
            </div><div className="modal-field">
              <label className="modal-label">唯一标识</label>
              <input className="modal-input" placeholder="例如 module:user" value={d.key || ""} onChange={(e) => setModal({...d, key: e.target.value})} />
            </div><div className="modal-field">
              <label className="modal-label">描述</label>
              <input className="modal-input" placeholder="简要描述页面模块功能" value={d.desc || ""} onChange={(e) => setModal({...d, desc: e.target.value})} />
            </div></div>
            <div className="modal-actions">
              <button className="modal-btn modal-btn-secondary" onClick={closeModal}>取消</button>
              <button className="modal-btn modal-btn-primary" onClick={saveResModule}>{d.editId ? "保存" : "创建"}</button>
            </div>
          </div>
        </div>
      );
    }

    if (t === "itemCat") {
      const flatCats = getFlatCatList();
      return (
        <div className="modal-overlay open" onClick={closeModal}>
          <div className="modal-box" onClick={(e) => e.stopPropagation()}>
            <div className="modal-title">{d.editId ? "编辑类别" : "新建类别"}</div>
            <div><div className="modal-field">
              <label className="modal-label">类别名称</label>
              <input className="modal-input" value={d.name || ""} onChange={(e) => setModal({...d, name: e.target.value})} autoFocus />
            </div><div className="modal-field">
              <label className="modal-label">唯一标识</label>
              <input className="modal-input" placeholder="例如：system:params" value={d.key || ""} onChange={(e) => setModal({...d, key: e.target.value})} />
            </div><div className="modal-field">
              <label className="modal-label">描述</label>
              <input className="modal-input" placeholder="可选" value={d.desc || ""} onChange={(e) => setModal({...d, desc: e.target.value})} />
            </div><div className="modal-field">
              <label className="modal-label">父类别</label>
              <MultiSelect
                value={d.parentId ? [d.parentId as string] : []}
                onValueChange={(ids) => setModal({...d, parentId: ids[0] || ""})}
                options={flatCats.filter((fc) => fc.id !== d.editId).map((fc) => ({ value: fc.id, label: fc.name, group: getCatPath(fc.id) }))}
                placeholder="选择父类别…"
              />
            </div></div>
            <div className="modal-actions">
              <button className="modal-btn modal-btn-secondary" onClick={closeModal}>取消</button>
              <button className="modal-btn modal-btn-primary" onClick={saveItemCat}>{d.editId ? "保存" : "创建"}</button>
            </div>
          </div>
        </div>
      );
    }

    if (t === "item") {
      return (
        <div className="modal-overlay open" onClick={closeModal}>
          <div className="modal-box" onClick={(e) => e.stopPropagation()}>
            <div className="modal-title">{d.editId ? "编辑资源细项" : "新建资源细项"}</div>
            <div><div className="modal-field">
              <label className="modal-label">名称</label>
              <input className="modal-input" value={d.name || ""} onChange={(e) => setModal({...d, name: e.target.value})} autoFocus />
            </div><div className="modal-field">
              <label className="modal-label">唯一标识</label>
              <input className="modal-input" placeholder="biz:tax_rate" value={d.key || ""} onChange={(e) => setModal({...d, key: e.target.value})} />
            </div><div className="modal-field">
              <label className="modal-label">所属类别</label>
              <select className="modal-input" value={d.categoryId as string} onChange={(e) => setModal({...d, categoryId: e.target.value})} style={{ appearance: "auto" }}>
                {getFlatCatList().map((fc) => (
                  <option key={fc.id} value={fc.id}>{fc.name}</option>
                ))}
              </select>
            </div><div className="modal-field">
              <label className="modal-label">属性（JSON）</label>
              <textarea className="modal-input" placeholder='{\n  "key": "value"\n}' value={d.attrsJson || ""} onChange={(e) => setModal({...d, attrsJson: e.target.value})}
                style={{ fontFamily: "var(--font-mono,monospace)", fontSize: 12, lineHeight: 1.5, minHeight: 120, resize: "vertical" }} />
            </div><div className="modal-field">
              <label className="modal-label">关联资源细项</label>
              <MultiSelect
                value={(d.relatedItemIds as unknown as string[]) || []}
                onValueChange={(ids) => setModal({...d, relatedItemIds: ids})}
                options={itemOptions}
                exclude={d.editId as string}
                placeholder="搜索并选择关联资源细项…"
              />
            </div></div>
            <div className="modal-actions">
              <button className="modal-btn modal-btn-secondary" onClick={closeModal}>取消</button>
              <button className="modal-btn modal-btn-primary" onClick={saveItem}>{d.editId ? "保存" : "创建"}</button>
            </div>
          </div>
        </div>
      );
    }

    if (t === "org") {
      return (
        <div className="modal-overlay open" onClick={closeModal}>
          <div className="modal-box" onClick={(e) => e.stopPropagation()}>
            <div className="modal-title">{d.editId ? "编辑部门" : "添加子部门"}</div>
            <div><div className="modal-field">
              <label className="modal-label">部门名称</label>
              <input className="modal-input" value={d.name || ""} onChange={(e) => setModal({...d, name: e.target.value})} autoFocus />
            </div><div className="modal-field">
              <label className="modal-label">描述</label>
              <input className="modal-input" value={d.desc || ""} onChange={(e) => setModal({...d, desc: e.target.value})} />
            </div><div className="modal-field">
              <label className="modal-label">排序</label>
              <input className="modal-input" placeholder="数字，越小越靠前" value={d.sort || "0"} onChange={(e) => setModal({...d, sort: e.target.value})} />
            </div><div className="modal-field">
              <label className="modal-label">上级部门</label>
              <select className="modal-input" value={d.parentId as string} onChange={(e) => setModal({...d, parentId: e.target.value})} style={{ appearance: "auto" }}>
                <option value="">（无 — 根节点）</option>
                {orgNodes.filter((o) => o.id !== d.editId).map((o) => (
                  <option key={o.id} value={o.id}>{o.name}</option>
                ))}
              </select>
            </div></div>
            <div className="modal-actions">
              <button className="modal-btn modal-btn-secondary" onClick={closeModal}>取消</button>
              <button className="modal-btn modal-btn-primary" onClick={saveOrg}>{d.editId ? "保存" : "创建"}</button>
            </div>
          </div>
        </div>
      );
    }

    if (t === "assignRole") {
      const userId = d.userId as string;
      const currentRole = d.role as string;
      return (
        <div className="modal-overlay open" onClick={closeModal}>
          <div className="modal-box" onClick={(e) => e.stopPropagation()} style={{ width: 400 }}>
            <div className="modal-title">分配角色</div>
            <div style={{ padding: "12px 0" }}>
              <div style={{ fontSize:13, color:"var(--text-muted)", marginBottom:8 }}>为用户 <strong>{users.find((u) => u.id === userId)?.name}</strong> 选择角色：</div>
              <MultiSelect
                value={[currentRole]}
                onValueChange={(ids) => setModal({...d, role: ids[0] || "viewer"})}
                options={[
                  { value: "admin", label: "管理员", group: "" },
                  { value: "editor", label: "编辑者", group: "" },
                  { value: "viewer", label: "观察者", group: "" },
                ]}
                placeholder="选择角色…"
              />
            </div>
            <div className="modal-actions">
              <button className="modal-btn modal-btn-secondary" onClick={closeModal}>取消</button>
              <button className="modal-btn modal-btn-primary" onClick={() => {
                const role = d.role as string;
                if (role) {
                  setUsers((p) => p.map((u) => u.id === userId ? { ...u, role: role as PMUser["role"] } : u));
                }
                closeModal();
              }}>确认</button>
            </div>
          </div>
        </div>
      );
    }

    if (t === "assignPerms") {
      const roleId = d.roleId as string;
      const roleName = roles.find((r) => r.id === roleId)?.name || "";
      return (
        <div className="modal-overlay open" onClick={closeModal}>
          <div className="modal-box" onClick={(e) => e.stopPropagation()}>
            <div className="modal-title">分配权限</div>
            <div style={{ padding: "12px 0" }}>
              <div style={{ fontSize:13, color:"var(--text-muted)", marginBottom:8 }}>为角色 <strong>{roleName}</strong> 选择权限：</div>
              <div style={{ maxHeight: 280, overflowY: "auto" }}>
                <MultiSelect
                  value={(d.permIds as unknown as string[]) || []}
                  onValueChange={(ids) => setModal({...d, permIds: ids})}
                  options={perms.map((p) => ({ value: p.id, label: p.name, key: p.key }))}
                  placeholder="搜索并选择权限…"
                />
              </div>
            </div>
            <div className="modal-actions">
              <button className="modal-btn modal-btn-secondary" onClick={closeModal}>取消</button>
              <button className="modal-btn modal-btn-primary" onClick={() => {
                const permIds = (d.permIds as unknown as string[]) || [];
                setRoles((p) => p.map((r) => r.id === roleId ? { ...r, permIds } : r));
                closeModal();
              }}>确认</button>
            </div>
          </div>
        </div>
      );
    }

    return null;
  }

  function renderResourceSelector() {
    if (!resSelector) return null;

    function filterTree(nodes: TreeNode[], q: string): TreeNode[] {
      if (!q) return nodes;
      const lower = q.toLowerCase();
      return nodes.reduce<TreeNode[]>((acc, node) => {
        const label = (node.label ?? "").toLowerCase();
        const name = ((node as unknown as { name?: string }).name ?? "").toLowerCase();
        const matches = label.includes(lower) || name.includes(lower);
        const filteredChildren = node.children ? filterTree(node.children, q) : [];
        if (matches) {
          acc.push(node);
        } else if (filteredChildren.length > 0) {
          acc.push({ ...node, children: filteredChildren });
        }
        return acc;
      }, []);
    }

    const filteredModules = filterTree(resModules as unknown as TreeNode[], resSelSearch);
    const filteredItems = filterTree(itemResourceTree, resSelSearch);

    return (
      <div className="modal-overlay open" onClick={() => setResSelector(null)}>
        <div className="modal-box" onClick={(e) => e.stopPropagation()} style={{ width: 520 }}>
          <div className="modal-title">选择关联资源</div>
          <input
            type="text"
            placeholder="搜索资源..."
            value={resSelSearch}
            onChange={(e) => setResSelSearch(e.target.value)}
            style={{ width:"100%", marginBottom:8, padding:"6px 10px", fontSize:13, border:"1px solid var(--border)", borderRadius:4, background:"var(--neu-white)", color:"var(--text)", outline:"none", boxSizing:"border-box" }}
          />
          <div className="pm-subnav" style={{ marginBottom: 12 }}>
            <button className={`pm-subnav-btn${resSelTab === "modules" ? " active" : ""}`} onClick={() => setResSelTab("modules")}>资源目录</button>
            <button className={`pm-subnav-btn${resSelTab === "items" ? " active" : ""}`} onClick={() => setResSelTab("items")}>资源细项</button>
          </div>
          {resSelTab === "modules" ? (
            <div className="tag-tree">
              <TreeView
                data={filteredModules}
                selectedIds={resSelector.moduleIds}
                collapsedIds={resSelModCollapsed}
                onToggle={(id) => setResSelModCollapsed((prev) => { const n = new Set(prev); if (n.has(id)) n.delete(id); else n.add(id); return n; })}
                nodeClassName="tag-item"
                branchClassName="tag-sub"
                renderNode={(node, level, { collapsed, selected }) => {
                  const n = node as unknown as { name: string; children?: unknown[] };
                  const hasKids = node.children && node.children.length > 0;
                  return (
                    <div className="tag-item level-1" style={{ paddingLeft: 12 + level * 16 }}>
                      {hasKids ? (
                        <span className={`chevron${collapsed ? "" : " open"}`}
                          onClick={(e) => { e.stopPropagation(); setResSelModCollapsed((prev) => { const ns = new Set(prev); if (ns.has(node.id)) ns.delete(node.id); else ns.add(node.id); return ns; }); }}>▶</span>
                      ) : <span className="chevron chevron-invisible">▶</span>}
                      <span style={{ display:"inline-flex", alignItems:"center", gap:6, cursor:"pointer", flex:1 }}
                        onClick={() => {
                          const ids = resSelector!.moduleIds;
                          const next = ids.includes(node.id) ? ids.filter((id) => id !== node.id) : [...ids, node.id];
                          setResSelector((prev) => prev ? { ...prev, moduleIds: next } : null);
                        }}>
                        <span style={{ width:16, height:16, borderRadius:3, display:"inline-flex", alignItems:"center", justifyContent:"center", fontSize:11, fontWeight:700, border: selected ? "1px solid #6aa0d6" : "1px solid var(--border)", background: selected ? "#6aa0d6" : "transparent", color: selected ? "#fff" : "transparent", flexShrink:0 }}>{selected ? "✓" : ""}</span>
                        <span>{n.name || node.label}</span>
                      </span>
                    </div>
                  );
                }}
              />
            </div>
          ) : (
            <div className="tag-tree">
              <TreeView
                data={filteredItems}
                selectedIds={resSelector.itemIds}
                collapsedIds={resSelItemCollapsed}
                onToggle={(id) => setResSelItemCollapsed((prev) => { const n = new Set(prev); if (n.has(id)) n.delete(id); else n.add(id); return n; })}
                nodeClassName="tag-item"
                branchClassName="tag-sub"
                renderNode={(node, level, { collapsed, selected }) => {
                  const isItem = !node.children || node.children.length === 0;
                  return (
                    <div className="tag-item level-1" style={{ paddingLeft: 12 + level * 16 }}>
                      {isItem ? (
                        <span className="chevron chevron-invisible">▶</span>
                      ) : (
                        <span className={`chevron${collapsed ? "" : " open"}`}
                          onClick={(e) => { e.stopPropagation(); setResSelItemCollapsed((prev) => { const ns = new Set(prev); if (ns.has(node.id)) ns.delete(node.id); else ns.add(node.id); return ns; }); }}>▶</span>
                      )}
                      <span style={{ display:"inline-flex", alignItems:"center", gap:6, cursor: isItem ? "pointer" : "default", flex:1 }}
                        onClick={() => {
                          if (!isItem) return;
                          const ids = resSelector!.itemIds;
                          const next = ids.includes(node.id) ? ids.filter((id) => id !== node.id) : [...ids, node.id];
                          setResSelector((prev) => prev ? { ...prev, itemIds: next } : null);
                        }}>
                        {isItem ? (
                          <span style={{ width:16, height:16, borderRadius:3, display:"inline-flex", alignItems:"center", justifyContent:"center", fontSize:11, fontWeight:700, border: selected ? "1px solid #6aa0d6" : "1px solid var(--border)", background: selected ? "#6aa0d6" : "transparent", color: selected ? "#fff" : "transparent", flexShrink:0 }}>{selected ? "✓" : ""}</span>
                        ) : <span style={{ width:16, flexShrink:0 }} />}
                        <span>{node.label}</span>
                      </span>
                    </div>
                  );
                }}
              />
            </div>
          )}
          <div style={{ display:"flex", justifyContent:"space-between", alignItems:"center", marginTop:12 }}>
            <span style={{ fontSize:12, color:"var(--text-muted)" }}>已选 {resSelector.moduleIds.length + resSelector.itemIds.length} 项</span>
            <div className="modal-actions" style={{ margin:0 }}>
              <button className="modal-btn modal-btn-secondary" onClick={() => setResSelector(null)}>取消</button>
              <button className="modal-btn modal-btn-primary" onClick={() => {
                setModal((prev) => prev ? { ...prev, resourceModuleIds: resSelector.moduleIds, resourceItemIds: resSelector.itemIds } : prev);
                setResSelector(null);
              }}>确认</button>
            </div>
          </div>
        </div>
      </div>
    );
  }

  function renderModuleTree(list: PMResourceNode[], level: number): React.ReactNode {
    return list.map((r) => {
      const hasKids = r.children && r.children.length > 0;
      const collapsed = resCollapsed.has(r.id);
      return (
        <div key={r.id}>
          <div className="tag-item" onClick={() => { if (hasKids) setResCollapsed((p) => { const n = new Set(p); if (n.has(r.id)) n.delete(r.id); else n.add(r.id); return n; }); }}
            style={{ paddingLeft: 16 + (level - 1) * 20, cursor: hasKids ? "pointer" : "default" }}>
            {hasKids ? <span className={`chevron${collapsed ? "" : " open"}`}>▶</span> : <span style={{ width: 18, display: "inline-block" }} />}
            <span className="tag-name-span"><strong>{r.name}</strong></span>
            {r.key ? <code style={{ fontSize: 11, fontFamily: "var(--font-mono, monospace)", color: "var(--text-muted)", background: "rgba(163,177,198,0.1)", padding: "1px 7px", borderRadius: 4, marginLeft: 6, whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis", maxWidth: 140 }}>{r.key}</code> : null}
            {r.desc ? <span style={{ fontSize: 12, color: "var(--text-muted)", marginLeft: 8 }}>— {r.desc}</span> : null}
            <span className="tag-actions" style={{ marginLeft: "auto" }} onClick={(e) => e.stopPropagation()}>
              <DropdownMenu>
                <DropdownMenuTrigger asChild>
                  <span className="tag-more-btn">⋮</span>
                </DropdownMenuTrigger>
                <DropdownMenuContent align="end" className="neu-dropdown">
                  <DropdownMenuItem onClick={() => openResModal(r.id)}>✎ 编辑</DropdownMenuItem>
                  <DropdownMenuItem onClick={() => openResModal(undefined, r.id)}>+ 新增子节点</DropdownMenuItem>
                  <DropdownMenuItem onClick={() => deleteResModule(r.id)}>✕ 删除</DropdownMenuItem>
                </DropdownMenuContent>
              </DropdownMenu>
            </span>
          </div>
          {hasKids ? (
            <div className={`tag-sub${collapsed ? " collapsed" : ""}`} id={`pmResSub-${r.id}`}>
              {renderModuleTree(r.children!, level + 1)}
            </div>
          ) : null}
        </div>
      );
    });
  }

  function renderItemCatTree(list: PMItemCategory[], level: number): React.ReactNode {
    return list.map((c) => {
      const hasKids = c.children && c.children.length > 0;
      const collapsed = itemCatsCollapsed.has(c.id);
      const sel = selItemCatId === c.id;
      const lvlClass = "level-" + Math.min(level, 3);
      return (
        <div key={c.id}>
          <div className={`tag-item ${lvlClass}${sel ? " pm-cat-sel" : ""}`} onClick={() => setSelItemCatId(c.id)}>
            {hasKids ? (
              <span className={`chevron${collapsed ? "" : " open"}`} onClick={(e) => { e.stopPropagation(); setItemCatsCollapsed((p) => { const n = new Set(p); if (n.has(c.id)) n.delete(c.id); else n.add(c.id); return n; }); }}>▶</span>
            ) : <span className="chevron chevron-invisible">▶</span>}
            <span className="tag-name-span">{c.name}</span>
            {c.key ? <code style={{ fontSize: 11, fontFamily: "var(--font-mono, monospace)", color: "var(--text-muted)", background: "rgba(163,177,198,0.1)", padding: "1px 7px", borderRadius: 4, marginLeft: 6, whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis", maxWidth: 140 }}>{c.key}</code> : null}
            {c.desc ? <span style={{ fontSize: 12, color: "var(--text-muted)", marginLeft: 8, whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis", maxWidth: 160 }}>— {c.desc}</span> : null}
            <span className="tag-actions" style={{ marginLeft: "auto" }} onClick={(e) => e.stopPropagation()}>
              <DropdownMenu>
                <DropdownMenuTrigger asChild>
                  <span className="tag-more-btn">⋮</span>
                </DropdownMenuTrigger>
                <DropdownMenuContent align="end" className="neu-dropdown">
                  <DropdownMenuItem onClick={() => openItemCatModal(undefined, c.id)}>+ 新增子类别</DropdownMenuItem>
                  <DropdownMenuItem onClick={() => openItemCatModal(c.id)}>✎ 编辑</DropdownMenuItem>
                  <DropdownMenuItem onClick={() => deleteItemCat(c.id)}>✕ 删除</DropdownMenuItem>
                </DropdownMenuContent>
              </DropdownMenu>
            </span>
          </div>
          {hasKids ? (
            <div className={`tag-sub${collapsed ? " collapsed" : ""}`} id={`pmItemCatSub-${c.id}`}>
              {renderItemCatTree(c.children!, level + 1)}
            </div>
          ) : null}
        </div>
      );
    });
  }

  return (
    <div className="permission-view">
      <div className="pm-body">
        <div className="pm-sidebar" id="pmSubnav">
          {SIDEBAR_TABS.map((tab) => (
            <button key={tab.id} className={`pm-sidebar-btn${activeTab === tab.id ? " active" : ""}`}
              onClick={() => { setActiveTab(tab.id); setFilter(""); setResFilter(""); }}>
              <span className="pm-sb-icon">{tab.icon}</span>
              {tab.label}
            </button>
          ))}
        </div>
        <div className="pm-main">
          {/* Global header — hidden for resources */}
          {!isRes ? (
            <div className="pm-header">
              <div className="pm-header-actions">
                <div className="toolbar-search">
                  <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                    <circle cx="11" cy="11" r="8" /><line x1="21" y1="21" x2="16.65" y2="16.65" />
                  </svg>
                  <input type="text" placeholder="搜索…" value={filter} onChange={(e) => setFilter(e.target.value)} />
                </div>
                <button className="toolbar-btn toolbar-btn-primary" onClick={handleAdd}>
                  <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                    <line x1="12" y1="5" x2="12" y2="19" /><line x1="5" y1="12" x2="19" y2="12" />
                  </svg>
                  {addBtnLabel}
                </button>
              </div>
            </div>
          ) : null}

          {/* Users */}
          <div id="pmUsers" className={`pm-tab${activeTab === "users" ? " active" : ""}`}>
            {filteredUsers.length === 0 ? (
              <div className="pm-empty"><div className="pm-empty-icon">👤</div><div>没有用户</div></div>
            ) : (
              <div className="pm-table-wrap">
                <table className="pm-table">
                  <thead><tr><th>姓名</th><th>邮箱</th><th>角色</th><th>状态</th><th style={{ width: 80 }}>操作</th></tr></thead>
                  <tbody>
                    {filteredUsers.map((u) => (
                      <tr key={u.id}>
                        <td>{u.name}</td><td>{u.email}</td>
                        <td><span className={`pm-badge ${u.role}`}>{ROLE_LABELS[u.role]}</span></td>
                        <td><span className={`pm-badge ${u.status}`}>{STATUS_LABELS[u.status]}</span></td>
                        <td className="pm-actions">
                          <button className="pm-act-btn" onClick={() => openUserModal(u.id)} title="编辑">✎</button>
                          <button className="pm-act-btn" onClick={() => setModal({ type: "assignRole", userId: u.id, role: u.role })} title="分配角色">◎</button>
                          <button className="pm-act-btn" onClick={() => deleteUser(u.id)} title="删除">✕</button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {/* Roles */}
          <div id="pmRoles" className={`pm-tab${activeTab === "roles" ? " active" : ""}`}>
            {filteredRoles.length === 0 ? (
              <div className="pm-empty"><div className="pm-empty-icon">🔑</div><div>没有角色</div></div>
            ) : (
              <div className="pm-table-wrap">
                <table className="pm-table">
                  <thead><tr><th>角色名称</th><th>标识</th><th>描述</th><th>权限</th><th style={{ width: 80 }}>操作</th></tr></thead>
                  <tbody>
                    {filteredRoles.map((r) => (
                      <tr key={r.id}>
                        <td><strong>{r.name}</strong></td><td><code>{r.key}</code></td><td>{r.desc}</td>
                        <td><div className="pm-perm-list">{r.permIds.map((pid) => { const p = perms.find((x) => x.id === pid); return p ? <span key={pid} className="pm-perm-pill">{p.name}</span> : null; })}</div></td>
                        <td className="pm-actions">
                          <button className="pm-act-btn" onClick={() => openRoleModal(r.id)} title="编辑">✎</button>
                          <button className="pm-act-btn" onClick={() => setModal({ type: "assignPerms", roleId: r.id, permIds: r.permIds })} title="分配权限">◎</button>
                          <button className="pm-act-btn" onClick={() => deleteRole(r.id)} title="删除">✕</button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {/* Perms */}
          <div id="pmPerms" className={`pm-tab${activeTab === "perms" ? " active" : ""}`}>
            {filteredPerms.length === 0 ? (
              <div className="pm-empty"><div className="pm-empty-icon">🔒</div><div>没有权限</div></div>
            ) : (
              <div className="pm-table-wrap">
                <table className="pm-table">
                  <thead><tr><th>权限名称</th><th>标识</th><th>描述</th><th style={{ width: 80 }}>操作</th></tr></thead>
                  <tbody>
                    {filteredPerms.map((p) => (
                      <tr key={p.id}>
                        <td><strong>{p.name}</strong></td><td><code>{p.key}</code></td><td>{p.desc}</td>
                        <td className="pm-actions">
                          <button className="pm-act-btn" onClick={() => openPermModal(p.id)} title="编辑">✎</button>
                          <button className="pm-act-btn" onClick={() => { setResSelTab("modules"); setResSelector({ moduleIds: (p.resourceModuleIds as unknown as string[]) || [], itemIds: (p.resourceItemIds as unknown as string[]) || [] }); setResSelSearch(""); }} title="分配资源">◎</button>
                          <button className="pm-act-btn" onClick={() => deletePerm(p.id)} title="删除">✕</button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {/* Resources */}
          <div id="pmResources" className={`pm-tab${activeTab === "resources" ? " active" : ""}`}>
            <div style={{ display: "flex", alignItems: "center", gap: 12, marginBottom: 16 }}>
              <div className="pm-subnav" style={{ margin: 0, flexShrink: 0 }}>
                <button className={`pm-subnav-btn${resSubTab === "modules" ? " active" : ""}`} data-pm-res="modules" onClick={() => setResSubTab("modules")}>页面模块</button>
                <button className={`pm-subnav-btn${resSubTab === "items" ? " active" : ""}`} data-pm-res="items" onClick={() => { setResSubTab("items"); setSelItemCatId(null); }}>资源细项</button>
              </div>
              <div className="pm-resource-actions" style={{ display: "flex", marginLeft: "auto" }}>
                <div className="toolbar-search">
                  <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                    <circle cx="11" cy="11" r="8" /><line x1="21" y1="21" x2="16.65" y2="16.65" />
                  </svg>
                  <input type="text" placeholder="搜索…" value={resFilter} onChange={(e) => setResFilter(e.target.value)} />
                </div>
                <button className="toolbar-btn toolbar-btn-primary" id="pmResAddBtn"
                  onClick={() => {
                    if (resSubTab === "modules") openResModal();
                    else openItemModal();
                  }}>
                  <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                    <line x1="12" y1="5" x2="12" y2="19" /><line x1="5" y1="12" x2="19" y2="12" />
                  </svg>
                  {resSubTab === "modules" ? "新建页面模块" : "新建资源细项"}
                </button>
              </div>
            </div>
            <div id="pmResModules" className="pm-tab-inner" style={{ display: resSubTab === "modules" ? "flex" : "none" }}>
              {filteredModules.length === 0 ? (
                <div className="pm-empty"><div className="pm-empty-icon">📄</div><div>没有页面模块</div></div>
              ) : (
                renderModuleTree(filteredModules, 1)
              )}
            </div>
            <div id="pmResItems" className="pm-tab-inner" style={{ display: resSubTab === "items" ? "flex" : "none", flexDirection: "row", flex: 1, minHeight: 0 }}>
              <ResizableSidebar minWidth={220} maxWidth={440}>
                <button className="pm-act-btn-sm" onClick={() => openItemCatModal()}
                  style={{ marginBottom: 8, borderRadius: "var(--radius-sm)", width: "auto", padding: "0 12px", height: 32, border: "none", background: "var(--bg)", color: "var(--text)", cursor: "pointer", fontFamily: "inherit", fontSize: 12 }}>
                  + 新建类别
                </button>
                <div className={`tag-item level-1${!selItemCatId ? " pm-cat-sel" : ""}`} onClick={() => setSelItemCatId(null)}>
                  <span className="tag-name-span">📋 全部类别</span>
                  <span style={{ marginLeft: "auto", fontSize: 10, color: "var(--muted)" }}>{items.length}</span>
                </div>
                {renderItemCatTree(itemCats, 1)}
              </ResizableSidebar>
              <div id="pmItemList" style={{ flex: 1, minWidth: 0, overflowY: "auto" }}>
                  {filteredItems.length === 0 ? (
                    <div style={{ color: "var(--text-muted)", padding: 40, textAlign: "center" }}>暂无资源细项</div>
                  ) : (
                    <table className="pm-table">
                      <thead><tr><th>名称</th><th>唯一标识</th><th style={{ width: 260 }}>属性 (JSON)</th><th style={{ width: 90 }}>关联</th><th style={{ width: 80 }}></th></tr></thead>
                      <tbody>
                        {filteredItems.map((it) => (
                          <tr key={it.id}>
                            <td><strong>{it.name}</strong></td>
                            <td style={{ fontSize: 12, fontFamily: "monospace", color: "var(--text-muted)" }}>{it.key || "—"}</td>
                            <td style={{ fontSize: 12, color: "var(--text-muted)" }}>
                              {it.attrs && Object.keys(it.attrs).length > 0 ? (
                                <pre style={{ margin: 0, fontSize: 11, fontFamily: "var(--font-mono,monospace)", color: "var(--text-muted)", whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis", maxWidth: 240, lineHeight: 1.5 }} title={JSON.stringify(it.attrs, null, 2)}>
                                  {JSON.stringify(it.attrs, null, 2)}
                                </pre>
                              ) : <span style={{ color: "var(--text-muted)", fontSize: 11 }}>—</span>}
                            </td>
                            <td style={{ fontSize: 11 }}>
                              {it.relatedItemIds && it.relatedItemIds.length > 0 ? (
                                <span title={it.relatedItemIds.map((rid) => items.find((x) => x.id === rid)?.name || rid).join(", ")} style={{ cursor: "pointer" }}>
                                  <span style={{ display: "inline-flex", alignItems: "center", justifyContent: "center", minWidth: 18, height: 18, padding: "0 5px", borderRadius: 9, fontSize: 10, background: "var(--accent)", color: "var(--accent-fg)" }}>{it.relatedItemIds.length}</span>
                                </span>
                              ) : <span style={{ color: "var(--text-muted)" }}>—</span>}
                            </td>
                            <td>
                              <button className="pm-act-btn-sm" onClick={() => openItemModal(it.id)} title="编辑">✎</button>
                              <span style={{ display: "inline-block", width: 4 }} />
                              <button className="pm-act-btn-sm" onClick={() => deleteItem(it.id)} title="删除">✕</button>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  )}
                </div>
            </div>
          </div>

          {/* Org */}
          <div id="pmOrg" className={`pm-tab${activeTab === "org" ? " active" : ""}`}>
            {orgTreeData.length === 0 ? (
              <div className="pm-empty"><div className="pm-empty-icon">🏢</div><div>还没有组织部门</div></div>
            ) : (
              <div className="tag-tree" style={{ padding: "12px 0" }}>
                <TreeView
                  data={orgTreeData}
                  collapsedIds={orgCollapsed}
                  onToggle={(id) => setOrgCollapsed((prev) => { const n = new Set(prev); if (n.has(id)) n.delete(id); else n.add(id); return n; })}
                  nodeClassName="tag-item"
                  branchClassName="tag-sub"
                  renderNode={(node, level, { collapsed: isTreeCollapsed }) => {
                    const d = node as TreeNode & { desc?: string };
                    const hasKids = node.children && node.children.length > 0;
                    const lvlClass = "level-" + Math.min(level + 1, 3);
                    return (
                      <div className={`tag-item ${lvlClass}`}>
                        {hasKids ? (
                          <span className={`chevron${isTreeCollapsed ? "" : " open"}`}
                            onClick={(e) => { e.stopPropagation(); setOrgCollapsed((prev) => { const n = new Set(prev); if (n.has(node.id)) n.delete(node.id); else n.add(node.id); return n; }); }}>
                            ▶
                          </span>
                        ) : <span className="chevron chevron-invisible">▶</span>}
                        <span className="tag-name-span">{node.label}</span>
                        {d.desc ? <span style={{ fontSize: 12, color: "var(--text-muted)", marginLeft: 8, whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis", maxWidth: 160 }}>— {d.desc}</span> : null}
                        <span className="tag-actions" style={{ marginLeft: "auto" }} onClick={(e) => e.stopPropagation()}>
                          <DropdownMenu>
                            <DropdownMenuTrigger asChild>
                              <span className="tag-more-btn">⋮</span>
                            </DropdownMenuTrigger>
                            <DropdownMenuContent align="end" className="neu-dropdown">
                              <DropdownMenuItem onClick={() => openOrgEdit(node.id)}>✎ 编辑</DropdownMenuItem>
                              <DropdownMenuItem onClick={() => openOrgAddChild(node.id)}>+ 新增子部门</DropdownMenuItem>
                              <DropdownMenuItem onClick={() => deleteOrg(node.id)}>✕ 删除</DropdownMenuItem>
                            </DropdownMenuContent>
                          </DropdownMenu>
                        </span>
                      </div>
                    );
                  }}
                />
              </div>
            )}
          </div>
        </div>
      </div>

      {renderConfirm()}
      {renderModal()}
      {renderResourceSelector()}
    </div>
  );
}
