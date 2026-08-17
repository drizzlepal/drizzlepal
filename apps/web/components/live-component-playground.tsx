"use client";

import * as React from "react";
import { Pencil, PencilOff } from "lucide-react";
import { LiveEditor, LiveError, LivePreview, LiveProvider } from "react-live";

import { Badge } from "@workspace/ui/components/badge";
import { Button } from "@workspace/ui/components/button";
import { Card, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from "@workspace/ui/components/card";
import { Checkbox } from "@workspace/ui/components/checkbox";
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle, DialogTrigger } from "@workspace/ui/components/dialog";
import { Input } from "@workspace/ui/components/input";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@workspace/ui/components/select";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";
import { Textarea } from "@workspace/ui/components/textarea";
import { Tooltip, TooltipContent, TooltipTrigger } from "@workspace/ui/components/tooltip";
import { Accordion, AccordionContent, AccordionItem, AccordionTrigger } from "@workspace/ui/components/accordion";
import { Tag } from "@workspace/business-ui/components/tag";
import { TagGroup } from "@workspace/business-ui/components/tag-group";
import { FilterChipGroup } from "@workspace/business-ui/components/filter-chip-group";
import { Transfer } from "@workspace/business-ui/components/transfer";
import { ToolCardShell } from "@workspace/business-ui/components/tool-card-shell";
import { DataTable } from "@workspace/business-ui/components/data-table";
import { toast } from "@workspace/ui/lib/sonner";

const scope: Record<string, unknown> = {
  React,
  toast,
  Button,
  Badge,
  Card,
  CardHeader,
  CardTitle,
  CardDescription,
  CardContent,
  CardFooter,
  Input,
  Textarea,
  Checkbox,
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
  Tabs,
  TabsList,
  TabsTrigger,
  TabsContent,
  Tooltip,
  TooltipTrigger,
  TooltipContent,
  Dialog,
  DialogTrigger,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogDescription,
  DialogFooter,
  Accordion,
  AccordionItem,
  AccordionTrigger,
  AccordionContent,
  Tag,
  TagGroup,
  FilterChipGroup,
  Transfer,
  ToolCardShell,
  DataTable,
};

interface LiveComponentPlaygroundProps {
  code: string;
}

export function LiveComponentPlayground({ code }: LiveComponentPlaygroundProps) {
  const [editing, setEditing] = React.useState(false);

  return (
    <div className="overflow-hidden rounded-[var(--neu-radius-lg)] border border-border/70 bg-card/70 shadow-sm backdrop-blur">
      <div className="flex items-center justify-between border-b border-border/60 px-4 py-2">
        <span className="text-xs font-medium text-muted-foreground">
          {editing ? "代码编辑 · 实时预览" : "实时预览"}
        </span>
        <Button
          type="button"
          variant={editing ? "secondary" : "ghost"}
          size="sm"
          className="gap-1.5"
          onClick={() => setEditing((value) => !value)}
        >
          {editing ? <PencilOff className="size-4" /> : <Pencil className="size-4" />}
          {editing ? "收起编辑" : "编辑示例"}
        </Button>
      </div>
      <LiveProvider code={code} scope={scope} noInline>
        <div className={editing ? "grid min-h-[28rem] lg:grid-cols-2" : "min-h-[20rem]"}>
          {editing ? (
            <div className="border-b border-border/60 lg:border-r lg:border-b-0">
              <LiveEditor
                className="overflow-auto font-mono text-[12.5px] leading-relaxed outline-none"
                style={{
                  minHeight: 448,
                  padding: 12,
                  background: "var(--bg)",
                  color: "var(--text)",
                }}
              />
            </div>
          ) : null}
          <div className="p-6">
            <LivePreview className="w-full" />
            <LiveError className="mt-4 w-full rounded-md bg-destructive/10 px-3 py-2 text-xs text-destructive" />
          </div>
        </div>
      </LiveProvider>
    </div>
  );
}
