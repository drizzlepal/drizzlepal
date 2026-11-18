"use client";

// 评论区的懒加载外壳。
//
// CommentList 自带评论线程、点赞、回复、分页，连同 message-api 一起约 51KB（gzip）。
// 文章页首屏根本看不到它（在正文之后），所以：
// 1. 用 next/dynamic 把它切成独立 chunk，不进首屏 JS；
// 2. 滚动到接近视口时才挂载，顺带把首屏的两次评论请求也推到那之后。

import dynamic from "next/dynamic";
import * as React from "react";

const CommentList = dynamic(() => import("@/components/comment-list").then((mod) => mod.CommentList), {
  ssr: false,
  loading: () => (
    <div className="flex flex-col gap-3 py-6" aria-hidden>
      {Array.from({ length: 3 }).map((_, index) => (
        <div key={index} className="h-16 rounded-xl bg-muted/40" />
      ))}
    </div>
  ),
});

export function LazyComments({
  targetType,
  targetId,
}: {
  targetType: "ARTICLE" | "POST" | "VIDEO" | "PRODUCT";
  targetId: string;
}) {
  const ref = React.useRef<HTMLDivElement>(null);
  const [visible, setVisible] = React.useState(false);

  React.useEffect(() => {
    const node = ref.current;
    if (!node || visible) {
      return;
    }
    const observer = new IntersectionObserver(
      (entries) => {
        if (entries.some((entry) => entry.isIntersecting)) {
          setVisible(true);
          observer.disconnect();
        }
      },
      { rootMargin: "400px 0px" },
    );
    observer.observe(node);
    return () => observer.disconnect();
  }, [visible]);

  return (
    <div ref={ref}>
      {visible ? (
        <CommentList targetType={targetType} targetId={targetId} />
      ) : (
        <div className="flex flex-col gap-3 py-6" aria-hidden>
          {Array.from({ length: 3 }).map((_, index) => (
            <div key={index} className="h-16 rounded-xl bg-muted/40" />
          ))}
        </div>
      )}
    </div>
  );
}
