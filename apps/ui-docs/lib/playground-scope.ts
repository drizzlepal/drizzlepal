import * as React from "react";
import {
  Activity,
  Archive,
  BarChart3,
  Bell,
  Calendar as CalendarIcon,
  CheckSquare,
  ChevronRight,
  Code2,
  CreditCard,
  Download,
  Eye,
  FileText,
  Folder,
  FolderPlus,
  Home,
  Image,
  Inbox,
  Key,
  LogOut,
  PackageOpen,
  Pencil,
  Plus,
  Search,
  Settings,
  Settings2,
  Shield,
  Star,
  Tags,
  Trash2,
  User,
  UserPlus,
  Users,
  X,
} from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import { Button } from "@workspace/ui/components/button";
import { Badge } from "@workspace/ui/components/badge";
import { Input } from "@workspace/ui/components/input";
import { Textarea } from "@workspace/ui/components/textarea";
import { Checkbox } from "@workspace/ui/components/checkbox";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
  SelectSeparator,
} from "@workspace/ui/components/select";
import {
  Card,
  CardAction,
  CardContent,
  CardDescription,
  CardFooter,
  CardHeader,
  CardTitle,
} from "@workspace/ui/components/card";
import { ThemeToggle } from "@workspace/ui/components/theme-toggle";
import { ColorPicker } from "@workspace/ui/components/color-picker";
import { DateRangePicker } from "@workspace/ui/components/date-range-picker";
import { DatePicker } from "@workspace/ui/components/date-picker";
import { DateTimePicker } from "@workspace/ui/components/date-time-picker";
import { DateTimeRangePicker } from "@workspace/ui/components/date-time-range-picker";
import { TimeSelect } from "@workspace/ui/components/time-select";
import { EmptyState } from "@workspace/ui/components/empty-state";
import {
  PageLayout,
  PageLayoutBody,
  PageLayoutFooter,
  PageLayoutHeader,
} from "@workspace/ui/components/page-layout";
import { FilterChipGroup } from "@workspace/business-ui/components/filter-chip-group";
import { FilterField } from "@workspace/business-ui/components/filter-field";
import { MarkdownEditor } from "@workspace/ui/components/markdown-editor";
import { RichTextEditor } from "@workspace/ui/components/rich-text-editor";
import { SourceEditor } from "@workspace/ui/components/source-editor";
import { MultiSelect } from "@workspace/ui/components/multi-select";
import { Transfer } from "@workspace/business-ui/components/transfer";
import { TransferSelectModal } from "@workspace/business-ui/components/transfer-select-modal";
import { TreeSelect } from "@workspace/ui/components/tree-select";
import { TreeSelectMultiple } from "@workspace/ui/components/tree-select-multiple";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";
import { NavBar } from "@workspace/ui/components/navbar";
import { MobileNavBar } from "@workspace/ui/components/mobile-navbar";
import { TreeView } from "@workspace/business-ui/components/tree-view";
import { Tree } from "@workspace/ui/components/Tree";
import { SidebarNav } from "@workspace/ui/components/SidebarNav";
import {
  Accordion,
  AccordionContent,
  AccordionItem,
  AccordionTrigger,
} from "@workspace/ui/components/accordion";
 import { Calendar } from "@workspace/ui/components/calendar";
