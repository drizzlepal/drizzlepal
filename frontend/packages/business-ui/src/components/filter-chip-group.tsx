"use client";

import * as React from "react";

import { cn } from "@workspace/ui/lib/utils";

export interface FilterChipOption<T = string> {
  value: T;
  label: string;
  render?: React.ReactNode;
  disabled?: boolean;
}

export interface FilterChipGroupProps<T = string> extends Omit<
  React.HTMLAttributes<HTMLDivElement>,
  "onChange"
> {
  options: FilterChipOption<T>[];
  allValue?: T;
  value: T[];
  onChange: (value: T[]) => void;
  className?: string;
  optionsClassName?: string;
}

export function FilterChipGroup<T = string>({
  options,
  allValue = "all" as T,
  value,
  onChange,
  className,
  optionsClassName,
  ...props
}: FilterChipGroupProps<T>) {
  const isAllSelected = value.includes(allValue);
  const selectedValues = value.filter((v) => v !== allValue);

  const handleOptionClick = (optionValue: T) => {
    if (optionValue === allValue) {
      onChange([allValue]);
    } else {
      const isSelected = value.includes(optionValue);

      if (isSelected) {
        const newSelected = selectedValues.filter((v) => v !== optionValue);
        if (newSelected.length === 0) {
          onChange([allValue]);
        } else {
          onChange([allValue, ...newSelected]);
        }
      } else {
        onChange([allValue, ...selectedValues, optionValue]);
      }
    }
  };

  const isOptionSelected = (optionValue: T): boolean => {
    if (optionValue === allValue) {
      return isAllSelected;
    }
    return value.includes(optionValue);
  };

  return (
    <div
      className={cn("flex gap-1.5 flex-wrap items-center", className)}
      {...props}
    >
      <Chip
        selected={isAllSelected}
        onClick={() => handleOptionClick(allValue)}
      >
        全部
      </Chip>

      {options.length > 0 && (
        <div
          className={cn(
            "flex flex-wrap items-center gap-1.5",
            optionsClassName,
          )}
        >
          {options.map((option) => (
            <Chip
              key={String(option.value)}
              selected={isOptionSelected(option.value)}
              onClick={() => handleOptionClick(option.value)}
              disabled={option.disabled}
            >
              {option.render || option.label}
            </Chip>
          ))}
        </div>
      )}
    </div>
  );
}

interface ChipProps {
  children: React.ReactNode;
  selected: boolean;
  onClick: () => void;
  disabled?: boolean;
  className?: string;
}

function Chip({
  children,
  selected,
  onClick,
  disabled = false,
  className,
}: ChipProps) {
  return (
    <button
      type="button"
      disabled={disabled}
      onClick={onClick}
      className={cn(
        "ui-button ui-button-size-sm inline-flex cursor-pointer items-center justify-center font-medium transition-[background,color,border-color,box-shadow,transform] duration-150 hover:-translate-y-[0.0625rem] active:translate-y-0 active:scale-[0.985]",
        "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2",
        "disabled:pointer-events-none disabled:opacity-50",

        "border-border bg-background text-muted-foreground",
        "hover:bg-muted hover:text-foreground",

        "data-[selected=true]:border-primary data-[selected=true]:bg-primary data-[selected=true]:text-primary-foreground",
        "data-[selected=true]:hover:bg-primary/90",

        "h-(--control-h-sm) px-3 py-1 gap-1.5",

        className,
      )}
      data-selected={selected}
    >
      {children}
    </button>
  );
}
