"use client";

import * as React from "react";
import {
  Drawer,
  DrawerClose,
  DrawerContent,
  DrawerDescription,
  DrawerHeader,
  DrawerTitle,
} from "@workspace/ui/components/drawer";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Checkbox } from "@workspace/ui/components/checkbox";
import { Badge } from "@workspace/ui/components/badge";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";
import { DatabaseBackup, Plus, Pencil, Trash2, X } from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";

import type { SettingDef, SettingType } from "@/lib/client/apis/settings-api";
import {
  fetchAllSettings,
  fetchCurrentUserSetting,
  fetchSystemSetting,
  fetchEffectiveSetting,
  updateCurrentUserSetting,
  createSetting,
  updateSetting,
  updateSettingTags,
  deleteSetting,
} from "@/lib/client/apis/settings-api";
import { fetchTagCategoryTree } from "@/lib/client/apis/tag-api";
import type { TagCategoryTreeNode } from "@/lib/client/apis/tag-api";
import { SettingTypeInput } from "@/components/settings/setting-type-input";
import { SystemBackupPanel } from "@/components/settings/system-backup-panel";
import { useHasResource } from "@/components/permission";

const SETTING_TYPES: { value: SettingType; label: string }[] = [
  { value: "STRING", label: "文本" },
  { value: "NUMBER", label: "数字" },
  { value: "BOOLEAN", label: "开关" },
  { value: "COLOR", label: "颜色" },
  { value: "SELECT", label: "选择" },
  { value: "JSON", label: "JSON" },
];

interface SystemSettingsDrawerProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

/**
 * 左侧 rail 的分区：`settings` 为原有的标签分类 + 设置项 CRUD，
 * `backups` 为固定分区「数据备份」（渲染 SystemBackupPanel）。
 */
type SettingsSection = "settings" | "backups";

interface SettingWithValues {
  setting: SettingDef;
  userValue: unknown;
  systemValue: unknown;
  effectiveValue: unknown;
  draftValue: unknown;
}

interface DraftSetting {
  code: string;
  name: string;
  description: string;
  settingType: SettingType;
  options: string;
  placeholder: string;
  required: boolean;
  sort: number;
  tagIds: string[];
}

const emptyDraft: DraftSetting = {
  code: "",
  name: "",
  description: "",
  settingType: "STRING",
  options: "",
  placeholder: "",
  required: false,
  sort: 0,
  tagIds: [],
};

