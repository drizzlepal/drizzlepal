"use client";

import * as React from "react";

export interface PageQuery {
  page?: number;
  size?: number;
  keyword?: string;
}

export interface PageResult<T> {
  records: T[];
  total: number;
  page: number;
  size: number;
}

/**
 * Shared paging state for admin list pages: keyword search (debounced),
 * page/size navigation and explicit reload.
 */
export function usePagedQuery<T>(fetcher: (query: PageQuery) => Promise<PageResult<T>>) {
  const [records, setRecords] = React.useState<T[]>([]);
  const [total, setTotal] = React.useState(0);
  const [page, setPage] = React.useState(1);
  const [size, setSize] = React.useState(20);
  const [keywordInput, setKeywordInput] = React.useState("");
  const [keyword, setKeyword] = React.useState("");
  const [loading, setLoading] = React.useState(false);
  const [reloadFlag, setReloadFlag] = React.useState(0);

  const reload = React.useCallback(() => setReloadFlag((flag) => flag + 1), []);

  const onKeywordChange = React.useCallback((value: string) => {
    setKeywordInput(value);
    setPage(1);
  }, []);

  const setPageSize = React.useCallback((nextSize: number) => {
    setSize(nextSize);
    setPage(1);
  }, []);

  React.useEffect(() => {
    const timer = window.setTimeout(() => {
      setKeyword(keywordInput);
    }, 400);
    return () => window.clearTimeout(timer);
  }, [keywordInput]);

  React.useEffect(() => {
    let cancelled = false;
    setLoading(true);
    fetcher({ page, size, keyword: keyword || undefined })
      .then((result) => {
        if (cancelled) return;
        setRecords(result.records);
        setTotal(result.total);
        setPage(result.page);
        setSize(result.size);
      })
      .catch(() => {
        if (cancelled) return;
        setRecords([]);
        setTotal(0);
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [page, size, keyword, reloadFlag, fetcher]);

  return {
    records,
    total,
    page,
    size,
    loading,
    keyword: keywordInput,
    setPage,
    setSize: setPageSize,
    onKeywordChange,
    reload,
  };
}
