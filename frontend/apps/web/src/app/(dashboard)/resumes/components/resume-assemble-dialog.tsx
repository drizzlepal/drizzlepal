"use client";

import * as React from "react";
import { toast } from "@workspace/ui/lib/sonner";
import { getErrorMessage } from "@workspace/commons/errors";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Button } from "@workspace/ui/components/button";
import { Badge } from "@workspace/ui/components/badge";
import { EmptyState } from "@workspace/ui/components/empty-state";
import { DialogFooterActions } from "@workspace/business-ui/components/dialog-footer-actions";
import { ArrowDown, ArrowUp, Check, Plus, X } from "lucide-react";
import { PROFICIENCY_LABELS, projectPeriod } from "@workspace/domains-resume/domain";
import { replaceResumeProjects, replaceResumeSkills } from "@/lib/client/apis/resume-api";
import type { Resume, SkillItem, ProjectItem } from "@/lib/client/apis/resume-api";

interface ResumeAssembleDialogProps {
  resume: Resume;
  skills: SkillItem[];
  projects: ProjectItem[];
  onOpenChange: (open: boolean) => void;
  onSaved: () => void;
}

/** 已选条目的排序列表：上移/下移/移除。 */
function OrderedList({
  ids,
  labelOf,
  onMove,
  onRemove,
}: {
  ids: string[];
  labelOf: (id: string) => string;
  onMove: (id: string, direction: -1 | 1) => void;
  onRemove: (id: string) => void;
}) {
  if (ids.length === 0) {
    return (
      <p className="rounded-dp-md border border-dashed p-3 text-dp-sm text-muted-foreground">
        尚未选择，点击左侧条目添加
      </p>
    );
  }
  return (
    <ul className="flex flex-col gap-1">
      {ids.map((id, index) => (
        <li
          key={id}
          className="flex items-center gap-2 rounded-dp-md border border-border/60 px-2 py-1.5"
        >
          <span className="w-5 shrink-0 text-dp-xs text-muted-foreground">{index + 1}</span>
          <span className="min-w-0 flex-1 truncate text-dp-sm">{labelOf(id)}</span>
          <Button
            variant="ghost"
            size="sm"
            className="h-6 w-6 p-0"
            disabled={index === 0}
            onClick={() => onMove(id, -1)}
            aria-label="上移"
          >
            <ArrowUp className="h-3.5 w-3.5" />
          </Button>
          <Button
            variant="ghost"
            size="sm"
            className="h-6 w-6 p-0"
            disabled={index === ids.length - 1}
            onClick={() => onMove(id, 1)}
            aria-label="下移"
          >
            <ArrowDown className="h-3.5 w-3.5" />
          </Button>
          <Button
            variant="ghost"
            size="sm"
            className="h-6 w-6 p-0 text-destructive"
            onClick={() => onRemove(id)}
            aria-label="移除"
          >
            <X className="h-3.5 w-3.5" />
          </Button>
        </li>
      ))}
    </ul>
  );
}

