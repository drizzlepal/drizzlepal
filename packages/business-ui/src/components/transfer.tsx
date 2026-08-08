"use client";

import * as React from "react";
import { Checkbox } from "@workspace/ui/components/checkbox";
import { Input } from "@workspace/ui/components/input";
import { Button } from "@workspace/ui/components/button";
import { cn } from "@workspace/ui/lib/utils";
import { ChevronLeft, ChevronRight, Search } from "lucide-react";

export interface TransferItem {
  id: string;
  name: string;
}

export interface TransferProps {
  items: TransferItem[];
  selectedValues: string[];
  onChange: (values: string[]) => void;
  placeholder?: string;
  className?: string;
}

export function Transfer({
  items,
  selectedValues,
  onChange,
  placeholder = "搜索...",
  className,
}: TransferProps) {
  const [sourceSearch, setSourceSearch] = React.useState("");
  const [targetSearch, setTargetSearch] = React.useState("");

  // Split items into source (unselected) and target (selected)
  const sourceItems = React.useMemo(() => {
    return items.filter(
      (item) =>
        !selectedValues.includes(item.id) &&
        item.name.toLowerCase().includes(sourceSearch.toLowerCase()),
    );
  }, [items, selectedValues, sourceSearch]);

  const targetItems = React.useMemo(() => {
    return items
      .filter((item) => selectedValues.includes(item.id))
      .filter((item) =>
        item.name.toLowerCase().includes(targetSearch.toLowerCase()),
      );
  }, [items, selectedValues, targetSearch]);

  const handleSelect = (id: string) => {
    onChange([...selectedValues, id]);
  };

  const handleRemove = (id: string) => {
    onChange(selectedValues.filter((v) => v !== id));
  };

  const handleSelectAll = () => {
    const unselected = items
      .filter((item) => !selectedValues.includes(item.id))
      .map((item) => item.id);
    onChange([...selectedValues, ...unselected]);
  };

  const handleRemoveAll = () => {
    onChange([]);
  };

  return (
    <div className={cn("flex gap-4", className)}>
      {/* Source Panel */}
      <div className="flex-1 space-y-2">
        <div className="relative">
          <Search className="absolute left-2 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
          <Input
            placeholder={placeholder}
            value={sourceSearch}
            onChange={(e) => setSourceSearch(e.target.value)}
            className="pl-8"
          />
        </div>
        <div className="border rounded-md max-h-60 overflow-y-auto">
          {sourceItems.length === 0 ? (
            <div className="p-4 text-sm text-muted-foreground text-center">
              暂无数据
            </div>
          ) : (
            <div className="p-2 space-y-1">
              {sourceItems.map((item) => (
                <div
                  key={item.id}
                  className="flex items-center gap-2 px-2 py-1.5 rounded hover:bg-accent cursor-pointer"
                  onClick={() => handleSelect(item.id)}
                >
                  <Checkbox
                    checked={selectedValues.includes(item.id)}
                    onCheckedChange={() => handleSelect(item.id)}
                    onClick={(e) => e.stopPropagation()}
                  />
                  <span className="text-sm truncate">{item.name}</span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* Transfer Buttons */}
      <div className="flex flex-col justify-center gap-2">
        <Button
          variant="outline"
          size="sm"
          onClick={handleSelectAll}
          disabled={sourceItems.length === 0}
        >
          <ChevronRight className="h-4 w-4" />
        </Button>
        <Button
          variant="outline"
          size="sm"
          onClick={handleRemoveAll}
          disabled={targetItems.length === 0}
        >
          <ChevronLeft className="h-4 w-4" />
        </Button>
      </div>

      {/* Target Panel */}
      <div className="flex-1 space-y-2">
        <div className="relative">
          <Search className="absolute left-2 top-1/2 -translate-y-1/2 h-4 w-4 text-muted-foreground" />
          <Input
            placeholder={placeholder}
            value={targetSearch}
            onChange={(e) => setTargetSearch(e.target.value)}
            className="pl-8"
          />
        </div>
        <div className="border rounded-md max-h-60 overflow-y-auto">
          {targetItems.length === 0 ? (
            <div className="p-4 text-sm text-muted-foreground text-center">
              暂无数据
            </div>
          ) : (
            <div className="p-2 space-y-1">
              {targetItems.map((item) => (
                <div
                  key={item.id}
                  className="flex items-center gap-2 px-2 py-1.5 rounded hover:bg-accent cursor-pointer"
                  onClick={() => handleRemove(item.id)}
                >
                  <Checkbox
                    checked={true}
                    onCheckedChange={() => handleRemove(item.id)}
                    onClick={(e) => e.stopPropagation()}
                  />
                  <span className="text-sm truncate">{item.name}</span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
