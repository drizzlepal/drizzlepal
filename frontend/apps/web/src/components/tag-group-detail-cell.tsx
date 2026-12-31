"use client";

import { TagGroup } from "@workspace/business-ui/components/tag-group";
import {
  Tooltip,
  TooltipContent,
  TooltipTrigger,
} from "@workspace/ui/components/tooltip";

interface TagGroupDetailCellProps {
  tags: { name: string }[];
  max?: number;
  className?: string;
  onOpen: () => void;
}

/**
 * 表格内「标签组 + 点击查看详情」单元格内容。
 * hover 显示 tooltip「点击查看详情」，点击（含 +N 角标）交给 onOpen 打开抽屉。
 */
export function TagGroupDetailCell({
  tags,
  max = 3,
  className,
  onOpen,
}: TagGroupDetailCellProps) {
  return (
    <Tooltip>
      <TooltipTrigger asChild>
        <div className="cursor-pointer" onClick={onOpen}>
          <TagGroup
            tags={tags}
            max={max}
            className={className}
            onOverflowClick={onOpen}
          />
        </div>
      </TooltipTrigger>
      <TooltipContent>点击查看详情</TooltipContent>
    </Tooltip>
  );
}
