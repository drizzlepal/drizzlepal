"use client";

import * as React from "react";
import { toast } from "@workspace/ui/lib/sonner";
import { Button } from "@workspace/ui/components/button";
import { Badge } from "@workspace/ui/components/badge";
import { Card, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from "@workspace/ui/components/card";
import { Input } from "@workspace/ui/components/input";
import { Textarea } from "@workspace/ui/components/textarea";
import { Checkbox } from "@workspace/ui/components/checkbox";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";
import { Accordion, AccordionContent, AccordionItem, AccordionTrigger } from "@workspace/ui/components/accordion";
import { Tooltip, TooltipContent, TooltipTrigger } from "@workspace/ui/components/tooltip";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@workspace/ui/components/select";
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle, DialogTrigger } from "@workspace/ui/components/dialog";

const CATEGORIES = [
  { key: "basic", label: "基础" },
  { key: "form", label: "表单" },
  { key: "data", label: "数据展示" },
  { key: "feedback", label: "反馈" },
] as const;

type CategoryKey = (typeof CATEGORIES)[number]["key"];

export function ComponentShowcase() {
  const [activeTab, setActiveTab] = React.useState<CategoryKey>("basic");

  return (
    <Tabs value={activeTab} onValueChange={(v) => setActiveTab(v as CategoryKey)}>
      <TabsList className="w-full justify-start">
        {CATEGORIES.map((cat) => (
          <TabsTrigger key={cat.key} value={cat.key}>
            {cat.label}
          </TabsTrigger>
        ))}
      </TabsList>

      <div className="mt-4 min-h-0 flex-1 overflow-auto">
        <TabsContent value="basic" className="mt-0">
          <BasicShowcase />
        </TabsContent>
        <TabsContent value="form" className="mt-0">
          <FormShowcase />
        </TabsContent>
        <TabsContent value="data" className="mt-0">
          <DataShowcase />
        </TabsContent>
        <TabsContent value="feedback" className="mt-0">
          <FeedbackShowcase />
        </TabsContent>
      </div>
    </Tabs>
  );
}

/* ─── Basic ────────────────────────────────────────── */

function BasicShowcase() {
  return (
    <div className="space-y-6">
      <DocSection title="Button" description="按钮组件，支持多种变体和尺寸">
        <div className="flex flex-wrap items-center gap-2">
          <Button>Default</Button>
          <Button variant="secondary">Secondary</Button>
          <Button variant="outline">Outline</Button>
          <Button variant="ghost">Ghost</Button>
          <Button variant="destructive">Destructive</Button>
        </div>
        <div className="mt-3 flex flex-wrap items-center gap-2">
          <Button size="lg">Large</Button>
          <Button>Default</Button>
          <Button size="sm">Small</Button>
          <Button size="icon-sm" aria-label="Icon">
            <span className="i-lucide-plus size-4" />
          </Button>
        </div>
      </DocSection>

      <DocSection title="Badge" description="标签组件，用于状态和分类标记">
        <div className="flex flex-wrap items-center gap-2">
          <Badge>Default</Badge>
          <Badge variant="secondary">Secondary</Badge>
          <Badge variant="outline">Outline</Badge>
          <Badge variant="destructive">Destructive</Badge>
        </div>
      </DocSection>

      <DocSection title="Card" description="卡片容器，用于组织内容区块">
        <Card className="max-w-md">
          <CardHeader>
            <CardTitle>卡片标题</CardTitle>
            <CardDescription>这是卡片的描述信息</CardDescription>
          </CardHeader>
          <CardContent>
            <p className="text-sm text-muted-foreground">
              卡片内容区域，可以放置任意内容。
            </p>
          </CardContent>
          <CardFooter className="gap-2">
            <Button size="sm">确认</Button>
            <Button size="sm" variant="outline">取消</Button>
          </CardFooter>
        </Card>
      </DocSection>

      <DocSection title="Accordion" description="手风琴组件，用于折叠展示内容">
        <Accordion type="single" collapsible className="max-w-md">
          <AccordionItem value="item-1">
            <AccordionTrigger>什么是主题设置？</AccordionTrigger>
            <AccordionContent>
              主题设置允许你自定义应用的外观，包括颜色、圆角、透明度等视觉属性。
            </AccordionContent>
          </AccordionItem>
          <AccordionItem value="item-2">
            <AccordionTrigger>如何重置主题？</AccordionTrigger>
            <AccordionContent>
              点击左侧控制面板中的重置按钮即可恢复默认主题配置。
            </AccordionContent>
          </AccordionItem>
        </Accordion>
      </DocSection>
    </div>
  );
}

