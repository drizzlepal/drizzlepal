"use client"

import { useEffect, useState } from "react"
import Link from "next/link"
import { ArrowLeft } from "lucide-react"

/**
 * 返回内容列表的链接，根据来源页面决定跳转目标：
 * - 从内容管理页（/contents 或 /contents/...）打开 → 返回内容管理 /contents
 * - 从首页（/）、分享链接（/share/[token]）、直接访问等其他情况 → 返回首页 /
 */
export function ContentReturnLink() {
  const [returnUrl, setReturnUrl] = useState("/")

  useEffect(() => {
    const ref = document.referrer || ""
    try {
      const refUrl = new URL(ref)
      const refPath = refUrl.pathname
      if (refPath === "/contents" || refPath.startsWith("/contents/")) {
        setReturnUrl("/contents")
      } else {
        setReturnUrl("/")
      }
    } catch {
      setReturnUrl("/")
    }
  }, [])

  return (
    <Link
      href={returnUrl}
      className="inline-flex items-center gap-1 text-sm text-muted-foreground hover:text-foreground hover:underline"
    >
      <ArrowLeft className="size-3" /> 返回内容列表
    </Link>
  )
}
