import * as React from "react";
import {
  Archive,
  Bell,
  Calendar as CalendarIcon,
  ChevronRight,
  CreditCard,
  Download,
  Eye,
  FileText,
  Folder,
  FolderPlus,
  Home,
  Inbox,
  Key,
  LogOut,
  Pencil,
  Plus,
  Search,
  Settings,
  Star,
  Trash2,
  User,
  UserPlus,
  Users,
} from "lucide-react";
import { toast } from "@workspace/ui/lib/sonner";
import { Button } from "@workspace/ui/components/button";
import { Badge } from "@workspace/ui/components/badge";
import { TagBadge } from "@workspace/ui/components/tag-badge";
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
import { FilterChipGroup } from "@workspace/ui/components/filter-chip-group";
import { FilterField } from "@workspace/ui/components/filter-field";
import { MarkdownEditor } from "@workspace/ui/components/markdown-editor";
import { MultiSelect } from "@workspace/ui/components/multi-select";
import { Transfer } from "@workspace/ui/components/transfer";
import { TransferSelectModal } from "@workspace/ui/components/transfer-select-modal";
import { TreeSelect } from "@workspace/ui/components/tree-select";
import { TreeSelectMultiple } from "@workspace/ui/components/tree-select-multiple";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@workspace/ui/components/tabs";
import { NavBar } from "@workspace/ui/components/navbar";
import { MobileNavBar } from "@workspace/ui/components/mobile-navbar";
import { TreeView } from "@workspace/ui/components/tree-view";
import { Tree } from "@workspace/ui/components/Tree";
import { SidebarNav } from "@workspace/ui/components/SidebarNav";
import {
  Accordion,
  AccordionContent,
  AccordionItem,
  AccordionTrigger,
} from "@workspace/ui/components/accordion";
import { BrowserTabs } from "@workspace/ui/components/browser-tabs";
import { Calendar } from "@workspace/ui/components/calendar";
import { DataTable } from "@workspace/ui/components/data-table";
import {
  DataTableFilter,
  DataTableFilterField,
  DataTableFilterRow,
} from "@workspace/ui/components/data-table-filter";
import { DataTree } from "@workspace/ui/components/data-tree";
import { MarkdownPreview } from "@workspace/ui/components/markdown-preview";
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
import { TableTagColumn } from "@workspace/ui/components/table-tag-column";
import { ToolCardShell } from "@workspace/ui/components/tool-card-shell";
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
import { ResizableSidebar } from "@workspace/ui/components/resizable-sidebar";
import { TreeSidebar } from "@workspace/ui/components/tree-sidebar";

export const playgroundScope: Record<string, unknown> = {
  React,
  Plus,
  Settings,
  Search,
  Star,
  Bell,
  CalendarIcon,
  ChevronRight,
  Home,
  Inbox,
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
  toast,
  NavBar,
  MobileNavBar,
  Button,
  Badge,
  TagBadge,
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
  DateRangePicker,
  FilterChipGroup,
  FilterField,
  MarkdownEditor,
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
  BrowserTabs,
  Calendar,
  DataTable,
  DataTableFilter,
  DataTableFilterField,
  DataTableFilterRow,
  DataTree,
  MarkdownPreview,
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
  TableTagColumn,
  ToolCardShell,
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
  ResizableSidebar,
  SidebarNav,
  TreeSidebar,
};
