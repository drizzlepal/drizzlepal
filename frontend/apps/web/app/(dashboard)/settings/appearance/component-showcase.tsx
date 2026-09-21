"use client";

import * as React from "react";

import { cn } from "@workspace/ui/lib/utils";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";

import { LiveComponentPlayground } from "@/components/live-component-playground";

const DOC_GROUPS = [
  { value: "basic", label: "基础组件" },
  { value: "business", label: "业务组件" },
] as const;

const DOC_CATEGORIES = ["基础", "表单", "数据展示", "反馈"] as const;

const DOCS = [
  { slug: "button", group: "basic", name: "Button", category: "基础", description: "按钮组件，支持多种变体、尺寸和状态。" },
  { slug: "badge", group: "basic", name: "Badge", category: "基础", description: "徽标组件，常用于状态、分类与计数展示。" },
  { slug: "card", group: "basic", name: "Card", category: "基础", description: "卡片容器，包含头部、内容与底部区域。" },
  { slug: "accordion", group: "basic", name: "Accordion", category: "基础", description: "手风琴折叠面板，适合 FAQ 和分组说明。" },
  { slug: "input", group: "basic", name: "Input", category: "表单", description: "单行输入框，适合文本、搜索和短字段。" },
  { slug: "textarea", group: "basic", name: "Textarea", category: "表单", description: "多行文本输入框，用于描述类字段。" },
  { slug: "checkbox", group: "basic", name: "Checkbox", category: "表单", description: "布尔选择控件，支持勾选与半选状态。" },
  { slug: "select", group: "basic", name: "Select", category: "表单", description: "下拉选择器，适合枚举值和受控筛选。" },
  { slug: "table", group: "basic", name: "Table", category: "数据展示", description: "基础表格组件族，适合语义化表格布局。" },
  { slug: "tabs", group: "basic", name: "Tabs", category: "数据展示", description: "标签页容器，支持不同导航位置与内容布局。" },
  { slug: "tooltip", group: "basic", name: "Tooltip", category: "反馈", description: "轻量悬浮提示，补充动作与字段说明。" },
  { slug: "dialog", group: "basic", name: "Dialog", category: "反馈", description: "模态对话框，适合确认、编辑和详情展示。" },
  { slug: "toast", group: "basic", name: "Toast", category: "反馈", description: "轻提示反馈，适合成功、失败与信息提醒。" },

  { slug: "tag", group: "business", name: "Tag", category: "数据展示", description: "业务标签组件，支持颜色自适应与说明提示。" },
  { slug: "tag-group", group: "business", name: "TagGroup", category: "数据展示", description: "多个业务标签的折叠展示形式。" },
  { slug: "filter-chip-group", group: "business", name: "FilterChipGroup", category: "表单", description: "业务筛选标签组，适合状态和分类筛选。" },
  { slug: "transfer", group: "business", name: "Transfer", category: "表单", description: "穿梭框，适合成员或资源双栏分配。" },
  { slug: "tool-card-shell", group: "business", name: "ToolCardShell", category: "基础", description: "工具面板外壳，统一标题与内容层次。" },
  { slug: "data-table", group: "business", name: "DataTable", category: "数据展示", description: "业务表格容器，带分页、筛选与操作区。" },
] as const;

type DocGroup = (typeof DOC_GROUPS)[number]["value"];
type DocSlug = (typeof DOCS)[number]["slug"];
type DocItem = (typeof DOCS)[number];

interface PropDoc {
  name: string;
  type: string;
  defaultValue: string;
  description: string;
}

