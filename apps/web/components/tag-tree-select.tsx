"use client";

import { useState, useEffect, useMemo, useCallback, useRef } from "react";
import {
  TreeSelectMultiple,
  type TreeNodeData,
} from "@workspace/ui/components/tree-select-multiple";
import type { TagCategory, Tag, TagListResponse } from "@/lib/models";
import { fetchTagCategories, fetchTags, checkTagsExist } from "@/lib/tag-api";
import { getColorValue } from "@workspace/ui/lib/color-utils";

/**
 * 标签分类树形选择器组件
 * - 初始化只加载分类，不加载标签
 * - 支持允许或排除特定分类
 * - 懒加载展开时获取标签
 * - 搜索时使用后端模糊搜索接口
 * - 分类 ID 用原值，标签 ID 用 tag-{id} 格式
 * - 每次挂载都重新请求分类数据
 */
export interface TagTreeSelectProps {
  value: string[];
  onChange: (value: string[]) => void;
  placeholder?: string;
  disabled?: boolean;
  /** 允许的分类 ID 数组，如果设置则只显示这些分类及其下的标签 */
  allowedCategoryIds?: string[];
  /** 排除的分类 ID 数组，这些分类及其下的标签将被隐藏 */
  excludedCategoryIds?: string[];
  /**
   * 是否懒加载标签
   * @default true - 只加载分类，点击分类时懒加载标签
   * @false - 直接加载整个标签树（分类 + 标签）
   */
  lazyLoad?: boolean;
  /** 挂载时验证标签 ID 是否仍然有效 */
  validateOnMount?: boolean;
}

/**
 * 标签分类树形选择器组件
 * - 初始化只加载分类，不加载标签
 * - 支持允许或排除特定分类
 * - 懒加载展开时获取标签
 * - 搜索时使用后端模糊搜索接口
 * - 分类 ID 用原值，标签 ID 用 tag-{id} 格式
 * @param lazyLoad - 是否懒加载标签，默认为 true
 *   - true: 只加载分类，点击分类时懒加载标签
 *   - false: 直接加载整个标签树（分类 + 标签）
 */
