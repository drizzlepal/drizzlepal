"use client";

import { useState, useEffect } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@workspace/ui/components/card";
import { Button } from "@workspace/ui/components/button";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from "@workspace/ui/components/popover";
import { Checkbox } from "@workspace/ui/components/checkbox";
import { Calendar, Tags } from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import { fetchTagCategories, fetchTags, type Tag } from "@/lib/tag-api";
import {
  getScheduleSettings,
  updateScheduleSettings,
  type ScheduleSettings,
} from "@/lib/settings-api";
import type { TagCategory } from "@/lib/models";

const settingsNavItems = [
  { id: "schedule", label: "日程管理", icon: Calendar, href: "/settings" },
  { id: "tags", label: "标签管理", icon: Tags, href: "/settings/tags" },
];

export default function SettingsPage() {
  const countSelected = (values?: string[]) => values?.length ?? 0;
  const pathname = usePathname();
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [statusTags, setStatusTags] = useState<Tag[]>([]);
  const [priorityTags, setPriorityTags] = useState<Tag[]>([]);
  const [categories, setCategories] = useState<TagCategory[]>([]);
  const [, setTags] = useState<Tag[]>([]);
  const [settings, setSettings] = useState<ScheduleSettings>({
    defaultStatusTagId: "",
    defaultPriorityTagId: "",
    finalStatusTagIds: [],
    allowedTagCategoryIds: [],
  });
  const [finalStatusOpen, setFinalStatusOpen] = useState(false);
  const [categoryOpen, setCategoryOpen] = useState(false);

  useEffect(() => {
    Promise.all([
      fetchTagCategories({ pageSize: 100 }),
      fetchTags({ pageSize: 500 }),
      getScheduleSettings(),
    ])
      .then(([catRes, tagRes, settingsRes]) => {
        const tagsData = (tagRes.data || []) as Tag[];
        setTags(tagsData);

        const allCategories = (catRes.data as TagCategory[] | undefined) || [];
        setCategories(allCategories);

        const statusCategory = allCategories.find((c) => c.slug === "日程状态");
        if (statusCategory) {
          setStatusTags(tagsData.filter((t) => t.categoryId === statusCategory.id));
        }

        const priorityCategory = allCategories.find((c) => c.slug === "日程优先级");
        if (priorityCategory) {
          setPriorityTags(tagsData.filter((t) => t.categoryId === priorityCategory.id));
        }

        setSettings({
          defaultStatusTagId: settingsRes.defaultStatusTagId || "",
          defaultPriorityTagId: settingsRes.defaultPriorityTagId || "",
          finalStatusTagIds: settingsRes.finalStatusTagIds || [],
          allowedTagCategoryIds: settingsRes.allowedTagCategoryIds || [],
        });
      })
      .catch(console.error)
      .finally(() => setLoading(false));
  }, []);

  const handleSave = async () => {
    if (!settings.finalStatusTagIds?.length) {
      toast.error("请至少选择一个最终状态");
      return;
    }
    setSaving(true);
    try {
      await updateScheduleSettings({
        defaultStatusTagId: settings.defaultStatusTagId || undefined,
        defaultPriorityTagId: settings.defaultPriorityTagId || undefined,
        finalStatusTagIds: settings.finalStatusTagIds || undefined,
        allowedTagCategoryIds: settings.allowedTagCategoryIds || undefined,
      });
      toast.success("设置已保存");
    } catch (error) {
      console.error("Failed to save settings:", error);
      toast.error("保存失败，请重试");
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return (
      <div className="container mx-auto">
        <div className="flex items-center justify-center h-64">
          <p className="text-muted-foreground">加载中...</p>
        </div>
      </div>
    );
  }

  return (
    <div className="container mx-auto">
      <div className="mb-6">
        <h1 className="text-2xl font-semibold">系统设置</h1>
        <p className="text-muted-foreground">管理系统各项设置</p>
      </div>

      <div className="flex flex-col md:flex-row gap-6">
        <aside className="w-full md:w-56 shrink-0">
          <nav className="flex flex-row md:flex-col gap-1">
            {settingsNavItems.map((item) => {
              const isActive = pathname === item.href;
              return (
                <Link
                  key={item.id}
                  href={item.href}
                  className={`flex items-center gap-2 px-3 py-2 rounded-md text-sm transition-colors ${
                    isActive
                      ? "bg-primary text-primary-foreground"
                      : "text-muted-foreground hover:bg-muted hover:text-foreground"
                  }`}
                >
                  <item.icon className="size-4" />
                  {item.label}
                </Link>
              );
            })}
          </nav>
        </aside>

        <div className="flex-1">
          <Card>
            <CardHeader>
              <CardTitle>日程管理设置</CardTitle>
              <CardDescription>配置日程管理的默认选项</CardDescription>
            </CardHeader>
            <CardContent className="space-y-6">
              <div className="grid gap-6 md:grid-cols-2">
                <div className="space-y-2">
                  <label className="text-sm font-medium">默认日程状态</label>
                  <Select
                    value={settings.defaultStatusTagId || "none"}
                    onValueChange={(value) =>
                      setSettings((prev) => ({
                        ...prev,
                        defaultStatusTagId: value === "none" ? "" : value,
                      }))
                    }
                  >
                    <SelectTrigger className="w-full">
                      <SelectValue placeholder="选择默认状态" />
                    </SelectTrigger>
                    <SelectContent>
                      <SelectItem value="none">不设置</SelectItem>
                      {statusTags.map((tag) => (
                        <SelectItem key={tag.id} value={tag.id}>
                          <div className="flex items-center gap-2">
                            <div
                              className="w-3 h-3 rounded-full"
                              style={{ backgroundColor: tag.color || "#888" }}
                            />
                            {tag.name}
                          </div>
                        </SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                  <p className="text-xs text-muted-foreground">
                    新建日程时的默认状态
                  </p>
                </div>

                <div className="space-y-2">
                  <label className="text-sm font-medium">默认日程优先级</label>
                  <Select
                    value={settings.defaultPriorityTagId || "none"}
                    onValueChange={(value) =>
                      setSettings((prev) => ({
                        ...prev,
                        defaultPriorityTagId: value === "none" ? "" : value,
                      }))
                    }
                  >
                    <SelectTrigger className="w-full">
                      <SelectValue placeholder="选择默认优先级" />
                    </SelectTrigger>
                    <SelectContent>
                      <SelectItem value="none">不设置</SelectItem>
                      {priorityTags.map((tag) => (
                        <SelectItem key={tag.id} value={tag.id}>
                          <div className="flex items-center gap-2">
                            <div
                              className="w-3 h-3 rounded-full"
                              style={{ backgroundColor: tag.color || "#888" }}
                            />
                            {tag.name}
                          </div>
                        </SelectItem>
                      ))}
                    </SelectContent>
                  </Select>
                  <p className="text-xs text-muted-foreground">
                    新建日程时的默认优先级
                  </p>
                </div>

                <div className="space-y-2">
                  <label className="text-sm font-medium">日程最终状态</label>
                <Popover open={finalStatusOpen} onOpenChange={setFinalStatusOpen}>
                  <PopoverTrigger asChild>
                    <Button
                       variant="outline"
                       className="w-full justify-between font-normal"
                     >
                      {countSelected(settings.finalStatusTagIds) > 0
                        ? `${countSelected(settings.finalStatusTagIds)} 个已选择`
                        : "选择最终状态"}
                    </Button>
                  </PopoverTrigger>
                  <PopoverContent className="p-2" align="start">
                    <div className="space-y-1 max-h-60 overflow-auto">
                      {statusTags.map((tag) => {
                        const selectedIds = settings.finalStatusTagIds ?? [];
                        const isSelected = selectedIds.includes(tag.id);
                        return (
                          <div
                            key={tag.id}
                            className="flex items-center gap-2 px-2 py-1.5 rounded-md cursor-pointer hover:bg-accent/50"
                          >
                            <Checkbox
                              checked={isSelected}
                              onCheckedChange={() => {
                                const newSelected = isSelected
                                  ? selectedIds.filter((id) => id !== tag.id)
                                  : [...selectedIds, tag.id];
                                setSettings((prev) => ({
                                  ...prev,
                                  finalStatusTagIds: newSelected,
                                }));
                              }}
                              onClick={(e) => e.stopPropagation()}
                            />
                            <div
                              className="w-3 h-3 rounded-full"
                              style={{ backgroundColor: tag.color || "#888" }}
                            />
                            <span className="text-sm">{tag.name}</span>
                          </div>
                        );
                      })}
                    </div>
                    {statusTags.length === 0 && (
                      <p className="text-sm text-muted-foreground p-2">暂无状态标签</p>
                    )}
                  </PopoverContent>
                </Popover>
                <p className="text-xs text-muted-foreground">
                  设置为最终状态后，明细状态为最终状态时不更新所属日程
                </p>
              </div>

                <div className="space-y-2">
                  <label className="text-sm font-medium">可用标签分类</label>
                  <Popover open={categoryOpen} onOpenChange={setCategoryOpen}>
                    <PopoverTrigger asChild>
                      <Button
                        variant="outline"
                        className="w-full justify-between font-normal"
                      >
                        {countSelected(settings.allowedTagCategoryIds) > 0
                          ? `${countSelected(settings.allowedTagCategoryIds)} 个已选择`
                          : "选择可用分类"}
                      </Button>
                    </PopoverTrigger>
                    <PopoverContent className="p-2" align="start">
                      <div className="space-y-1 max-h-60 overflow-auto">
                        {categories.map((category) => {
                          const selectedIds = settings.allowedTagCategoryIds ?? [];
                          const isSelected = selectedIds.includes(category.id);
                          return (
                            <div
                              key={category.id}
                              className="flex items-center gap-2 px-2 py-1.5 rounded-md cursor-pointer hover:bg-accent/50"
                            >
                              <Checkbox
                                checked={isSelected}
                                onCheckedChange={() => {
                                  const newSelected = isSelected
                                    ? selectedIds.filter((id) => id !== category.id)
                                    : [...selectedIds, category.id];
                                  setSettings((prev) => ({
                                    ...prev,
                                    allowedTagCategoryIds: newSelected,
                                  }));
                                }}
                                onClick={(e) => e.stopPropagation()}
                              />
                              <div
                                className="w-3 h-3 rounded-full"
                                style={{ backgroundColor: category.color || "#888" }}
                              />
                              <span className="text-sm">{category.name}</span>
                            </div>
                          );
                        })}
                      </div>
                      {categories.length === 0 && (
                        <p className="text-sm text-muted-foreground p-2">暂无分类</p>
                      )}
                    </PopoverContent>
                  </Popover>
                  <p className="text-xs text-muted-foreground">
                    选择后，日程管理中只能使用这些分类下的标签
                  </p>
                </div>
              </div>

              <div className="flex justify-end">
                <Button onClick={handleSave} disabled={saving}>
                  {saving ? "保存中..." : "保存设置"}
                </Button>
              </div>
            </CardContent>
          </Card>
        </div>
      </div>
    </div>
  );
}