const PROP_DOCS: Record<DocSlug, PropDoc[]> = {
  button: [
    { name: "variant", type: '"default" | "secondary" | "outline" | "ghost" | "destructive"', defaultValue: '"default"', description: "按钮视觉变体。" },
    { name: "size", type: '"lg" | "default" | "sm" | "icon-sm"', defaultValue: '"default"', description: "按钮尺寸。" },
    { name: "disabled", type: "boolean", defaultValue: "false", description: "禁用状态。" },
  ],
  badge: [
    { name: "variant", type: '"default" | "secondary" | "outline" | "destructive"', defaultValue: '"default"', description: "徽标样式变体。" },
    { name: "children", type: "ReactNode", defaultValue: "-", description: "徽标内容。" },
  ],
  card: [
    { name: "className", type: "string", defaultValue: "-", description: "卡片容器附加样式。" },
    { name: "children", type: "ReactNode", defaultValue: "-", description: "卡片子结构（Header / Content / Footer）。" },
  ],
  accordion: [
    { name: "type", type: '"single" | "multiple"', defaultValue: '"single"', description: "展开模式。" },
    { name: "collapsible", type: "boolean", defaultValue: "false", description: "single 模式下是否允许全部收起。" },
  ],
  input: [
    { name: "placeholder", type: "string", defaultValue: "-", description: "占位文案。" },
    { name: "disabled", type: "boolean", defaultValue: "false", description: "禁用状态。" },
    { name: "className", type: "string", defaultValue: "-", description: "附加样式。" },
  ],
  textarea: [
    { name: "rows", type: "number", defaultValue: "3", description: "默认显示行数。" },
    { name: "placeholder", type: "string", defaultValue: "-", description: "占位文案。" },
  ],
  checkbox: [
    { name: "checked", type: "boolean | \"indeterminate\"", defaultValue: "false", description: "勾选或半选状态。" },
    { name: "disabled", type: "boolean", defaultValue: "false", description: "禁用状态。" },
  ],
  select: [
    { name: "value", type: "string", defaultValue: "-", description: "受控值。" },
    { name: "onValueChange", type: "(value: string) => void", defaultValue: "-", description: "切换回调。" },
  ],
  table: [
    { name: "Table / TableHeader / TableRow / TableCell", type: "components", defaultValue: "-", description: "表格组件族，按语义组合使用。" },
  ],
  tabs: [
    { name: "placement", type: '"top-left" | "top-right" | "left-top" | "right-top"', defaultValue: '"top-left"', description: "导航位置与内容布局。" },
    { name: "value / defaultValue", type: "string", defaultValue: "-", description: "当前 tab 值或非受控默认值。" },
  ],
  tooltip: [
    { name: "side", type: '"top" | "right" | "bottom" | "left"', defaultValue: '"top"', description: "提示出现方向。" },
  ],
  dialog: [
    { name: "open", type: "boolean", defaultValue: "-", description: "受控打开状态。" },
    { name: "onOpenChange", type: "(open: boolean) => void", defaultValue: "-", description: "开关回调。" },
  ],
  toast: [
    { name: "toast.success / error / info", type: "function", defaultValue: "-", description: "不同语义的轻提示入口。" },
  ],
  tag: [
    { name: "name", type: "string", defaultValue: "-", description: "标签文案。" },
    { name: "color", type: "string | null", defaultValue: "-", description: "标签背景色，会自动计算可读前景色。" },
    { name: "description", type: "string | null", defaultValue: "-", description: "存在时悬停展示 Tooltip。" },
  ],
  "tag-group": [
    { name: "tags", type: "TagGroupItem[]", defaultValue: "[]", description: "标签集合。" },
    { name: "max", type: "number", defaultValue: "Infinity", description: "最多显示数量，超出折叠为 +N。" },
  ],
  "filter-chip-group": [
    { name: "options", type: "FilterChipOption[]", defaultValue: "[]", description: "筛选项列表。" },
    { name: "value", type: "string[]", defaultValue: "[]", description: "当前选中值。" },
    { name: "onChange", type: "(value: string[]) => void", defaultValue: "-", description: "变更回调。" },
  ],
  transfer: [
    { name: "items", type: "TransferItem[]", defaultValue: "[]", description: "候选项列表。" },
    { name: "selectedValues", type: "string[]", defaultValue: "[]", description: "右侧已选值。" },
    { name: "onChange", type: "(values: string[]) => void", defaultValue: "-", description: "选中项变化回调。" },
  ],
  "tool-card-shell": [
    { name: "title", type: "string", defaultValue: "-", description: "卡片标题。" },
    { name: "children", type: "ReactNode", defaultValue: "-", description: "卡片主体内容。" },
  ],
  "data-table": [
    { name: "columns", type: "DataTableColumn<T>[]", defaultValue: "[]", description: "列定义，支持自定义 render。" },
    { name: "data", type: "T[]", defaultValue: "[]", description: "表格数据。" },
    { name: "total / page / pageSize", type: "number", defaultValue: "-", description: "分页信息。" },
    { name: "filters / actions / rowActions", type: "ReactNode | function", defaultValue: "-", description: "顶部筛选、操作区和行操作。" },
  ],
};

