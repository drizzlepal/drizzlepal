"use client";

import * as React from "react";
import { cn } from "@workspace/ui/lib/utils";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";
import { Plus, Trash2, ArrowRightLeft } from "lucide-react";

// ==================== Props ====================

interface MappingPanelProps {
  title: string;
  mapping?: Record<string, string>;
  onChange: (mapping: Record<string, string>) => void;
  placeholder?: {
    key?: string;
    value?: string;
  };
  className?: string;
}

// ==================== 主组件 ====================

export function MappingPanel({
  title,
  mapping = {},
  onChange,
  placeholder,
  className,
}: MappingPanelProps) {
  const entries = Object.entries(mapping);

  const handleAdd = () => {
    // 找一个不重复的 key
    let newKey = "field";
    let i = 1;
    while (mapping && mapping[`${newKey}${i}`]) i += 1;
    onChange({ ...mapping, [`${newKey}${i}`]: "" });
  };

  const handleKeyChange = (oldKey: string, newKey: string) => {
    if (oldKey === newKey) return;
    const newMapping = { ...mapping };
    const value = newMapping[oldKey] ?? "";
    delete newMapping[oldKey];
    newMapping[newKey] = value;
    onChange(newMapping);
  };

  const handleValueChange = (key: string, value: string) => {
    onChange({ ...mapping, [key]: value });
  };

  const handleDelete = (key: string) => {
    const newMapping = { ...mapping };
    delete newMapping[key];
    onChange(newMapping);
  };

  return (
    <div className={cn("space-y-2", className)}>
      <div className="flex items-center justify-between">
        <label className="flex items-center gap-1.5 text-sm font-medium">
          <ArrowRightLeft className="size-4 text-muted-foreground" />
          {title}
        </label>
        <Button type="button" size="sm" variant="ghost" onClick={handleAdd}>
          <Plus className="size-3.5" />
          添加
        </Button>
      </div>

      {entries.length === 0 ? (
        <div className="rounded border border-dashed p-3 text-center text-xs text-muted-foreground">
          暂无映射配置
        </div>
      ) : (
        <div className="space-y-2">
          {entries.map(([key, value]) => (
            <div key={key} className="flex items-center gap-2">
              <Input
                value={key}
                placeholder={placeholder?.key ?? "目标字段"}
                className="h-8 flex-1 font-mono text-xs"
                onChange={(e) => handleKeyChange(key, e.target.value)}
              />
              <span className="text-xs text-muted-foreground">←</span>
              <Input
                value={value}
                placeholder={placeholder?.value ?? "#{variable}"}
                className="h-8 flex-1 font-mono text-xs"
                onChange={(e) => handleValueChange(key, e.target.value)}
              />
              <Button
                type="button"
                size="icon"
                variant="ghost"
                className="size-7 shrink-0"
                onClick={() => handleDelete(key)}
              >
                <Trash2 className="size-3.5" />
              </Button>
            </div>
          ))}
        </div>
      )}

      <p className="text-xs text-muted-foreground">
        使用 <code className="font-mono">#{'{'}variable{'}'}</code> 语法引用上下文变量
      </p>
    </div>
  );
}

// ==================== 快捷组件 ====================

interface InputMappingPanelProps {
  mapping?: Record<string, string>;
  onChange: (mapping: Record<string, string>) => void;
  className?: string;
}

export function InputMappingPanel({ mapping, onChange, className }: InputMappingPanelProps) {
  return (
    <MappingPanel
      title="输入映射"
      mapping={mapping}
      onChange={onChange}
      placeholder={{
        key: "节点参数",
        value: "#{input.xxx} 或 #{variables.xxx}",
      }}
      className={className}
    />
  );
}

interface OutputMappingPanelProps {
  mapping?: Record<string, string>;
  onChange: (mapping: Record<string, string>) => void;
  className?: string;
}

export function OutputMappingPanel({ mapping, onChange, className }: OutputMappingPanelProps) {
  return (
    <MappingPanel
      title="输出映射"
      mapping={mapping}
      onChange={onChange}
      placeholder={{
        key: "variables.xxx",
        value: "#{steps.NODE.output.field}",
      }}
      className={className}
    />
  );
}
