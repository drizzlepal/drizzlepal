import { DataTableColumn } from "@workspace/ui/components/data-table";
import { TableRowAction } from "@workspace/ui/components/table-row-action";
import { Badge } from "@workspace/ui/components/badge";
import { Pencil, Trash2 } from "lucide-react";
import type { Resource, TagCategory, Tag } from "@/lib/models";
import { TableTagColumn } from "@/components/table-tag-column";

export const typeMap: Record<string, string> = {
  tag: "bg-blue-500/10 text-blue-700 border-blue-500/20",
  category: "bg-purple-500/10 text-purple-700 border-purple-500/20",
};

export const typeLabels: Record<string, string> = {
  tag: "标签",
  category: "类别",
};

/**
 * Get display names array for resource's referenceIds
 */
export function getResourceTypeNames(
  resource: Resource,
  categories: TagCategory[],
  tags: Tag[],
): string[] {
  // Get all reference IDs from the resource
  const refIds = resource.referenceIds?.length
    ? resource.referenceIds
    : resource.referenceId
      ? [resource.referenceId]
      : [];

  if (refIds.length === 0) {
    return [typeLabels[resource.type] || ""];
  }

  const names: string[] = [];

  for (const refId of refIds) {
    // Check if it's a category (starts with category ID pattern, not "tag-")
    const isCategory = !refId.startsWith("tag-");
    if (isCategory) {
      const category = categories.find((c) => c.id === refId);
      if (category) {
        names.push(category.name);
      }
    } else {
      // It's a tag (id format: "tag-xxx")
      const tagId = refId.replace("tag-", "");
      const tag = tags.find((t) => t.id === tagId);
      if (tag) {
        names.push(tag.name);
      }
    }
  }

  return names.length > 0 ? names : [typeLabels[resource.type] || ""];
}

/**
 * Get display objects (with color) for resource's referenceIds
 */
export function getResourceTags(
  resource: Resource,
  categories: TagCategory[],
  tags: Tag[],
): (Tag | TagCategory)[] {
  // Get all reference IDs from the resource
  const refIds = resource.referenceIds?.length
    ? resource.referenceIds
    : resource.referenceId
      ? [resource.referenceId]
      : [];

  if (refIds.length === 0) {
    return [];
  }

  const result: (Tag | TagCategory)[] = [];

  for (const refId of refIds) {
    // Check if it's a category (starts with category ID pattern, not "tag-")
    const isCategory = !refId.startsWith("tag-");
    if (isCategory) {
      const category = categories.find((c) => c.id === refId);
      if (category) {
        result.push(category);
      }
    } else {
      // It's a tag (id format: "tag-xxx")
      const tagId = refId.replace("tag-", "");
      const tag = tags.find((t) => t.id === tagId);
      if (tag) {
        result.push(tag);
      }
    }
  }

  return result;
}

/**
 * Create resource columns with tag/category context
 */
export function createResourceColumns(
  categories: TagCategory[],
  tags: Tag[],
): DataTableColumn<Resource>[] {
  return [
    { key: "name", header: "资源名称", width: "w-40" },
    {
      key: "type",
      header: "类型",
      width: "w-48",
      render: (item) => {
        const tagObjects = getResourceTags(item, categories, tags);

        return tagObjects.length > 0 ? (
          <TableTagColumn tags={tagObjects} />
        ) : (
          <Badge variant="outline" className={typeMap[item.type]}>
            {typeLabels[item.type]}
          </Badge>
        );
      },
    },
    { key: "referenceId", header: "引用ID", width: "w-24" },
    { key: "createdAt", header: "创建时间", width: "w-40" },
  ];
}

// Default columns (for backward compatibility)
export const resourceColumns: DataTableColumn<Resource>[] = [
  { key: "name", header: "资源名称", width: "w-40" },
  {
    key: "type",
    header: "类型",
    width: "w-24",
    render: (item) => (
      <Badge variant="outline" className={typeMap[item.type]}>
        {typeLabels[item.type]}
      </Badge>
    ),
  },
  { key: "referenceId", header: "引用ID", width: "w-24" },
  { key: "createdAt", header: "创建时间", width: "w-40" },
];

export function createResourceRowActions(
  onEdit: (resource: Resource) => void,
  onDelete: (resource: Resource) => void,
) {
  // eslint-disable-next-line react/display-name
  return (item: Resource) => (
    <div className="flex items-center gap-1">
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
