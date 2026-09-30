import * as React from "react";
import { Plus, Search } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";

export interface AdminToolbarProps {
  title: string;
  description?: string;
  keyword: string;
  onKeywordChange: (keyword: string) => void;
  onSearch?: () => void;
  onCreate: () => void;
  createLabel?: string;
  createAccess?: boolean;
  extra?: React.ReactNode;
}

export function AdminToolbar({
  title,
  description,
  keyword,
  onKeywordChange,
  onSearch,
  onCreate,
  createLabel = "新建",
  createAccess = true,
  extra,
}: AdminToolbarProps) {
  return (
    <div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
      <div>
        <h1 className="text-dp-lg font-semibold">{title}</h1>
        {description && (
          <p className="mt-1 text-dp-md text-muted-foreground">{description}</p>
        )}
      </div>
      <div className="flex items-center gap-2">
        {extra}
        <Input
          startIcon={<Search />}
          placeholder="搜索…"
          value={keyword}
          onChange={(event) => onKeywordChange(event.target.value)}
          onKeyDown={(event) => event.key === "Enter" && onSearch?.()}
        />
        {onSearch && (
          <Button variant="outline" onClick={onSearch}>
            <Search />
            搜索
          </Button>
        )}
        {createAccess && (
          <Button onClick={onCreate}>
            <Plus />
            {createLabel}
          </Button>
        )}
      </div>
    </div>
  );
}
