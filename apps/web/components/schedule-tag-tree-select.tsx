"use client";

import { useState, useEffect } from "react";
import { TagTreeSelect, type TagTreeSelectProps } from "./tag-tree-select";
import { getScheduleSettings } from "@/lib/settings-api";
import { fetchTagCategories } from "@/lib/tag-api";

export interface ScheduleTagTreeSelectProps extends Omit<TagTreeSelectProps, "allowedCategoryIds"> {
  value: string[];
  onChange: (value: string[]) => void;
  placeholder?: string;
  disabled?: boolean;
  /**
   * 是否懒加载标签
   * @default true - 只加载分类，点击分类时懒加载标签
   * @false - 直接加载整个标签树（分类 + 标签）
   */
  lazyLoad?: boolean;
  /**
   * 是否强制刷新缓存
   * @default false - 使用缓存数据（如果已加载）
   * @true - 强制重新请求数据
   */
  forceRefresh?: boolean;
}



/**
 * 日程标签树形选择器组件
 * - 基于 TagTreeSelect 封装
 * - 内部获取 schedule settings 和 tag categories
 * - 直接传递给 TagTreeSelect 组件
 * - 每次挂载都重新请求数据
 */
export function ScheduleTagTreeSelect({
  value,
  onChange,
  placeholder = "选择标签或类别（可多选）",
  disabled = false,
  lazyLoad = true,
  forceRefresh: _forceRefresh,
}: ScheduleTagTreeSelectProps) {
  const [loading, setLoading] = useState(true);
  const [allowedCategoryIds, setAllowedCategoryIds] = useState<string[] | undefined>(undefined);

  // 内部获取 schedule settings 获取允许的分类
  useEffect(() => {
    async function loadAllowedCategories() {
      // 每次都重新请求数据
      try {
        const settings = await getScheduleSettings();
        const rawIds = settings.allowedTagCategoryIds;
        if (rawIds && rawIds.length > 0) {
          const ids = Array.isArray(rawIds) ? rawIds : (rawIds as string).split(",").filter(Boolean);
          setAllowedCategoryIds(ids);
        } else {
          // 如果没有配置 allowedTagCategoryIds，则获取所有分类
          const catRes = await fetchTagCategories({ pageSize: 100 });
          const ids = (catRes.data || []).map((cat) => cat.id);
          setAllowedCategoryIds(ids);
        }
      } catch (error) {
        console.error("Failed to fetch schedule settings:", error);
        // 出错时设置为 undefined，让 TagTreeSelect 加载所有分类
        setAllowedCategoryIds(undefined);
      } finally {
        setLoading(false);
      }
    }
    loadAllowedCategories();
  }, []);

  if (loading) {
    return (
      <div className="h-10 w-full animate-pulse rounded-md border bg-muted"></div>
    );
  }

  return (
    <TagTreeSelect
      value={value}
      onChange={onChange}
      placeholder={placeholder}
      disabled={disabled}
      allowedCategoryIds={allowedCategoryIds}
      lazyLoad={lazyLoad}
    />
  );
}
