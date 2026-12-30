import type { Metadata } from "next";

import { InfiniteCanvas } from "./components/infinite-canvas";

export const metadata: Metadata = {
  title: "无限画布",
};

/**
 * 无限画布：无需认证的共享工具页。
 * 所有访客共用同一份服务端画布内容，图片存入对象存储并支持断点刷新恢复。
 */
export default function CanvasPage() {
  return (
    <div className="h-full w-full">
      <InfiniteCanvas />
    </div>
  );
}