/* ─── Form ─────────────────────────────────────────── */

function FormShowcase() {
  return (
    <div className="space-y-6">
      <DocSection title="Input" description="文本输入框">
        <div className="max-w-md space-y-3">
          <Input placeholder="请输入内容…" />
          <Input placeholder="禁用状态" disabled />
          <div className="flex gap-2">
            <Input placeholder="带按钮" className="flex-1" />
            <Button>搜索</Button>
          </div>
        </div>
      </DocSection>

      <DocSection title="Textarea" description="多行文本输入">
        <Textarea placeholder="请输入详细描述…" className="max-w-md" rows={3} />
      </DocSection>

      <DocSection title="Checkbox & Switch" description="选择控件">
        <div className="flex flex-col gap-3">
          <div className="flex items-center gap-2">
            <Checkbox id="chk-1" />
            <label htmlFor="chk-1" className="text-sm">复选框选项</label>
          </div>
          <div className="flex items-center gap-2">
            <Checkbox id="chk-2" defaultChecked />
            <label htmlFor="chk-2" className="text-sm">已选中选项</label>
          </div>
          <div className="my-1 border-t border-border/50" />
          <div className="flex items-center gap-2">
            <Checkbox id="sw-1" />
            <label htmlFor="sw-1" className="text-sm">开关选项</label>
          </div>
          <div className="flex items-center gap-2">
            <Checkbox id="sw-2" defaultChecked />
            <label htmlFor="sw-2" className="text-sm">已开启选项</label>
          </div>
        </div>
      </DocSection>

      <DocSection title="Select" description="下拉选择器">
        <Select>
          <SelectTrigger className="w-48">
            <SelectValue placeholder="选择一项" />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="a">选项 A</SelectItem>
            <SelectItem value="b">选项 B</SelectItem>
            <SelectItem value="c">选项 C</SelectItem>
          </SelectContent>
        </Select>
      </DocSection>
    </div>
  );
}

/* ─── Data Display ─────────────────────────────────── */

