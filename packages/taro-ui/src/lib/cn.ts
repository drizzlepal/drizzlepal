import { clsx, type ClassValue } from "clsx"

/** 简单 className 合并工具（Taro 场景无需 tailwind-merge） */
export function cn(...inputs: ClassValue[]): string {
  return clsx(inputs)
}