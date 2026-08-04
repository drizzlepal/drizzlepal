"use client";

import * as React from "react";
import { Button } from "@workspace/ui/components/button";
import {
  Dialog,
  DialogContent,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@workspace/ui/components/dialog";
import { Transfer, type TransferItem } from "@workspace/ui/components/transfer";

export interface TransferSelectModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  items: TransferItem[];
  selectedValues: string[];
  onChange: (values: string[]) => void;
  title?: string;
  placeholder?: string;
}

export function TransferSelectModal({
  open,
  onOpenChange,
  items,
  selectedValues,
  onChange,
  title = "选择",
  placeholder = "搜索...",
}: TransferSelectModalProps) {
  const [localValues, setLocalValues] =
    React.useState<string[]>(selectedValues);

  React.useEffect(() => {
    setLocalValues(selectedValues);
  }, [selectedValues]);

  const handleConfirm = () => {
    onChange(localValues);
    onOpenChange(false);
  };

  const handleCancel = () => {
    setLocalValues(selectedValues);
    onOpenChange(false);
  };

  return (
    <Dialog open={open} onOpenChange={handleCancel}>
      <DialogContent className="max-w-2xl">
        <DialogHeader>
          <DialogTitle>{title}</DialogTitle>
        </DialogHeader>

        <div className="py-4">
          <Transfer
            items={items}
            selectedValues={localValues}
            onChange={setLocalValues}
            placeholder={placeholder}
          />
        </div>

        <DialogFooter>
          <Button variant="outline" onClick={handleCancel}>
            取消
          </Button>
          <Button onClick={handleConfirm}>确定</Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