function DataShowcase() {
  return (
    <div className="space-y-6">
      <DocSection title="Table" description="数据表格">
        <div className="max-w-lg overflow-hidden rounded-[var(--neu-radius-lg)] border border-white/70 bg-white/62 backdrop-blur dark:border-white/10 dark:bg-white/6">
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-border/50 text-left text-muted-foreground">
                <th className="px-4 py-2.5 font-medium">名称</th>
                <th className="px-4 py-2.5 font-medium">状态</th>
                <th className="px-4 py-2.5 font-medium text-right">操作</th>
              </tr>
            </thead>
            <tbody>
              {[
                { name: "设计系统", status: "active" },
                { name: "组件库", status: "active" },
                { name: "文档站点", status: "draft" },
              ].map((row) => (
                <tr key={row.name} className="border-b border-border/30 last:border-0">
                  <td className="px-4 py-2.5 font-medium">{row.name}</td>
                  <td className="px-4 py-2.5">
                    <Badge variant={row.status === "active" ? "default" : "secondary"}>
                      {row.status === "active" ? "已发布" : "草稿"}
                    </Badge>
                  </td>
                  <td className="px-4 py-2.5 text-right">
                    <Button variant="ghost" size="sm">编辑</Button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </DocSection>

      <DocSection title="Tabs" description="标签页组件">
        <Tabs defaultValue="tab1" className="max-w-md">
          <TabsList>
            <TabsTrigger value="tab1">概览</TabsTrigger>
            <TabsTrigger value="tab2">详情</TabsTrigger>
            <TabsTrigger value="tab3">设置</TabsTrigger>
          </TabsList>
          <TabsContent value="tab1" className="text-sm text-muted-foreground">
            这是概览标签页的内容区域。
          </TabsContent>
          <TabsContent value="tab2" className="text-sm text-muted-foreground">
            这是详情标签页的内容区域。
          </TabsContent>
          <TabsContent value="tab3" className="text-sm text-muted-foreground">
            这是设置标签页的内容区域。
          </TabsContent>
        </Tabs>
      </DocSection>

      <DocSection title="Tooltip" description="工具提示">
        <div className="flex gap-2">
          <Tooltip>
            <TooltipTrigger asChild>
              <Button variant="outline" size="sm">悬停我</Button>
            </TooltipTrigger>
            <TooltipContent>这是一个工具提示</TooltipContent>
          </Tooltip>
          <Tooltip>
            <TooltipTrigger asChild>
              <Button variant="outline" size="sm">悬停我</Button>
            </TooltipTrigger>
            <TooltipContent side="bottom">底部提示</TooltipContent>
          </Tooltip>
        </div>
      </DocSection>
    </div>
  );
}

/* ─── Feedback ─────────────────────────────────────── */

function FeedbackShowcase() {
  return (
    <div className="space-y-6">
      <DocSection title="Dialog" description="对话框组件">
        <Dialog>
          <DialogTrigger asChild>
            <Button>打开对话框</Button>
          </DialogTrigger>
          <DialogContent>
            <DialogHeader>
              <DialogTitle>确认操作</DialogTitle>
              <DialogDescription>
                这是一个对话框示例，展示了主题在弹出层中的效果。
              </DialogDescription>
            </DialogHeader>
            <p className="text-sm text-muted-foreground">
              对话框内容区域可以放置任意内容。尝试切换左侧的主题控制，观察对话框的视觉变化。
            </p>
            <DialogFooter>
              <Button variant="outline">取消</Button>
              <Button>确认</Button>
            </DialogFooter>
          </DialogContent>
        </Dialog>
      </DocSection>

      <DocSection title="Toast" description="消息提示">
        <div className="flex flex-wrap gap-2">
          <Button
            variant="outline"
            size="sm"
            onClick={() => toast.success("操作成功")}
          >
            成功提示
          </Button>
          <Button
            variant="outline"
            size="sm"
            onClick={() => toast.error("操作失败")}
          >
            错误提示
          </Button>
          <Button
            variant="outline"
            size="sm"
            onClick={() => toast.info("这是一条信息")}
          >
            信息提示
          </Button>
        </div>
      </DocSection>

      <DocSection title="颜色与样式" description="查看当前主题的色彩系统">
        <div className="grid max-w-lg grid-cols-4 gap-2">
          {[
            { name: "Primary", className: "bg-primary" },
            { name: "Secondary", className: "bg-secondary" },
            { name: "Accent", className: "bg-accent" },
            { name: "Muted", className: "bg-muted" },
            { name: "Destructive", className: "bg-destructive" },
            { name: "Card", className: "bg-card" },
            { name: "Popover", className: "bg-popover" },
            { name: "Input", className: "bg-input" },
          ].map((swatch) => (
            <div key={swatch.name} className="flex flex-col items-center gap-1.5">
              <div
                className={`h-12 w-full rounded-lg border border-border/50 ${swatch.className}`}
              />
              <span className="text-[0.625rem] text-muted-foreground">
                {swatch.name}
              </span>
            </div>
          ))}
        </div>
      </DocSection>
    </div>
  );
}

/* ─── Shared Doc Section ───────────────────────────── */

function DocSection({
  title,
  description,
  children,
}: {
  title: string;
  description: string;
  children: React.ReactNode;
}) {
  return (
    <div className="rounded-[var(--neu-radius-lg)] border border-white/70 bg-white/62 p-5 backdrop-blur dark:border-white/10 dark:bg-white/6">
      <div className="mb-4">
        <h3 className="text-sm font-semibold">{title}</h3>
        <p className="mt-0.5 text-xs text-muted-foreground">{description}</p>
      </div>
      {children}
    </div>
  );
}