export function SystemSettingsDrawer({
  open,
  onOpenChange,
}: SystemSettingsDrawerProps) {
  const [settings, setSettings] = React.useState<SettingDef[]>([]);
  const [settingValues, setSettingValues] = React.useState<
    Map<string, SettingWithValues>
  >(new Map());
  const [tagTree, setTagTree] = React.useState<TagCategoryTreeNode[]>([]);
  const [loading, setLoading] = React.useState(false);
  const [savingKey, setSavingKey] = React.useState<string | null>(null);
  const [selectedCategoryId, setSelectedCategoryId] = React.useState<
    string | null
  >(null);
  const [searchQuery, setSearchQuery] = React.useState("");
  const [section, setSection] = React.useState<SettingsSection>("settings");

  // 分区入口与面板内的写操作都按动作级资源码门控（export 或 import 任一有权限即可进入）。
  const canExportBackups = useHasResource("button.admin.system-backups.export");
  const canImportBackups = useHasResource("button.admin.system-backups.import");
  const canOpenBackups = canExportBackups || canImportBackups;
  const activeSection: SettingsSection = canOpenBackups ? section : "settings";
  /** 备份分区下不高亮任何分类，避免 rail 上出现两个选中态。 */
  const railSelectedId =
    activeSection === "settings" ? selectedCategoryId : null;

  const [adding, setAdding] = React.useState(false);
  const [addDraft, setAddDraft] = React.useState<DraftSetting>({
    ...emptyDraft,
  });
  const [addingSaving, setAddingSaving] = React.useState(false);

  const [editingId, setEditingId] = React.useState<string | null>(null);
  const [editDraft, setEditDraft] = React.useState<DraftSetting>({
    ...emptyDraft,
  });
  const [editSaving, setEditSaving] = React.useState(false);

  const allTags = React.useMemo(() => flattenTags(tagTree), [tagTree]);

  const loadAll = React.useCallback(async () => {
    setLoading(true);
    try {
      const [allSettings, tree] = await Promise.all([
        fetchAllSettings().catch(() => [] as SettingDef[]),
        fetchTagCategoryTree().catch(() => [] as TagCategoryTreeNode[]),
      ]);
      setSettings(allSettings);
      setTagTree(tree);

      const values = new Map<string, SettingWithValues>();
      await Promise.all(
        allSettings.map(async (s) => {
          const [userVal, sysVal, effVal] = await Promise.all([
            fetchCurrentUserSetting(s.code).catch(() => null),
            fetchSystemSetting(s.code).catch(() => null),
            fetchEffectiveSetting(s.code).catch(() => null),
          ]);
          values.set(s.code, {
            setting: s,
            userValue: userVal?.value ?? null,
            systemValue: sysVal?.value ?? null,
            effectiveValue: effVal?.value ?? null,
            draftValue: effVal?.value ?? userVal?.value ?? sysVal?.value ?? "",
          });
        }),
      );
      setSettingValues(values);
    } catch (error) {
      toast.error("加载设置失败", { description: getErrorMessage(error) });
    } finally {
      setLoading(false);
    }
  }, []);

  React.useEffect(() => {
    if (open) loadAll();
  }, [open, loadAll]);

  const handleDraftChange = React.useCallback(
    (code: string, value: unknown) => {
      setSettingValues((prev) => {
        const next = new Map(prev);
        const entry = next.get(code);
        if (entry) next.set(code, { ...entry, draftValue: value });
        return next;
      });
    },
    [],
  );

  const handleSaveValue = React.useCallback(
    async (code: string) => {
      const entry = settingValues.get(code);
      if (!entry) return;
      setSavingKey(code);
      try {
        await updateCurrentUserSetting(code, entry.draftValue);
        toast.success(`"${entry.setting.name}" 已保存`);
        const [userVal, effVal] = await Promise.all([
          fetchCurrentUserSetting(code).catch(() => null),
          fetchEffectiveSetting(code).catch(() => null),
        ]);
        setSettingValues((prev) => {
          const next = new Map(prev);
          const e = next.get(code);
          if (e)
            next.set(code, {
              ...e,
              userValue: userVal?.value ?? null,
              effectiveValue: effVal?.value ?? null,
            });
          return next;
        });
      } catch (error) {
        toast.error("保存失败", { description: getErrorMessage(error) });
      } finally {
        setSavingKey(null);
      }
    },
    [settingValues],
  );

  const handleAdd = React.useCallback(async () => {
    if (!addDraft.code.trim()) {
      toast.error("编码不能为空");
      return;
    }
    if (!addDraft.name.trim()) {
      toast.error("名称不能为空");
      return;
    }
    setAddingSaving(true);
    try {
      await createSetting({
        code: addDraft.code.trim(),
        name: addDraft.name.trim(),
        description: addDraft.description.trim() || undefined,
        settingType: addDraft.settingType,
        options: addDraft.options.trim() || undefined,
        placeholder: addDraft.placeholder.trim() || undefined,
        required: addDraft.required,
        sort: addDraft.sort,
      });
      toast.success("设置已创建");
      setAdding(false);
      setAddDraft({ ...emptyDraft });
      await loadAll();
    } catch (error) {
      toast.error("创建失败", { description: getErrorMessage(error) });
    } finally {
      setAddingSaving(false);
    }
  }, [addDraft, loadAll]);

  const handleStartEdit = React.useCallback((s: SettingDef) => {
    setEditingId(s.id);
    setEditDraft({
      code: s.code,
      name: s.name,
      description: s.description ?? "",
      settingType: s.settingType,
      options: s.options ?? "",
      placeholder: s.placeholder ?? "",
      required: s.required,
      sort: s.sort,
      tagIds: s.tagIds ?? [],
    });
  }, []);

  const handleSaveEdit = React.useCallback(async () => {
    if (!editingId) return;
    if (!editDraft.name.trim()) {
      toast.error("名称不能为空");
      return;
    }
    setEditSaving(true);
    try {
      await updateSetting(editingId, {
        name: editDraft.name.trim(),
        description: editDraft.description.trim() || null,
        options: editDraft.options.trim() || null,
        placeholder: editDraft.placeholder.trim() || null,
        required: editDraft.required,
        sort: editDraft.sort,
      });
      await updateSettingTags(editingId, editDraft.tagIds);
      toast.success("设置已更新");
      setEditingId(null);
      await loadAll();
    } catch (error) {
      toast.error("更新失败", { description: getErrorMessage(error) });
    } finally {
      setEditSaving(false);
    }
  }, [editingId, editDraft, loadAll]);

  const handleDelete = React.useCallback(
    async (s: SettingDef) => {
      if (!window.confirm(`确定删除设置「${s.name}」？`)) return;
      try {
        await deleteSetting(s.id);
        toast.success("已删除");
        await loadAll();
      } catch (error) {
        toast.error("删除失败", { description: getErrorMessage(error) });
      }
    },
    [loadAll],
  );

  /** 点击「全部」或任一分类时回到设置项分区（离开数据备份分区）。 */
  const selectCategory = React.useCallback((id: string | null) => {
    setSection("settings");
    setSelectedCategoryId(id);
  }, []);

  const filteredSettings = React.useMemo(() => {
    let list = settings;
    if (selectedCategoryId) {
      const ids = flattenCategoryIds(tagTree, selectedCategoryId);
      list = list.filter((s) => s.tagIds.some((tid) => ids.includes(tid)));
    }
    if (searchQuery) {
      const q = searchQuery.toLowerCase();
      list = list.filter(
        (s) =>
          s.name.toLowerCase().includes(q) ||
          s.code.toLowerCase().includes(q) ||
          (s.description ?? "").toLowerCase().includes(q),
      );
    }
    return list;
  }, [settings, tagTree, selectedCategoryId, searchQuery]);

  return (
    <Drawer open={open} onOpenChange={onOpenChange} direction="right">
      <DrawerContent className="w-full max-w-[80rem] p-0">
        <DrawerHeader className="sr-only">
          <DrawerTitle>系统设置</DrawerTitle>
          <DrawerDescription>
            管理设置项定义、配置值和系统数据备份
          </DrawerDescription>
        </DrawerHeader>
        <DrawerClose asChild>
          <Button
            variant="ghost"
            size="icon-sm"
            aria-label="关闭系统设置"
            className="absolute top-3 right-3 z-10"
          >
            <X className="size-4" />
          </Button>
        </DrawerClose>

        {/* 顶部留白让出关闭按钮区域，避免与搜索行/新增按钮重叠 */}
        <div className="flex h-[calc(100dvh-2rem)] min-h-0 pt-12">
          <aside className="hidden w-[14rem] shrink-0 flex-col border-r border-border p-3 lg:flex">
            <p className="mb-2 text-[0.75rem] font-medium text-muted-foreground">
              分类
            </p>
            <button
              onClick={() => selectCategory(null)}
              className={`mb-1 block w-full rounded-md px-2 py-1 text-left text-[0.8125rem] hover:bg-accent ${
                activeSection === "settings" && railSelectedId === null
                  ? "bg-accent font-medium"
                  : ""
              }`}
            >
              全部
            </button>
            {tagTree.map((cat) => (
              <CategoryButton
                key={cat.id}
                node={cat}
                depth={0}
                selectedId={railSelectedId}
                onSelect={selectCategory}
              />
            ))}

            {/* 固定分区：与标签分类并列的入口，选中后主区渲染数据备份面板 */}
            {canOpenBackups && (
              <div className="mt-auto border-t border-border pt-2">
                <p className="mb-1.5 text-[0.75rem] font-medium text-muted-foreground">
                  系统
                </p>
                <button
                  onClick={() => setSection("backups")}
                  aria-current={
                    activeSection === "backups" ? "page" : undefined
                  }
                  className={`flex w-full items-center gap-1.5 rounded-md px-2 py-1 text-left text-[0.8125rem] hover:bg-accent ${
                    activeSection === "backups" ? "bg-accent font-medium" : ""
                  }`}
                >
                  <DatabaseBackup className="size-3.5 shrink-0" />
                  <span className="truncate">数据备份</span>
                </button>
              </div>
            )}
          </aside>

          <main className="flex min-w-0 flex-1 flex-col">
            {activeSection === "backups" ? (
              <SystemBackupPanel />
            ) : (
              <>
                <div className="flex items-center gap-2 border-b border-border px-4 py-2">
                  <Input
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                    placeholder="搜索设置名称或编码…"
                    className="max-w-[20rem]"
                  />
                  <span className="ml-auto text-[0.75rem] text-muted-foreground">
                    {filteredSettings.length} 项设置
                  </span>
                  {!adding && (
                    <Button size="sm" onClick={() => setAdding(true)}>
                      <Plus className="size-3.5" />
                      新增
                    </Button>
                  )}
                </div>

                <div className="flex-1 overflow-auto">
                  {loading ? (
                    <div className="flex items-center justify-center py-16 text-muted-foreground">
                      加载中…
                    </div>
                  ) : (
                    <div className="divide-y divide-border">
                      {adding && (
                        <InlineAddForm
                          draft={addDraft}
                          onChange={setAddDraft}
                          onSave={handleAdd}
                          onCancel={() => {
                            setAdding(false);
                            setAddDraft({ ...emptyDraft });
                          }}
                          saving={addingSaving}
                          allTags={allTags}
                        />
                      )}
                      {filteredSettings.length === 0 && !adding ? (
                        <div className="flex items-center justify-center py-16 text-muted-foreground">
                          暂无设置
                        </div>
                      ) : (
                        filteredSettings.map((s) => {
                          const sv = settingValues.get(s.code);
                          const isEditing = editingId === s.id;
                          return isEditing ? (
                            <InlineEditForm
                              key={s.id}
                              draft={editDraft}
                              onChange={setEditDraft}
                              onSave={handleSaveEdit}
                              onCancel={() => setEditingId(null)}
                              saving={editSaving}
                              allTags={allTags}
                            />
                          ) : (
                            <SettingRow
                              key={s.code}
                              setting={s}
                              entry={sv}
                              onDraftChange={handleDraftChange}
                              onSave={handleSaveValue}
                              saving={savingKey === s.code}
                              onEdit={() => handleStartEdit(s)}
                              onDelete={() => handleDelete(s)}
                            />
                          );
                        })
                      )}
                    </div>
                  )}
                </div>
              </>
            )}
          </main>
        </div>
      </DrawerContent>
    </Drawer>
  );
}