export function ResumeAssembleDialog({
  resume,
  skills,
  projects,
  onOpenChange,
  onSaved,
}: ResumeAssembleDialogProps) {
  const [saving, setSaving] = React.useState(false);
  const [skillIds, setSkillIds] = React.useState<string[]>(resume.skills.map((s) => s.id));
  const [projectIds, setProjectIds] = React.useState<string[]>(resume.projects.map((p) => p.id));

  const skillLabel = React.useCallback(
    (id: string) => skills.find((s) => s.id === id)?.name ?? id,
    [skills],
  );
  const projectLabel = React.useCallback(
    (id: string) => projects.find((p) => p.id === id)?.name ?? id,
    [projects],
  );

  const move = (list: string[], setList: (next: string[]) => void, id: string, direction: -1 | 1) => {
    const index = list.indexOf(id);
    const target = index + direction;
    if (index < 0 || target < 0 || target >= list.length) return;
    const next = [...list];
    const moved = next[index] as string;
    next[index] = next[target] as string;
    next[target] = moved;
    setList(next);
  };

  const toggle = (
    list: string[],
    setList: (next: string[]) => void,
    id: string,
  ) => {
    setList(list.includes(id) ? list.filter((item) => item !== id) : [...list, id]);
  };

  const handleSave = async () => {
    setSaving(true);
    try {
      await Promise.all([
        replaceResumeSkills(resume.id, skillIds),
        replaceResumeProjects(resume.id, projectIds),
      ]);
      toast.success("简历组装已保存");
      onSaved();
    } catch (error) {
      toast.error("保存失败", { description: getErrorMessage(error, "请稍后重试") });
    } finally {
      setSaving(false);
    }
  };

  const renderPicker = <T extends { id: string }>({
    title,
    items,
    selected,
    setSelected,
    renderLabel,
  }: {
    title: string;
    items: T[];
    selected: string[];
    setSelected: (next: string[]) => void;
    renderLabel: (item: T) => React.ReactNode;
  }) => (
    <div className="flex min-w-0 flex-1 flex-col gap-2">
      <div className="flex items-center justify-between">
        <h4 className="text-dp-sm font-medium">
          {title}
          <Badge variant="secondary" className="ml-2">
            {selected.length}/{items.length}
          </Badge>
        </h4>
      </div>
      <div className="flex min-h-0 flex-1 gap-2">
        <ul className="flex max-h-64 min-w-0 flex-1 flex-col gap-1 overflow-y-auto rounded-dp-md border border-border/60 p-1.5">
          {items.length === 0 && (
            <li className="p-2 text-dp-xs text-muted-foreground">暂无可选条目</li>
          )}
          {items.map((item) => {
            const checked = selected.includes(item.id);
            return (
              <li key={item.id}>
                <button
                  type="button"
                  onClick={() => toggle(selected, setSelected, item.id)}
                  className={`flex w-full items-center gap-2 rounded-dp-sm px-2 py-1.5 text-left text-dp-sm transition-colors hover:bg-accent/50 ${
                    checked ? "bg-accent/60" : ""
                  }`}
                >
                  <span
                    className={`flex h-4 w-4 shrink-0 items-center justify-center rounded-[0.25rem] border ${
                      checked ? "border-primary bg-primary text-primary-foreground" : "border-border"
                    }`}
                  >
                    {checked && <Check className="h-3 w-3" />}
                  </span>
                  <span className="min-w-0 flex-1 truncate">{renderLabel(item)}</span>
                </button>
              </li>
            );
          })}
        </ul>
        <div className="flex min-w-0 flex-1 flex-col gap-1.5">
          <OrderedList
            ids={selected}
            labelOf={title === "技能" ? skillLabel : projectLabel}
            onMove={(id, direction) => move(selected, setSelected, id, direction)}
            onRemove={(id) => setSelected(selected.filter((item) => item !== id))}
          />
        </div>
      </div>
    </div>
  );

  return (
    <Dialog open onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-3xl">
        <DialogHeader>
          <DialogTitle>组装简历 · {resume.name}</DialogTitle>
          <DialogDescription>
            勾选要放入简历的技能与项目经验，并调整展示顺序
          </DialogDescription>
        </DialogHeader>

        <div className="flex flex-col gap-4 md:flex-row">
          {renderPicker({
            title: "技能",
            items: skills,
            selected: skillIds,
            setSelected: setSkillIds,
            renderLabel: (item: SkillItem) => (
              <>
                <span className="truncate">{item.name}</span>
                <Badge variant="outline" className="ml-auto shrink-0">
                  {PROFICIENCY_LABELS[item.proficiency] ?? item.proficiency}
                </Badge>
              </>
            ),
          })}
          {renderPicker({
            title: "项目经验",
            items: projects,
            selected: projectIds,
            setSelected: setProjectIds,
            renderLabel: (item: ProjectItem) => (
              <span className="truncate">
                {item.name}
                <span className="ml-1.5 text-dp-xs text-muted-foreground">
                  {projectPeriod(item)}
                </span>
              </span>
            ),
          })}
        </div>

        {skills.length === 0 && projects.length === 0 && (
          <EmptyState
            icon={<Plus className="h-8 w-8" />}
            title="技能与项目经验都还没有"
            description="先到「技能管理」「项目经验」页签创建内容，再回来组装"
          />
        )}

        <DialogFooter>
          <DialogFooterActions
            onCancel={() => onOpenChange(false)}
            onSave={handleSave}
            saving={saving}
            saveLabel="保存组装"
          />
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
