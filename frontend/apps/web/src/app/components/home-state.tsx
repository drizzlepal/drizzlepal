"use client";

import * as React from "react";
import Link from "next/link";

/**
 * 首页状态保持（配合 Cache Components 的 Activity 保活）。
 *
 * Activity 保活只保留组件状态与组件内部的 DOM 状态，两类信息天然留在页面外：
 * 1. html 层面的整页滚动位置 —— 不属于任何组件的 DOM，push 导航后必然归零；
 * 2. 首页的搜索/排序/标签筛选 —— 挂在 URL 查询串上，文章页「返回首页」若是
 *    硬编码 "/"，回程查询串就被丢弃。
 *
 * 本文件用 sessionStorage 补齐这两块：
 * - HomeStateTracker（首页挂载）：Activity 隐藏时快照 scrollY 与当前查询串；
 *   重新可见时恢复滚动位置。
 * - BackToHomeLink（文章页挂载）：读取最近一次首页的查询串，带参返回。
 *
 * 滚动快照的「冻结」机制：导航启动后（点击链接即冻结）、页面隐藏期间，
 * Next 会对文档做程序性滚动（如把段容器滚入视口），这些不是用户的阅读
 * 位置，不能进快照。冻结在重新可见时解除；同段内的筛选切换会让 scrollKey
 * 变化、effect 重跑，同样解除。
 */

/** 最近一次首页查询串（"" 或 "?sort=LATEST" 形式），供「返回首页」带参回跳。 */
const HOME_RETURN_URL_KEY = "drizzlepal_home_return_url";

export function HomeStateTracker({
  storageKey,
  homeSearch,
}: {
  /** 滚动位置快照的存储键（含筛选条件，不同筛选视图互不串台）。 */
  storageKey: string;
  /** 当前首页的规范化查询串（"" 表示默认视图）。 */
  homeSearch: string;
}) {
  // 最后一次「用户阅读位置」快照；导航期间冻结，不接受程序性滚动
  const scrollYRef = React.useRef(0);
  const frozenRef = React.useRef(false);
  const hasMountedRef = React.useRef(false);
  const scrollKey = `drizzlepal_scroll:${storageKey}`;

  // 解冻时机统一收口：组件重新可见（effect 重跑）即视为新一轮交互开始
  const unfreeze = React.useCallback(() => {
    frozenRef.current = false;
  }, []);

  React.useEffect(() => {
    const onScroll = () => {
      if (!frozenRef.current) {
        scrollYRef.current = window.scrollY;
      }
    };
    // 点击链接即冻结：导航启动后 Next 的程序性滚动不再污染快照。
    // pointerdown 捕获阶段监听，覆盖事件委托/嵌套元素。
    const onPointerDown = (event: PointerEvent) => {
      const target = event.target;
      if (
        target instanceof Element &&
        target.closest("a[href]")
      ) {
        frozenRef.current = true;
        // 兜底解冻：点击的锚点若未触发导航（外链新开标签页、hash 锚点等），
        // 3 秒后恢复快照；正常导航在隐藏前已完成快照，不受影响。
        window.clearTimeout(unfreezeTimer);
        unfreezeTimer = window.setTimeout(() => {
          frozenRef.current = false;
        }, 3000);
      }
    };
    let unfreezeTimer: number;
    const onPopState = () => {
      // 浏览器前进/后退也是导航，冻结一拍；重跑的 effect 会再解冻
      frozenRef.current = true;
    };
    scrollYRef.current = window.scrollY;
    window.addEventListener("scroll", onScroll, { passive: true });
    window.addEventListener("pointerdown", onPointerDown, true);
    window.addEventListener("popstate", onPopState);
    return () => {
      window.removeEventListener("scroll", onScroll);
      window.removeEventListener("pointerdown", onPointerDown, true);
      window.removeEventListener("popstate", onPopState);
    };
  }, []);

  React.useLayoutEffect(() => {
    if (!hasMountedRef.current) {
      // 首次挂载：视为新会话，清掉旧快照，从顶部开始
      hasMountedRef.current = true;
      frozenRef.current = false;
      try {
        sessionStorage.removeItem(scrollKey);
        sessionStorage.removeItem(HOME_RETURN_URL_KEY);
      } catch {
        // sessionStorage 不可用（隐私模式等）时静默降级：不做保持
      }
      return;
    }

    // Activity 重新可见（或筛选切换后 effect 重跑）：解冻，恢复正常快照
    unfreeze();

    // 恢复离开前的位置（仅 Activity 重显场景；筛选切换时 scrollKey 是新键，
    // 没有旧值，自然跳过）
    let savedY: number | null = null;
    try {
      const raw = sessionStorage.getItem(scrollKey);
      sessionStorage.removeItem(scrollKey);
      savedY = raw === null ? null : Number(raw);
    } catch {
      return;
    }
    if (savedY === null || !Number.isFinite(savedY) || savedY <= 0) {
      return;
    }
    const apply = () => window.scrollTo({ top: savedY!, behavior: "instant" });
    apply();
    // 下一帧补一次：让本次导航自身的置顶逻辑先执行完，再压回原位
    const raf = requestAnimationFrame(apply);
    return () => cancelAnimationFrame(raf);
  }, [scrollKey, unfreeze]);

  // 隐藏/卸载时快照当前状态。cleanup 闭包捕获挂载时的键值，
  // 切换筛选（同段内导航）时旧筛选的快照落在旧 key 上，互不干扰。
  React.useLayoutEffect(() => {
    return () => {
      try {
        sessionStorage.setItem(scrollKey, String(scrollYRef.current));
        sessionStorage.setItem(
          HOME_RETURN_URL_KEY,
          homeSearch ? `?${homeSearch}` : "",
        );
      } catch {
        // 忽略存储异常
      }
    };
  }, [scrollKey, homeSearch]);

  return null;
}

/**
 * 「← 返回首页」链接：带上最近一次首页的查询串（搜索/排序/标签），
 * 让回程恢复同样的筛选视图；没有记录（直接打开文章）时退回纯 "/"。
 */
export function BackToHomeLink({
  className,
  children,
}: {
  className?: string;
  children: React.ReactNode;
}) {
  const [href, setHref] = React.useState("/");

  React.useEffect(() => {
    try {
      const saved = sessionStorage.getItem(HOME_RETURN_URL_KEY);
      if (saved === "" || saved?.startsWith("?")) {
        setHref(saved === "" ? "/" : `/${saved}`);
      }
    } catch {
      // 读取失败保持默认 "/"
    }
  }, []);

  return (
    <Link href={href} className={className}>
      {children}
    </Link>
  );
}
