import ButtonDoc from "./button.mdx";
import BadgeDoc from "./badge.mdx";
import TagBadgeDoc from "./tag-badge.mdx";
import InputDoc from "./input.mdx";
import TextareaDoc from "./textarea.mdx";
import CheckboxDoc from "./checkbox.mdx";
import SelectDoc from "./select.mdx";
import TabsDoc from "./tabs.mdx";
import TreeViewDoc from "./tree-view.mdx";
import DialogDoc from "./dialog.mdx";
import DrawerDoc from "./drawer.mdx";
import TooltipDoc from "./tooltip.mdx";

export const docComponents: Record<string, React.ComponentType> = {
  button: ButtonDoc,
  badge: BadgeDoc,
  "tag-badge": TagBadgeDoc,
  input: InputDoc,
  textarea: TextareaDoc,
  checkbox: CheckboxDoc,
  select: SelectDoc,
  tabs: TabsDoc,
  "tree-view": TreeViewDoc,
  dialog: DialogDoc,
  drawer: DrawerDoc,
  tooltip: TooltipDoc,
};