function InlineAddForm({
  draft,
  onChange,
  onSave,
  onCancel,
  saving,
  allTags,
}: {
  draft: DraftSetting;
  onChange: (d: DraftSetting) => void;
  onSave: () => void;
  onCancel: () => void;
  saving: boolean;
  allTags: { id: string; name: string }[];
}) {
  return (
    <div className="bg-muted/50 px-4 py-3">
      <p className="mb-2 text-[0.8125rem] font-medium">新增设置项</p>
      <SettingFormFields draft={draft} onChange={onChange} allTags={allTags} />
      <div className="mt-2 flex items-center gap-2">
        <Button size="sm" onClick={onSave} disabled={saving}>
          {saving ? "…" : "创建"}
        </Button>
        <Button
          size="sm"
          variant="outline"
          onClick={onCancel}
          disabled={saving}
        >
          取消
        </Button>
      </div>
    </div>
  );
}

function InlineEditForm({
  draft,
  onChange,
  onSave,
  onCancel,
  saving,
  allTags,
}: {
  draft: DraftSetting;
  onChange: (d: DraftSetting) => void;
  onSave: () => void;
  onCancel: () => void;
  saving: boolean;
  allTags: { id: string; name: string }[];
}) {
  return (
    <div className="bg-muted/50 px-4 py-3">
      <p className="mb-2 text-[0.8125rem] font-medium">编辑设置项</p>
      <SettingFormFields
        draft={draft}
        onChange={onChange}
        allTags={allTags}
        codeDisabled
      />
      <div className="mt-2 flex items-center gap-2">
        <Button size="sm" onClick={onSave} disabled={saving}>
          {saving ? "…" : "保存"}
        </Button>
        <Button
          size="sm"
          variant="outline"
          onClick={onCancel}
          disabled={saving}
        >
          取消
        </Button>
      </div>
    </div>
  );
}

