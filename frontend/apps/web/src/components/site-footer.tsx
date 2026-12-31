import * as React from "react";

import { headers } from "next/headers";

import { fetchEffectiveSetting } from "@/lib/client/apis/settings-api";
import { CopyrightYear } from "./copyright-year";

/** 网站页脚：所有页面共用，展示备案信息与版权。备案信息从后端系统设置 `site.icp.record` 读取，
 * 支持在系统设置页面中配置修改。客户端 IP 取请求头 `X-Forwarded-For`（代理链中最左侧一跳）。 */

export async function SiteFooter() {
  "use server";

  let icpRecord: string | null = null;
  try {
    const entry = await fetchEffectiveSetting("site.icp.record");
    icpRecord = (entry?.value as string | undefined) ?? null;
  } catch {
    // 备案信息获取失败不影响页脚渲染，降级为空
  }

  const headerList = await headers();
  const forwardedFor = headerList.get("x-forwarded-for");
  const clientIp = forwardedFor ? forwardedFor.split(",")[0]?.trim() ?? "-" : "-";

  return (
    <footer className="border-t border-muted/50 bg-muted/20 px-6 py-4 text-xs text-muted-foreground">
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-2">
        {icpRecord ? (
          <a
            href="https://beian.miit.gov.cn/"
            target="_blank"
            rel="noopener noreferrer"
            className="flex items-center gap-1 hover:underline transition-colors"
          >
            <span className="font-mono">{icpRecord}</span>
          </a>
        ) : (
          <span className="font-mono text-muted-foreground">
            未配置备案信息
          </span>
        )}
        <span>
          © <CopyrightYear /> Drizzlepal. All rights reserved.
        </span>
        <p className="mt-2 md:mt-0">
          IP FROM：<strong className="font-mono">{clientIp}</strong>
        </p>
      </div>
    </footer>
  );
}
