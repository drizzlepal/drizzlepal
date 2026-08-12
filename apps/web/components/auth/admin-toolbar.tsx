import * as React from "react";
import { Plus, Search } from "lucide-react";
import { Button } from "@workspace/ui/components/button";
import { Input } from "@workspace/ui/components/input";

interface AdminToolbarProps {
  title: string;
  description?: string;
  keyword: string;
  onKeywordChange: (keyword: string) => void;
  onSearch?: () => void;
  onCreate: () => void;
  createLabel?: string;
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
  extra,
}: AdminToolbarProps) {
  return (
    <div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
      <div>
        <h1 className="text-xl font-semibold tracking-[-0.02em]">{title}</h1>
        {description && (
          <p className="mt-1 text-sm text-muted-foreground">{description}</p>
        )}
      </div>
      <div className="flex items-center gap-2">
        {extra}
        <div className="relative">
          <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground" />
          <Input
            className="pl-9"
            placeholder="搜索…"
            value={keyword}
            onChange={(event) => onKeywordChange(event.target.value)}
            onKeyDown={(event) => {
              if (event.key === "Enter") {
                onSearch?.();
              }
            }}
          />
        </div>
        {onSearch ? (
          <Button variant="outline" onClick={onSearch}>
            <Search />
            搜索
          </Button>
        ) : null}
        <Button onClick={onCreate}>
          <Plus />
          {createLabel}
        </Button>
      </div>
    </div>
  );
}