function SettingFormFields({
  draft,
  onChange,
  allTags,
  codeDisabled,
}: {
  draft: DraftSetting;
  onChange: (d: DraftSetting) => void;
  allTags: { id: string; name: string }[];
  codeDisabled?: boolean;
}) {
  const update = (patch: Partial<DraftSetting>) =>
    onChange({ ...draft, ...patch });

  return (
    <div className="grid grid-cols-2 gap-x-4 gap-y-2 text-[0.8125rem]">
      <div className="flex items-center gap-2">
        <label className="w-[4rem] shrink-0 text-right text-muted-foreground">
          编码
        </label>
        <Input
          value={draft.code}
          onChange={(e) => update({ code: e.target.value })}
          placeholder="如 dashboard.layout"
          disabled={codeDisabled}
          className="h-8"
        />
      </div>
      <div className="flex items-center gap-2">
        <label className="w-[4rem] shrink-0 text-right text-muted-foreground">
          名称
        </label>
        <Input
          value={draft.name}
          onChange={(e) => update({ name: e.target.value })}
          placeholder="如 仪表盘布局"
          className="h-8"
        />
      </div>
      <div className="col-span-2 flex items-center gap-2">
        <label className="w-[4rem] shrink-0 text-right text-muted-foreground">
          描述
        </label>
        <Input
          value={draft.description}
          onChange={(e) => update({ description: e.target.value })}
          placeholder="可选"
          className="h-8"
        />
      </div>
      <div className="flex items-center gap-2">
        <label className="w-[4rem] shrink-0 text-right text-muted-foreground">
          类型
        </label>
        <Select
          value={draft.settingType}
          onValueChange={(v) => update({ settingType: v as SettingType })}
        >
          <SelectTrigger className="h-8">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            {SETTING_TYPES.map((t) => (
              <SelectItem key={t.value} value={t.value}>
                {t.label}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
      </div>
      <div className="flex items-center gap-2">
        <label className="w-[4rem] shrink-0 text-right text-muted-foreground">
          占位符
        </label>
        <Input
          value={draft.placeholder}
          onChange={(e) => update({ placeholder: e.target.value })}
          placeholder="输入提示"
          className="h-8"
        />
      </div>
      {draft.settingType === "SELECT" && (
        <div className="col-span-2 flex items-center gap-2">
          <label className="w-[4rem] shrink-0 text-right text-muted-foreground">
            选项
          </label>
          <Input
            value={draft.options}
            onChange={(e) => update({ options: e.target.value })}
            placeholder='["选项1","选项2"]'
            className="h-8"
          />
        </div>
      )}
      <div className="flex items-center gap-2">
        <label className="w-[4rem] shrink-0 text-right text-muted-foreground">
          排序
        </label>
        <Input
          type="number"
          value={draft.sort}
          onChange={(e) => update({ sort: Number(e.target.value) })}
          className="h-8"
        />
      </div>
      <div className="flex items-center gap-2">
        <label className="w-[4rem] shrink-0 text-right text-muted-foreground">
          必填
        </label>
        <Checkbox
          checked={draft.required}
          onCheckedChange={(v) => update({ required: v === true })}
        />
      </div>
      {allTags.length > 0 && (
        <div className="col-span-2 flex items-start gap-2">
          <label className="w-[4rem] shrink-0 pt-1 text-right text-muted-foreground">
            标签
          </label>
          <div className="flex flex-wrap gap-1">
            {allTags.map((tag) => (
              <button
                key={tag.id}
                type="button"
                onClick={() => {
                  const next = draft.tagIds.includes(tag.id)
                    ? draft.tagIds.filter((id) => id !== tag.id)
                    : [...draft.tagIds, tag.id];
                  update({ tagIds: next });
                }}
                className={`rounded border px-1.5 py-0.5 text-[0.6875rem] transition-colors ${
                  draft.tagIds.includes(tag.id)
                    ? "border-primary bg-primary text-primary-foreground"
                    : "border-border bg-transparent text-muted-foreground hover:bg-accent"
                }`}
              >
                {tag.name}
              </button>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}

function SettingRow({
  setting,
  entry,
  onDraftChange,
  onSave,
  saving,
  onEdit,
  onDelete,
}: {
  setting: SettingDef;
  entry?: SettingWithValues;
  onDraftChange: (code: string, value: unknown) => void;
  onSave: (code: string) => void;
  saving: boolean;
  onEdit: () => void;
  onDelete: () => void;
}) {
  const draftValue = entry?.draftValue ?? "";
  const hasUserOverride = entry?.userValue != null;

  return (
    <div className="flex items-start gap-3 px-4 py-3">
      <div className="min-w-0 flex-1">
        <div className="mb-1 flex items-center gap-2">
          <span className="text-[0.8125rem] font-medium">{setting.name}</span>
          {setting.required && (
            <span className="text-[0.625rem] text-destructive">*</span>
          )}
          <Badge variant="outline" className="text-[0.625rem]">
            {setting.settingType}
          </Badge>
          {hasUserOverride && (
            <Badge variant="secondary" className="text-[0.625rem]">
              已覆盖
            </Badge>
          )}
          <span className="ml-auto text-[0.625rem] text-muted-foreground font-mono">
            {setting.code}
          </span>
        </div>
        {setting.description && (
          <p className="mb-1.5 text-[0.75rem] text-muted-foreground">
            {setting.description}
          </p>
        )}
        <div
          className={
            setting.settingType === "JSON" ? undefined : "max-w-[24rem]"
          }
        >
          <SettingTypeInput
            settingType={setting.settingType}
            value={draftValue}
            onChange={(v) => onDraftChange(setting.code, v)}
            options={setting.options}
            placeholder={setting.placeholder}
          />
        </div>
      </div>

      <div className="flex shrink-0 items-center gap-1 pt-1">
        <Button
          variant="ghost"
          size="sm"
          onClick={onEdit}
          className="h-7 px-1.5"
        >
          <Pencil className="size-3" />
        </Button>
        <Button
          variant="ghost"
          size="sm"
          onClick={onDelete}
          className="h-7 px-1.5 text-destructive hover:text-destructive"
        >
          <Trash2 className="size-3" />
        </Button>
        <Button
          size="sm"
          onClick={() => onSave(setting.code)}
          disabled={saving}
          className="h-7"
        >
          {saving ? "…" : "保存"}
        </Button>
      </div>
    </div>
  );
}

function CategoryButton({
  node,
  depth,
  selectedId,
  onSelect,
}: {
  node: TagCategoryTreeNode;
  depth: number;
  selectedId: string | null;
  onSelect: (id: string | null) => void;
}) {
  const [expanded, setExpanded] = React.useState(true);
  const hasChildren = node.children.length > 0;

  return (
    <div>
      <button
        onClick={() => onSelect(node.id)}
        className={`mb-0.5 flex w-full items-center gap-1 rounded-md px-2 py-1 text-left text-[0.8125rem] hover:bg-accent ${
          selectedId === node.id ? "bg-accent font-medium" : ""
        }`}
        style={{ paddingLeft: `${0.5 + depth * 0.75}rem` }}
      >
        {hasChildren && (
          <span
            onClick={(e) => {
              e.stopPropagation();
              setExpanded(!expanded);
            }}
            className="mr-0.5 inline-block w-3 shrink-0 cursor-pointer text-center text-[0.625rem] text-muted-foreground"
          >
            {expanded ? "▼" : "▶"}
          </span>
        )}
        {!hasChildren && <span className="mr-0.5 inline-block w-3 shrink-0" />}
        <span className="truncate">{node.name}</span>
      </button>
      {expanded &&
        node.children.map((child) => (
          <CategoryButton
            key={child.id}
            node={child}
            depth={depth + 1}
            selectedId={selectedId}
            onSelect={onSelect}
          />
        ))}
    </div>
  );
}

function flattenTags(
  nodes: TagCategoryTreeNode[],
): { id: string; name: string }[] {
  const result: { id: string; name: string }[] = [];
  for (const n of nodes) {
    result.push({ id: n.id, name: n.name });
    if (n.children) result.push(...flattenTags(n.children));
  }
  return result;
}

function findCategoryNode(
  nodes: TagCategoryTreeNode[],
  id: string,
): TagCategoryTreeNode | null {
  for (const n of nodes) {
    if (n.id === id) return n;
    const found = findCategoryNode(n.children, id);
    if (found) return found;
  }
  return null;
}

function flattenCategoryIds(
  nodes: TagCategoryTreeNode[],
  parentId: string,
): string[] {
  const ids: string[] = [parentId];
  const node = findCategoryNode(nodes, parentId);
  if (node) {
    for (const child of node.children) {
      ids.push(...flattenCategoryIds(nodes, child.id));
    }
  }
  return ids;
}