export function ComponentShowcase() {
  const [activeGroup, setActiveGroup] = React.useState<DocGroup>("basic");
  const [activeDoc, setActiveDoc] = React.useState<DocSlug>("button");
  const visibleDocs = React.useMemo(
    () => DOCS.filter((doc) => doc.group === activeGroup),
    [activeGroup],
  );

  React.useEffect(() => {
    if (!visibleDocs.some((doc) => doc.slug === activeDoc) && visibleDocs[0]) {
      setActiveDoc(visibleDocs[0].slug);
    }
  }, [activeDoc, visibleDocs]);

  return (
    <Tabs
      value={activeGroup}
      onValueChange={(value) => setActiveGroup(value as DocGroup)}
      className="min-h-0 h-full flex-1 flex-col"
    >
      <TabsList className="w-fit rounded-(--neu-radius-md)">
        {DOC_GROUPS.map((group) => (
          <TabsTrigger key={group.value} value={group.value}>
            {group.label}
          </TabsTrigger>
        ))}
      </TabsList>

      <TabsContent value="basic" className="mt-4 min-h-0 h-full w-full flex-1">
        <ShowcasePane docs={DOCS.filter((doc) => doc.group === "basic")} activeDoc={activeDoc} onSelectDoc={setActiveDoc} />
      </TabsContent>

      <TabsContent value="business" className="mt-4 min-h-0 h-full w-full flex-1">
        <ShowcasePane docs={DOCS.filter((doc) => doc.group === "business")} activeDoc={activeDoc} onSelectDoc={setActiveDoc} />
      </TabsContent>
    </Tabs>
  );
}

function ShowcasePane({
  docs,
  activeDoc,
  onSelectDoc,
}: {
  docs: DocItem[];
  activeDoc: DocSlug;
  onSelectDoc: (slug: DocSlug) => void;
}) {
  const currentDoc = docs.find((doc) => doc.slug === activeDoc) ?? docs[0]!;

  return (
    <div className="flex h-full min-h-0 w-full flex-1 overflow-hidden rounded-(--neu-radius-lg) border border-border/70 bg-card/70">
      <aside className="flex h-full w-60 flex-col border-r border-border/60 bg-background/70">
        <div className="flex-1 overflow-y-auto px-3 py-4">
          <nav className="flex flex-col gap-5">
            {DOC_CATEGORIES.map((category) => {
              const categoryDocs = docs.filter((doc) => doc.category === category);
              if (!categoryDocs.length) return null;

              return (
                <div key={category}>
                  <div className="mb-1.5 px-2.5 text-[11px] font-semibold uppercase tracking-wider text-muted-foreground/70">
                    {category}
                  </div>
                  <div className="flex flex-col gap-0.5">
                    {categoryDocs.map((doc) => {
                      const active = doc.slug === activeDoc;
                      return (
                        <button
                          key={doc.slug}
                          type="button"
                          onClick={() => onSelectDoc(doc.slug)}
                          className={cn(
                            "rounded-md px-2.5 py-1.5 text-left text-sm transition-colors",
                            active
                              ? "bg-muted font-medium text-foreground"
                              : "text-muted-foreground hover:bg-muted/60 hover:text-foreground",
                          )}
                        >
                          {doc.name}
                        </button>
                      );
                    })}
                  </div>
                </div>
              );
            })}
          </nav>
        </div>
      </aside>

      <div className="min-h-0 flex-1 overflow-auto p-5">
        <div className="mb-6">
          <h3 className="text-sm font-semibold tracking-tight">{currentDoc.name}</h3>
          <p className="mt-0.5 text-xs text-muted-foreground">{currentDoc.description}</p>
        </div>

        <div className="space-y-6">
          <PropsPanel props={PROP_DOCS[currentDoc.slug]} />
          <LiveComponentPlayground code={getPlaygroundCode(currentDoc.slug)} />
        </div>
      </div>
    </div>
  );
}

