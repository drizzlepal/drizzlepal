export interface DocEntry {
  slug: string;
  name: string;
  description: string;
  category: string;
  path: string;
  componentNames: string[];
}

export const docCategories = ["基础", "表单", "数据展示", "反馈"] as const;

export const docsRegistry: DocEntry[] = [
  {
    slug: "button",
    name: "Button",
    description: "按钮，用于触发操作或事件。支持多种变体与尺寸，可 asChild 组合。",
    category: "基础",
    path: "packages/ui/src/components/button.tsx",
    componentNames: ["Button", "buttonVariants"],
  },
  {
    slug: "badge",
    name: "Badge",
    description: "徽标，用于标记、状态提示或计数展示。",
    category: "基础",
    path: "packages/ui/src/components/badge.tsx",
    componentNames: ["Badge", "badgeVariants"],
  },
  {
    slug: "tag-badge",
    name: "TagBadge",
    description: "标签徽标，绑定业务 Tag 数据模型，带颜色与状态。",
    category: "基础",
    path: "packages/ui/src/components/tag-badge.tsx",
    componentNames: ["TagBadge"],
  },
  {
    slug: "input",
    name: "Input",
    description: "文本输入框，支持占位符、前缀图标与禁用状态。",
    category: "表单",
    path: "packages/ui/src/components/input.tsx",
    componentNames: ["Input"],
  },
  {
    slug: "textarea",
    name: "Textarea",
    description: "多行文本输入框，用于较长的文本内容。",
    category: "表单",
    path: "packages/ui/src/components/textarea.tsx",
    componentNames: ["Textarea"],
  },
  {
    slug: "checkbox",
    name: "Checkbox",
    description: "复选框，用于多选、开关等布尔类选择。",
    category: "表单",
    path: "packages/ui/src/components/checkbox.tsx",
    componentNames: ["Checkbox"],
  },
  {
    slug: "select",
    name: "Select",
    description: "下拉选择器，支持分组、禁用项与自定义内容。",
    category: "表单",
    path: "packages/ui/src/components/select.tsx",
    componentNames: [
      "Select",
      "SelectTrigger",
      "SelectContent",
      "SelectItem",
      "SelectValue",
      "SelectGroup",
      "SelectLabel",
      "SelectSeparator",
    ],
  },
  {
    slug: "tabs",
    name: "Tabs",
    description: "标签页，用于在相关但内容互斥的视图中切换。",
    category: "数据展示",
    path: "packages/ui/src/components/tabs.tsx",
    componentNames: ["Tabs", "TabsList", "TabsTrigger", "TabsContent"],
  },
  {
    slug: "tree-view",
    name: "TreeView",
    description: "树形视图，展示层级数据，支持展开折叠与自定义节点。",
    category: "数据展示",
    path: "packages/ui/src/components/tree-view.tsx",
    componentNames: ["TreeView", "TreeNode"],
  },
  {
    slug: "dialog",
    name: "Dialog",
    description: "模态对话框，用于需要用户注意或确认的内容。",
    category: "反馈",
    path: "packages/ui/src/components/dialog.tsx",
    componentNames: [
      "Dialog",
      "DialogTrigger",
      "DialogContent",
      "DialogHeader",
      "DialogTitle",
      "DialogDescription",
      "DialogFooter",
      "DialogClose",
    ],
  },
  {
    slug: "drawer",
    name: "Drawer",
    description: "抽屉，从屏幕边缘滑出，用于详情或轻量编辑。",
    category: "反馈",
    path: "packages/ui/src/components/drawer.tsx",
    componentNames: [
      "Drawer",
      "DrawerTrigger",
      "DrawerContent",
      "DrawerHeader",
      "DrawerTitle",
      "DrawerDescription",
      "DrawerFooter",
      "DrawerClose",
    ],
  },
  {
    slug: "tooltip",
    name: "Tooltip",
    description: "工具提示，悬停或聚焦时显示说明文字。",
    category: "反馈",
    path: "packages/ui/src/components/tooltip.tsx",
    componentNames: ["Tooltip", "TooltipTrigger", "TooltipContent", "TooltipProvider"],
  },
];

export function getDocBySlug(slug: string) {
  return docsRegistry.find((doc) => doc.slug === slug);
}

export function getDocSlugs() {
  return docsRegistry.map((doc) => doc.slug);
}
