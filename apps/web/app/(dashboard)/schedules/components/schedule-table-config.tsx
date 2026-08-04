import { DataTableColumn } from "@workspace/ui/components/data-table";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import { Badge } from "@workspace/ui/components/badge";
import { TableTagColumn } from "@/components/table-tag-column";
import { Pencil, Trash2, Eye } from "lucide-react";
import type { Schedule } from "@/lib/schedule-api";
import type { TagCategory, Tag } from "@/lib/models";
import { getColorValue } from "@workspace/ui/lib/color-utils";

export type { Schedule };

function formatTime(date: Date): string {
  return date.toLocaleTimeString("zh-CN", {
    hour: "2-digit",
    minute: "2-digit",
  });
}

function formatDate(date: Date): string {
  return date.toLocaleDateString("zh-CN", {
    month: "short",
    day: "numeric",
  });
}

/**
 * Get display names array for schedule's tagIds
 */
export function getScheduleTagNames(
  schedule: Schedule,
  categories: TagCategory[],
  tags: Tag[],
): string[] {
  const tagIds = schedule.tagIds || [];

  if (tagIds.length === 0) {
    return [];
  }

  const names: string[] = [];

  for (const tagId of tagIds) {
    // Check if it's a category (starts with category ID pattern, not "tag-")
    const isCategory = !tagId.startsWith("tag-");
    if (isCategory) {
      const category = categories.find((c) => c.id === tagId);
      if (category) {
        names.push(category.name);
      }
    } else {
      // It's a tag (id format: "tag-xxx")
      const realTagId = tagId.replace("tag-", "");
      const tag = tags.find((t) => t.id === realTagId);
      if (tag) {
        names.push(tag.name);
      }
    }
  }

  return names;
}

/**
 * Get display objects (with color) for schedule's tagIds
 */
export function getScheduleTags(
  schedule: Schedule,
  categories: TagCategory[] = [],
  tags: Tag[] = [],
): (Tag | TagCategory)[] {
  const tagIds = schedule.tagIds || [];

  if (tagIds.length === 0) {
    return [];
  }

  const result: (Tag | TagCategory)[] = [];

  for (const tagId of tagIds) {
    // Check if it's a category (starts with category ID pattern, not "tag-")
    const isCategory = !tagId.startsWith("tag-");
    if (isCategory) {
      const category = categories.find((c) => c.id === tagId);
      if (category) {
        result.push(category);
      }
    } else {
      // It's a tag (id format: "tag-xxx")
      const realTagId = tagId.replace("tag-", "");
      const tag = tags.find((t) => t.id === realTagId);
      if (tag) {
        result.push(tag);
      }
    }
  }

  return result;
}

/**
 * Create schedule columns with tag/category context
 */
export function createScheduleColumns(
  categories: TagCategory[],
  tags: Tag[],
  priorityTags: Tag[] = [],
): DataTableColumn<Schedule>[] {
  return [
    { key: "title", header: "标题", width: "w-52" },
    {
      key: "startTime",
      header: "日期",
      width: "w-30",
      render: (item) => formatDate(new Date(item.startTime)),
    },
    {
      key: "time",
      header: "时间",
      width: "w-25",
      render: (item) =>
        `${formatTime(new Date(item.startTime))}-${formatTime(new Date(item.endTime))}`,
    },
    { key: "location", header: "地点", width: "w-30" },
    {
      key: "statusTagId",
      header: "状态",
      width: "w-20",
      render: (item) => {
        if (!item.statusTagId) {
          return <span className="text-muted-foreground">-</span>;
        }
        const statusTag = tags.find((t) => t.id === item.statusTagId);
        if (!statusTag) {
          return <span className="text-muted-foreground">-</span>;
        }
        const color = getColorValue(statusTag.color);
        return (
          <Badge
            variant="outline"
            style={{
              backgroundColor: `${color}15`,
              color: color,
              borderColor: `${color}30`,
            }}
          >
            {statusTag.name}
          </Badge>
        );
      },
    },
    {
      key: "priorityTagId",
      header: "优先级",
      width: "w-20",
      render: (item) => {
        if (!item.priorityTagId) {
          return <span className="text-muted-foreground">-</span>;
        }
        const priorityTag = priorityTags.find((t) => t.id === item.priorityTagId);
        if (!priorityTag) {
          return <span className="text-muted-foreground">-</span>;
        }
        const color = getColorValue(priorityTag.color);
        return (
          <Badge
            variant="outline"
            style={{
              backgroundColor: `${color}15`,
              color: color,
              borderColor: `${color}30`,
            }}
          >
            {priorityTag.name}
          </Badge>
        );
      },
    },
    {
      key: "detailCount",
      header: "明细",
      width: "w-16",
      render: (item) => {
        const count = item.detailCount ?? 0;
        return count > 0 ? (
          <span className="font-medium">{count}</span>
        ) : (
          <span className="text-muted-foreground">-</span>
        );
      },
    },
    {
      key: "tags",
      header: "标签",
      width: "w-48",
      render: (item) => {
        const tagObjects = getScheduleTags(item, categories, tags);
        return <TableTagColumn tags={tagObjects} />;
      },
    },
  ];
}

export function createScheduleRowActions(
  onEdit: (schedule: Schedule) => void,
  onDelete: (schedule: Schedule) => void,
  onView: (schedule: Schedule) => void,
) {
  // eslint-disable-next-line react/display-name
  return (item: Schedule) => (
    <div className="flex items-center gap-1">
      <TableRowAction
        icon={<Eye className="size-3" />}
        label="查看"
        tooltip="查看明细"
        onClick={() => onView(item)}
      />
      <TableRowAction
        icon={<Pencil className="size-3" />}
        label="编辑"
        tooltip="编辑"
        onClick={() => onEdit(item)}
      />
      <TableRowAction
        icon={<Trash2 className="size-3" />}
        label="删除"
        tooltip="删除"
        onClick={() => onDelete(item)}
      />
    </div>
  );
}
