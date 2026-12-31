"use client";

import * as React from "react";
import { Checkbox } from "@workspace/ui/components/checkbox";
import { Input } from "@workspace/ui/components/input";
import { JsonEditor } from "@workspace/ui/components/json-editor";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@workspace/ui/components/select";

import type { SettingType } from "@workspace/domains-auth/infrastructure";

interface SettingTypeInputProps {
  settingType: SettingType;
  value: unknown;
  onChange: (value: unknown) => void;
  options?: string | null;
  placeholder?: string | null;
  disabled?: boolean;
}

function parseOptions(
  optionsStr: string | null | undefined,
): { label: string; value: string }[] {
  if (!optionsStr) return [];
  try {
    const parsed = JSON.parse(optionsStr);
    if (Array.isArray(parsed)) {
      return parsed.map((item) => {
        if (typeof item === "string") return { label: item, value: item };
        if (
          item &&
          typeof item === "object" &&
          "label" in item &&
          "value" in item
        ) {
          return { label: String(item.label), value: String(item.value) };
        }
        return { label: String(item), value: String(item) };
      });
    }
  } catch {
    // fallback: comma-separated
    return optionsStr
      .split(",")
      .map((s) => s.trim())
      .filter(Boolean)
      .map((s) => ({ label: s, value: s }));
  }
  return [];
}

export function SettingTypeInput({
  settingType,
  value,
  onChange,
  options,
  placeholder,
  disabled,
}: SettingTypeInputProps) {
  switch (settingType) {
    case "BOOLEAN":
      return (
        <Checkbox
          checked={Boolean(value)}
          onCheckedChange={onChange}
          disabled={disabled}
        />
      );

    case "SELECT": {
      const items = parseOptions(options);
      return (
        <Select
          value={typeof value === "string" ? value : ""}
          onValueChange={onChange}
          disabled={disabled}
        >
          <SelectTrigger className="w-full">
            <SelectValue placeholder={placeholder || "请选择"} />
          </SelectTrigger>
          <SelectContent>
            {items.map((item) => (
              <SelectItem key={item.value} value={item.value}>
                {item.label}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
      );
    }

    case "COLOR":
      return (
        <div className="flex items-center gap-2">
          <input
            type="color"
            value={typeof value === "string" ? value : "#000000"}
            onChange={(e) => onChange(e.target.value)}
            disabled={disabled}
            className="h-8 w-8 cursor-pointer rounded border border-border"
          />
          <Input
            value={typeof value === "string" ? value : ""}
            onChange={(e) => onChange(e.target.value)}
            placeholder={placeholder || "#000000"}
            disabled={disabled}
          />
        </div>
      );

    case "NUMBER":
      return (
        <Input
          type="number"
          value={
            typeof value === "number"
              ? value
              : typeof value === "string"
                ? value
                : ""
          }
          onChange={(e) => {
            const num = Number(e.target.value);
            onChange(Number.isNaN(num) ? e.target.value : num);
          }}
          placeholder={placeholder || "0"}
          disabled={disabled}
        />
      );

    case "JSON":
      return (
        <JsonEditor
          value={
            typeof value === "string"
              ? value
              : value != null
                ? JSON.stringify(value, null, 2)
                : ""
          }
          onChange={onChange}
          placeholder={placeholder || "{}"}
          readOnly={disabled}
          minHeight="14rem"
        />
      );

    case "STRING":
    default:
      return (
        <Input
          value={typeof value === "string" ? value : ""}
          onChange={(e) => onChange(e.target.value)}
          placeholder={placeholder || ""}
          disabled={disabled}
        />
      );
  }
}