function PropsPanel({ props }: { props: PropDoc[] }) {
  return (
    <div className="overflow-hidden rounded-[var(--neu-radius-lg)] border border-border/70 bg-card/70 shadow-sm backdrop-blur">
      <div className="border-b border-border/60 px-4 py-2 text-xs font-medium text-muted-foreground">
        属性说明
      </div>
      <div className="overflow-x-auto">
        <table className="w-full min-w-[40rem] text-sm">
          <thead>
            <tr className="border-b border-border/60 text-left text-xs uppercase tracking-wider text-muted-foreground/80">
              <th className="px-4 py-3 font-medium">属性</th>
              <th className="px-4 py-3 font-medium">类型</th>
              <th className="px-4 py-3 font-medium">默认值</th>
              <th className="px-4 py-3 font-medium">说明</th>
            </tr>
          </thead>
          <tbody>
            {props.map((prop) => (
              <tr key={prop.name} className="border-b border-border/40 last:border-0 align-top">
                <td className="px-4 py-3 font-mono text-[0.8125rem] font-medium text-foreground">{prop.name}</td>
                <td className="px-4 py-3 font-mono text-[0.75rem] text-muted-foreground">{prop.type}</td>
                <td className="px-4 py-3 font-mono text-[0.75rem] text-muted-foreground">{prop.defaultValue}</td>
                <td className="px-4 py-3 text-sm text-muted-foreground">{prop.description}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

function getPlaygroundCode(slug: DocSlug): string {
  switch (slug) {
    case "button":
      return `function Demo() {
  return (
    <div className="flex flex-wrap gap-2">
      <Button>默认</Button>
      <Button variant="secondary">次级</Button>
      <Button variant="outline">描边</Button>
      <Button variant="destructive">危险</Button>
    </div>
  );
}

render(<Demo />);`;
    case "badge":
      return `function Demo() {
  return (
    <div className="flex flex-wrap gap-2">
      <Badge>默认</Badge>
      <Badge variant="secondary">次级</Badge>
      <Badge variant="outline">描边</Badge>
    </div>
  );
}

render(<Demo />);`;
    case "card":
      return `function Demo() {
  return (
    <Card className="max-w-md">
      <CardHeader>
        <CardTitle>卡片标题</CardTitle>
        <CardDescription>描述信息</CardDescription>
      </CardHeader>
      <CardContent>内容区域</CardContent>
      <CardFooter className="gap-2">
        <Button size="sm">确认</Button>
        <Button size="sm" variant="outline">取消</Button>
      </CardFooter>
    </Card>
  );
}

render(<Demo />);`;
    case "accordion":
      return `function Demo() {
  return (
    <Accordion type="single" collapsible className="max-w-md">
      <AccordionItem value="a">
        <AccordionTrigger>什么是主题设置？</AccordionTrigger>
        <AccordionContent>调整颜色、圆角与透明度。</AccordionContent>
      </AccordionItem>
      <AccordionItem value="b">
        <AccordionTrigger>如何恢复默认？</AccordionTrigger>
        <AccordionContent>点击左侧恢复按钮即可。</AccordionContent>
      </AccordionItem>
    </Accordion>
  );
}

render(<Demo />);`;
    case "input":
      return `function Demo() {
  return <Input placeholder="请输入内容…" className="max-w-md" />;
}

render(<Demo />);`;
    case "textarea":
      return `function Demo() {
  return <Textarea placeholder="请输入详细描述…" className="max-w-md" rows={4} />;
}

render(<Demo />);`;
    case "checkbox":
      return `function Demo() {
  return (
    <div className="flex items-center gap-2">
      <Checkbox id="a" defaultChecked />
      <label htmlFor="a" className="text-sm">启用开关</label>
    </div>
  );
}

render(<Demo />);`;
    case "select":
      return `function Demo() {
  return (
    <Select>
      <SelectTrigger className="w-48">
        <SelectValue placeholder="选择一项" />
      </SelectTrigger>
      <SelectContent>
        <SelectItem value="a">选项 A</SelectItem>
        <SelectItem value="b">选项 B</SelectItem>
      </SelectContent>
    </Select>
  );
}

render(<Demo />);`;
    case "table":
      return `function Demo() {
  return (
    <div className="overflow-hidden rounded-xl border border-border/60 bg-card/70">
      <table className="w-full text-sm">
        <thead>
          <tr className="border-b border-border/50 text-left text-muted-foreground">
            <th className="px-4 py-2.5">名称</th>
            <th className="px-4 py-2.5">状态</th>
          </tr>
        </thead>
        <tbody>
          <tr className="border-b border-border/30">
            <td className="px-4 py-2.5">主题系统</td>
            <td className="px-4 py-2.5"><Badge>已发布</Badge></td>
          </tr>
        </tbody>
      </table>
    </div>
  );
}

render(<Demo />);`;
    case "tabs":
      return `function Demo() {
  return (
    <Tabs defaultValue="overview" className="max-w-md">
      <TabsList>
        <TabsTrigger value="overview">概览</TabsTrigger>
        <TabsTrigger value="detail">详情</TabsTrigger>
      </TabsList>
      <TabsContent value="overview" className="p-4 text-sm text-muted-foreground">概览内容</TabsContent>
      <TabsContent value="detail" className="p-4 text-sm text-muted-foreground">详情内容</TabsContent>
    </Tabs>
  );
}

render(<Demo />);`;
    case "tooltip":
      return `function Demo() {
  return (
    <Tooltip>
      <TooltipTrigger asChild>
        <Button variant="outline">悬停我</Button>
      </TooltipTrigger>
      <TooltipContent>这是一个工具提示</TooltipContent>
    </Tooltip>
  );
}

render(<Demo />);`;
    case "dialog":
      return `function Demo() {
  return (
    <Dialog>
      <DialogTrigger asChild>
        <Button>打开对话框</Button>
      </DialogTrigger>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>确认操作</DialogTitle>
          <DialogDescription>这里是描述。</DialogDescription>
        </DialogHeader>
        <DialogFooter>
          <Button variant="outline">取消</Button>
          <Button>确认</Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}

render(<Demo />);`;
    case "toast":
      return `function Demo() {
  return <Button onClick={() => toast.success("操作成功")}>触发 Toast</Button>;
}

render(<Demo />);`;
    case "tag":
      return `function Demo() {
  return <Tag name="认证中心" color="rgba(59, 130, 246, 1)" description="带说明的业务标签" />;
}

render(<Demo />);`;
    case "tag-group":
      return `function Demo() {
  return <TagGroup max={3} tags={[{ name: "前端", color: "rgba(59,130,246,1)" }, { name: "React", color: "rgba(16,185,129,1)" }, { name: "权限", color: "rgba(168,85,247,1)" }, { name: "设计系统", color: "rgba(245,158,11,1)" }]} />;
}

render(<Demo />);`;
    case "filter-chip-group":
      return `function Demo() {
  const [value, setValue] = React.useState(["all", "published"]);
  return (
    <FilterChipGroup
      value={value}
      onChange={setValue}
      options={[
        { value: "draft", label: "草稿" },
        { value: "published", label: "已发布" },
        { value: "archived", label: "已归档" },
      ]}
    />
  );
}

render(<Demo />);`;
    case "transfer":
      return `function Demo() {
  const [selectedValues, setSelectedValues] = React.useState(["2"]);
  return (
    <Transfer
      items={[{ id: "1", name: "Alice" }, { id: "2", name: "Bob" }, { id: "3", name: "Charlie" }]}
      selectedValues={selectedValues}
      onChange={setSelectedValues}
    />
  );
}

render(<Demo />);`;
    case "tool-card-shell":
      return `function Demo() {
  return (
    <ToolCardShell title="主题面板" className="max-w-md">
      <div className="space-y-2">
        <p className="text-sm text-muted-foreground">统一工具类面板容器。</p>
        <div className="flex gap-2">
          <Button size="sm">保存</Button>
          <Button size="sm" variant="outline">重置</Button>
        </div>
      </div>
    </ToolCardShell>
  );
}

render(<Demo />);`;
    case "data-table":
      return `function Demo() {
  return (
    <div className="max-w-4xl overflow-hidden rounded-xl border border-border/70 bg-card/70 p-4">
      <DataTable
        columns={[
          { key: "name", header: "名称", render: (item) => item.name },
          { key: "owner", header: "负责人", render: (item) => item.owner },
          { key: "status", header: "状态", render: (item) => <Badge variant={item.status === "已发布" ? "default" : "secondary"}>{item.status}</Badge> },
        ]}
        data={[{ id: "1", name: "主题系统", owner: "Song", status: "已发布" }, { id: "2", name: "组件文档", owner: "Yu", status: "草稿" }]}
        total={2}
        page={1}
        pageSize={10}
        onPageChange={() => undefined}
      />
    </div>
  );
}

render(<Demo />);`;
    default:
      return `render(<div />);`;
  }
}