import { DataTable } from "@workspace/business-ui/components/data-table";
import {
  DataTableFilter,
  DataTableFilterField,
  DataTableFilterRow,
} from "@workspace/business-ui/components/data-table-filter";
import { DataTree } from "@workspace/business-ui/components/data-tree";
import { MarkdownPreview } from "@workspace/ui/components/markdown-preview";
import { HtmlPreview } from "@workspace/ui/components/html-preview";
import { AttachmentPreview } from "@workspace/ui/components/attachment-preview";
import { Pagination } from "@workspace/ui/components/pagination";
import {
  Table,
  TableBody,
  TableCaption,
  TableCell,
  TableFooter,
  TableHead,
  TableHeader,
  TableRow,
} from "@workspace/ui/components/table";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import { ToolCardShell } from "@workspace/business-ui/components/tool-card-shell";
import { Tag } from "@workspace/business-ui/components/tag";
import { TagGroup } from "@workspace/business-ui/components/tag-group";
import {
  Dialog,
  DialogClose,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from "@workspace/ui/components/dialog";
import {
  Drawer,
  DrawerClose,
  DrawerContent,
  DrawerDescription,
  DrawerFooter,
  DrawerHeader,
  DrawerTitle,
  DrawerTrigger,
} from "@workspace/ui/components/drawer";
import {
  Tooltip,
  TooltipContent,
  TooltipProvider,
  TooltipTrigger,
} from "@workspace/ui/components/tooltip";
import { Confirm, useConfirm } from "@workspace/ui/components/confirm";
import {
  DropdownMenu,
  DropdownMenuCheckboxItem,
  DropdownMenuContent,
  DropdownMenuGroup,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuPortal,
  DropdownMenuRadioGroup,
  DropdownMenuRadioItem,
  DropdownMenuSeparator,
  DropdownMenuShortcut,
  DropdownMenuSub,
  DropdownMenuSubContent,
  DropdownMenuSubTrigger,
  DropdownMenuTrigger,
} from "@workspace/ui/components/dropdown-menu";
import { ImageUploadDialog } from "@workspace/ui/components/image-upload";
import {
  Popover,
  PopoverAnchor,
  PopoverContent,
  PopoverDescription,
  PopoverHeader,
  PopoverTitle,
  PopoverTrigger,
} from "@workspace/ui/components/popover";
import { ResizableContainer } from "@workspace/ui/components/resizable-container";
import { AdminToolbar } from "@workspace/business-ui/components/admin-toolbar";
import { AuthStatusBadge } from "@workspace/business-ui/components/status-badge";
import { DataTableState } from "@workspace/business-ui/components/data-table-state";
import { DialogFooterActions } from "@workspace/business-ui/components/dialog-footer-actions";
import { SchedulePriorityBadge, ScheduleStatusBadge } from "@workspace/business-ui/components/schedule-badges";
import { ContentTypeBadge, ContentStatusBadge, ContentVisibilityBadge, ContentBodyFormatBadge } from "@workspace/business-ui/components/content-badges";
import { TagTreeSelect } from "@workspace/business-ui/components/tag-tree-select";
import { TaskCenterMetric } from "@workspace/business-ui/components/task-center";
import { TaskCenterStatus, TaskCenterLogLevel, TaskCenterEngineBadge } from "@workspace/business-ui/components/task-center";
import { TaskDefinitionTable, TaskExecutionTable } from "@workspace/business-ui/components/task-center";
import { TaskDefinitionDialog } from "@workspace/business-ui/components/task-center";
import { TaskExecutionLogsDialog } from "@workspace/business-ui/components/task-center";
import type { TaskDefinition, TaskExecution, TaskLog } from "@workspace/domains-taskcenter/domain";
import type { Tag as DomainTag, TagCategoryTreeNode } from "@workspace/domains-tag/domain";

const mockTaskDefinitions: TaskDefinition[] = [
  { id: "def-1", code: "trivy-db-sync", name: "漏洞库同步", taskType: "CRON", cronExpression: "0 12 * * * ?", handlerName: "trivySyncHandler", enabled: true, providerType: "LOCAL" },
  { id: "def-2", code: "report-generate", name: "周报生成", taskType: "FIXED_RATE", handlerName: "reportHandler", timeoutSeconds: 300, maxRetries: 2, enabled: true, providerType: "XXL" },
  { id: "def-3", code: "clean-expired", name: "过期数据清理", taskType: "CRON", cronExpression: "0 0 3 * * ?", handlerName: "cleanupHandler", enabled: false, providerType: "DOLPHIN" },
];

const mockTaskExecutions: TaskExecution[] = [
  { id: "exec-10001", taskDefinitionId: "def-1", taskDefinitionCode: "trivy-db-sync", triggerSource: "SCHEDULED", status: "SUCCESS", startAt: "2026-09-05T04:00:00Z", endAt: "2026-09-05T04:02:10Z", durationMillis: 130000, retryCount: 0 },
  { id: "exec-10002", taskDefinitionId: "def-1", taskDefinitionCode: "trivy-db-sync", triggerSource: "MANUAL", status: "RUNNING", startAt: "2026-09-05T04:10:00Z" },
  { id: "exec-10003", taskDefinitionId: "def-2", taskDefinitionCode: "report-generate", triggerSource: "API", status: "FAILED", startAt: "2026-09-05T03:30:00Z", endAt: "2026-09-05T03:31:05Z", durationMillis: 65000, retryCount: 1, errorMessage: "timeout" },
];

const mockTaskLogs: TaskLog[] = [
  { id: "log-1", taskExecutionId: "exec-10001", level: "INFO", message: "任务开始执行", createdAt: "2026-09-05T04:00:00Z" },
  { id: "log-2", taskExecutionId: "exec-10001", level: "INFO", message: "拉取 trivy-db 最新镜像层", createdAt: "2026-09-05T04:00:48Z" },
  { id: "log-3", taskExecutionId: "exec-10001", level: "WARN", message: "ghcr.io 拉取超时，切换重试", createdAt: "2026-09-05T04:01:10Z" },
  { id: "log-4", taskExecutionId: "exec-10001", level: "INFO", message: "任务执行成功，耗时 130000ms", createdAt: "2026-09-05T04:02:10Z" },
];

const mockTagCategories: TagCategoryTreeNode[] = [
  { id: "cat-1", name: "技术栈", sort: 1, children: [{ id: "cat-2", name: "前端", sort: 1, children: [] }, { id: "cat-3", name: "后端", sort: 2, children: [] }] },
  { id: "cat-4", name: "场景", sort: 2, children: [{ id: "cat-5", name: "运维", sort: 1, children: [] }] },
];

const mockTags: DomainTag[] = [
  { id: "tag-1", name: "React", categoryId: "cat-2", color: "#3b82f6" },
  { id: "tag-2", name: "Java", categoryId: "cat-3", color: "#f97316" },
  { id: "tag-3", name: "CI/CD", categoryId: "cat-5", color: "#8b5cf6" },
  { id: "tag-4", name: "数据库", categoryId: "cat-3", color: "#06b6d4" },
];

export const playgroundScope: Record<string, unknown> = {
  React,
  Plus,
  Activity,
  Code2,
  Settings2,
  BarChart3,
  Settings,
  Search,
  Star,
  Bell,
  CalendarIcon,
  CheckSquare,
  Shield,
  ChevronRight,
  Home,
  Image,
  Inbox,
  PackageOpen,
  Tags,
  User,
  Users,
  UserPlus,
  Pencil,
  Trash2,
  Eye,
  LogOut,
  Key,
  Archive,
  Folder,
  FolderPlus,
  FileText,
  Download,
  CreditCard,
  X,
  toast,
  NavBar,
  MobileNavBar,
  Button,
  Badge,
  Input,
  Textarea,
  Checkbox,
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
  SelectSeparator,
  Card,
  CardAction,
  CardContent,
  CardDescription,
  CardFooter,
  CardHeader,
  CardTitle,
  ThemeToggle,
  ColorPicker,
  DatePicker,
  DateRangePicker,
  DateTimePicker,
  DateTimeRangePicker,
  TimeSelect,
  EmptyState,
  PageLayout,
  PageLayoutHeader,
  PageLayoutBody,
  PageLayoutFooter,
  FilterChipGroup,
  FilterField,
  MarkdownEditor,
  RichTextEditor,
  SourceEditor,
  MultiSelect,
  Transfer,
  TransferSelectModal,
  TreeSelect,
  TreeSelectMultiple,
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
  TreeView,
  Tree,
  Accordion,
  AccordionContent,
  AccordionItem,
  AccordionTrigger,
  Calendar,
  DataTable,
  DataTableFilter,
  DataTableFilterField,
  DataTableFilterRow,
  DataTree,
  MarkdownPreview,
  HtmlPreview,
  AttachmentPreview,
  Pagination,
  Table,
  TableBody,
  TableCaption,
  TableCell,
  TableFooter,
  TableHead,
  TableHeader,
  TableRow,
  TableRowAction,
  ToolCardShell,
  Tag,
  TagGroup,
  Dialog,
  DialogClose,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
  Drawer,
  DrawerClose,
  DrawerContent,
  DrawerDescription,
  DrawerFooter,
  DrawerHeader,
  DrawerTitle,
  DrawerTrigger,
  Tooltip,
  TooltipContent,
  TooltipProvider,
  TooltipTrigger,
  Confirm,
  useConfirm,
  DropdownMenu,
  DropdownMenuCheckboxItem,
  DropdownMenuContent,
  DropdownMenuGroup,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuPortal,
  DropdownMenuRadioGroup,
  DropdownMenuRadioItem,
  DropdownMenuSeparator,
  DropdownMenuShortcut,
  DropdownMenuSub,
  DropdownMenuSubContent,
  DropdownMenuSubTrigger,
  DropdownMenuTrigger,
  ImageUploadDialog,
  Popover,
  PopoverAnchor,
  PopoverContent,
  PopoverDescription,
  PopoverHeader,
  PopoverTitle,
  PopoverTrigger,
  ResizableContainer,
  SidebarNav,
  AdminToolbar,
  AuthStatusBadge,
  DataTableState,
  DialogFooterActions,
  SchedulePriorityBadge,
  ScheduleStatusBadge,
  ContentTypeBadge,
  ContentStatusBadge,
  ContentVisibilityBadge,
  ContentBodyFormatBadge,
  TagTreeSelect,
  TaskCenterMetric,
  TaskCenterStatus,
  TaskCenterLogLevel,
  TaskCenterEngineBadge,
  TaskDefinitionTable,
  TaskExecutionTable,
  TaskDefinitionDialog,
  TaskExecutionLogsDialog,
  mockTaskDefinitions,
  mockTaskExecutions,
  mockTaskLogs,
  mockTagCategories,
  mockTags,
};