export function TagTreeSelect({
  value,
  onChange,
  placeholder = "选择标签或类别（可多选）",
  disabled = false,
  allowedCategoryIds,
  excludedCategoryIds = [],
  lazyLoad = true,
  validateOnMount = false,
}: TagTreeSelectProps) {
  const [categories, setCategories] = useState<TagCategory[]>([]);
  const [tagsMap, setTagsMap] = useState<Map<string, Tag[]>>(new Map());

  // 使用 ref 存储允许/排除的分类 ID，避免因异步更新导致依赖项变化而重复请求
  const allowedCategoryIdsRef = useRef<string[] | undefined>(allowedCategoryIds);
  const excludedCategoryIdsRef = useRef<string[]>(excludedCategoryIds);
  allowedCategoryIdsRef.current = allowedCategoryIds;
  excludedCategoryIdsRef.current = excludedCategoryIds;

  const validateAndFilterTagIds = useCallback(
    async (tagIds: string[]): Promise<string[]> => {
      const categoryIds = new Set(categories.map((c) => c.id));
      const validIds: string[] = [];
      for (const id of tagIds) {
        if (categoryIds.has(id)) { validIds.push(id); }
        else if (id.startsWith("tag-")) { validIds.push(id); }
      }
      const tagIdsOnly = validIds.filter((id) => id.startsWith("tag-")).map((id) => id.replace("tag-", ""));
      if (tagIdsOnly.length > 0) {
        const existingIds = await checkTagsExist(tagIdsOnly);
        const existingIdSet = new Set(existingIds);
        return validIds.filter((id) => {
          if (id.startsWith("tag-")) return existingIdSet.has(id.replace("tag-", ""));
          return true;
        });
      }
      return validIds;
    },
    [categories],
  );

  useEffect(() => {
    if (lazyLoad) {
      // 懒加载模式：只加载分类
      fetchTagCategories({ pageSize: 100 })
        .then((catRes: TagListResponse) => {
          const cats = catRes.data || [];
          setCategories(cats as TagCategory[]);
        })
        .catch((error: unknown) => {
          console.error("Failed to load categories:", error);
        });
    } else {
      // 非懒加载模式：同时加载分类和标签
      // 使用 ref 获取最新值，避免因依赖项变化导致重复请求
      const currentAllowedIds = allowedCategoryIdsRef.current;
      const currentExcludedIds = excludedCategoryIdsRef.current;

      Promise.all([
        fetchTagCategories({ pageSize: 100 }),
        // 获取所有标签，不指定分类
        fetchTags({ pageSize: 500 }),
      ])
        .then(([catRes, tagRes]) => {
          const cats = (catRes.data || []) as TagCategory[];
          setCategories(cats);

          // 按分类整理标签
          const map = new Map<string, Tag[]>();
          const allTags = (tagRes.data || []) as Tag[];

          // 优先使用 allowedCategoryIds 过滤
          let filteredTags = allTags;
          if (currentAllowedIds && currentAllowedIds.length > 0) {
            const allowedSet = new Set(currentAllowedIds);
            filteredTags = allTags.filter(
              (tag) => allowedSet.has(tag.categoryId || ""),
            );
          } else if (currentExcludedIds && currentExcludedIds.length > 0) {
            const excludedSet = new Set(currentExcludedIds);
            filteredTags = allTags.filter(
              (tag) => !excludedSet.has(tag.categoryId || ""),
            );
          }

          filteredTags.forEach((tag) => {
            const catId = tag.categoryId || "";
            const existing = map.get(catId) || [];
            map.set(catId, [...existing, tag]);
          });

          setTagsMap(map);
        })
        .catch((error: unknown) => {
          console.error("Failed to load categories and tags:", error);
        });
    }
  }, [lazyLoad]);

  useEffect(() => {
    if (validateOnMount && categories.length > 0 && value.length > 0) {
      validateAndFilterTagIds(value).then((validIds) => {
        if (validIds.length !== value.length) onChange(validIds);
      });
    }
  }, [categories, validateOnMount, value, validateAndFilterTagIds, onChange]);

  // 辅助函数：使用缓存的分类数据加载标签
  const loadTagsWithCache = useCallback(
    (cachedCategories: TagCategory[]) => {
      const currentAllowedIds = allowedCategoryIdsRef.current;
      const currentExcludedIds = excludedCategoryIdsRef.current;

      fetchTags({ pageSize: 500 })
        .then((tagRes) => {
          const map = new Map<string, Tag[]>();
          const allTags = (tagRes.data || []) as Tag[];

          // 优先使用 allowedCategoryIds 过滤
          let filteredTags = allTags;
          if (currentAllowedIds && currentAllowedIds.length > 0) {
            const allowedSet = new Set(currentAllowedIds);
            filteredTags = allTags.filter(
              (tag) => allowedSet.has(tag.categoryId || ""),
            );
          } else if (currentExcludedIds && currentExcludedIds.length > 0) {
            const excludedSet = new Set(currentExcludedIds);
            filteredTags = allTags.filter(
              (tag) => !excludedSet.has(tag.categoryId || ""),
            );
          }

          filteredTags.forEach((tag) => {
            const catId = tag.categoryId || "";
            const existing = map.get(catId) || [];
            map.set(catId, [...existing, tag]);
          });

          setTagsMap(map);
        })
        .catch((error: unknown) => {
          console.error("Failed to load tags:", error);
        });
    },
    [],
  );

  // 优先使用 allowedCategoryIds，如果设置则只显示允许的分类
  // 否则使用 excludedCategoryIds 排除指定分类
  const filteredCategories = useMemo(() => {
    if (allowedCategoryIds && allowedCategoryIds.length > 0) {
      const allowedSet = new Set(allowedCategoryIds);
      return categories.filter(
        (cat) =>
          allowedSet.has(cat.id) ||
          (cat.parentId && allowedSet.has(cat.parentId)),
      );
    }
    if (excludedCategoryIds.length === 0) {
      return categories;
    }
    const excludedSet = new Set(excludedCategoryIds);
    return categories.filter(
      (cat) =>
        !excludedSet.has(cat.id) &&
        (!cat.parentId || !excludedSet.has(cat.parentId)),
    );
  }, [categories, allowedCategoryIds, excludedCategoryIds]);

  const treeData = useMemo((): TreeNodeData[] => {
    return filteredCategories.map((cat) => {
      // 如果 lazyLoad 为 false，则预加载标签作为子节点
      const children = lazyLoad
        ? undefined
        : (tagsMap.get(cat.id) || []).map((tag) => ({
            id: `tag-${tag.id}`,
            name: tag.name,
            parentId: cat.id,
            color: getColorValue(tag.color),
            data: { tagId: tag.id, isCategory: false },
          }));

      return {
        id: cat.id,
        name: cat.name,
        parentId: cat.parentId,
        color: getColorValue(cat.color),
        data: { tagId: cat.id, isCategory: true },
        // 懒加载模式下标记有子节点，触发动态加载
        // 非懒加载模式下，如果有子标签则设置为 children，否则标记 hasChildren
        ...(lazyLoad
          ? { hasChildren: true }
          : children && children.length > 0
            ? { children }
            : { hasChildren: true }),
      };
    });
  }, [filteredCategories, lazyLoad, tagsMap]);

  const loadChildren = useCallback(
    async (nodeId: string): Promise<TreeNodeData[]> => {
      const tags = await fetchTags({ categoryId: nodeId, pageSize: 500 });
      let tagList = (tags.data || []) as Tag[];

      // 优先使用 allowedCategoryIds 过滤
      if (allowedCategoryIds && allowedCategoryIds.length > 0) {
        const allowedSet = new Set(allowedCategoryIds);
        tagList = tagList.filter(
          (tag) => allowedSet.has(tag.categoryId || ""),
        );
      } else if (excludedCategoryIds.length > 0) {
        // 否则使用 excludedCategoryIds 排除
        const excludedSet = new Set(excludedCategoryIds);
        tagList = tagList.filter(
          (tag) => !excludedSet.has(tag.categoryId || ""),
        );
      }

      return tagList.map((tag) => ({
        id: `tag-${tag.id}`,
        name: tag.name,
        parentId: nodeId,
        color: getColorValue(tag.color),
        data: { tagId: tag.id, isCategory: false },
      }));
    },
    [allowedCategoryIds, excludedCategoryIds],
  );

  const handleSearch = useCallback(
    async (query: string): Promise<TreeNodeData[]> => {
      const tags = await fetchTags({ keyword: query, pageSize: 50 });
      let tagList = (tags.data || []) as Tag[];

      // 优先使用 allowedCategoryIds 过滤
      if (allowedCategoryIds && allowedCategoryIds.length > 0) {
        const allowedSet = new Set(allowedCategoryIds);
        tagList = tagList.filter(
          (tag) => allowedSet.has(tag.categoryId || ""),
        );
      } else if (excludedCategoryIds.length > 0) {
        // 否则使用 excludedCategoryIds 排除
        const excludedSet = new Set(excludedCategoryIds);
        tagList = tagList.filter(
          (tag) => !excludedSet.has(tag.categoryId || ""),
        );
      }

      return tagList.map((tag) => ({
        id: `tag-${tag.id}`,
        name: tag.name,
        parentId: tag.categoryId || "",
        color: getColorValue(tag.color),
        data: { tagId: tag.id, isCategory: false },
      }));
    },
    [allowedCategoryIds, excludedCategoryIds],
  );

  return (
    <TreeSelectMultiple
      data={treeData}
      value={value}
      onValueChange={onChange}
      placeholder={placeholder}
      getLabel={(node) => node.name}
      loadChildren={loadChildren}
      onSearch={handleSearch}
      disabled={disabled}
      className="w-full"
    />
  );
}