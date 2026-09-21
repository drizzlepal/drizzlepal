"use client";

import { useState, useRef, useMemo, useCallback } from "react";

export interface MultiSelectOption {
  value: string;
  label: string;
  key?: string;
  color?: string;
  group?: string;
}

export interface MultiSelectProps {
  value: string[];
  onValueChange: (value: string[]) => void;
  options: MultiSelectOption[];
  placeholder?: string;
  disabled?: boolean;
  /** Accent color used for chip/selection highlight (default: #6aa0d6) */
  accent?: string;
  /** Exclude a value from the option list (e.g. self id) */
  exclude?: string;
}

export function MultiSelect({
  value,
  onValueChange,
  options,
  placeholder = "搜索并选择…",
  disabled = false,
  accent = "#6aa0d6",
  exclude,
}: MultiSelectProps) {
  const [open, setOpen] = useState(false);
  const [search, setSearch] = useState("");
  const inputRef = useRef<HTMLInputElement>(null);

  const filtered = useMemo(() => {
    const q = search.toLowerCase().trim();
    const list = exclude ? options.filter((o) => o.value !== exclude) : options;
    if (!q) return list;
    return list.filter(
      (o) =>
        o.label.toLowerCase().includes(q) ||
        (o.key || "").toLowerCase().includes(q) ||
        (o.group || "").toLowerCase().includes(q),
    );
  }, [options, search, exclude]);

  const close = useCallback(() => {
    setOpen(false);
    setSearch("");
  }, []);

  const toggle = useCallback(
    (optValue: string) => {
      onValueChange(
        value.includes(optValue)
          ? value.filter((v) => v !== optValue)
          : [...value, optValue],
      );
    },
    [value, onValueChange],
  );

  return (
    <div style={{ position: "relative" }}>
      <div
        onClick={() => {
          if (disabled) return;
          setOpen(true);
          setTimeout(() => inputRef.current?.focus(), 50);
        }}
        style={{
          display: "flex",
          flexWrap: "wrap",
          gap: 4,
          padding: "0.375rem 0.5rem",
          minHeight: "var(--control-h-sm)",
          border: "0.0625rem solid var(--border)",
          borderRadius: "var(--radius-sm)",
          cursor: disabled ? "not-allowed" : "text",
          background: "var(--bg)",
          boxShadow: "var(--shadow-press)",
          opacity: disabled ? 0.5 : 1,
        }}
      >
        {value.map((v) => {
            const opt = options.find((o) => o.value === v);
            const chipColor = opt?.color || accent;
            return (
              <span
                key={v}
                style={{
                  display: "inline-flex",
                  alignItems: "center",
                  gap: 3,
                  padding: "0.0625rem 0.375rem",
                  borderRadius: 99,
                  fontSize: 11,
                  background: `${chipColor}1e`,
                  color: chipColor,
                  border: `0.0625rem solid ${chipColor}3d`,
                }}
              >
                {opt?.color && (
                  <span
                    style={{
                      display: "inline-block",
                      width: 6,
                      height: 6,
                      borderRadius: "50%",
                      background: opt.color,
                      flexShrink: 0,
                    }}
                  />
                )}
                {opt?.label || v}
                <span
                  onClick={(e) => {
                    e.stopPropagation();
                    toggle(v);
                  }}
                  style={{
                    cursor: "pointer",
                    fontSize: 13,
                    lineHeight: 1,
                    opacity: 0.7,
                    marginLeft: 1,
                  }}
                >
                  ×
                </span>
              </span>
            );
          })
        }
        <input
          ref={inputRef}
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          onFocus={() => setOpen(true)}
          placeholder={placeholder}
          style={{
            border: "none",
            outline: "none",
            background: "transparent",
            fontSize: 12,
            minWidth: 80,
            flex: 1,
            fontFamily: "inherit",
            color: "var(--text)",
          }}
        />
      </div>
      {open && (
        <>
          <div
            style={{ position: "fixed", inset: 0, zIndex: 99 }}
            onClick={close}
          />
          <div
            style={{
              position: "absolute",
              top: "100%",
              left: 0,
              right: 0,
              zIndex: 100,
              marginTop: 4,
              background: "var(--bg)",
              border: "0.0625rem solid var(--border)",
              borderRadius: "var(--radius-sm)",
              boxShadow: "var(--shadow-glass)",
              maxHeight: 220,
              overflowY: "auto",
            }}
          >
            {filtered.length === 0 ? (
              <div
                style={{
                  padding: "0.625rem 0.75rem",
                  fontSize: 12,
                  color: "var(--text-muted)",
                }}
              >
                无匹配结果
              </div>
            ) : filtered.map((opt, idx) => {
              const sel = value.includes(opt.value);
              const optAccent = opt.color || accent;
              const prev = idx > 0 ? filtered[idx - 1] : null;
              const showHeader = opt.group !== undefined && (!prev || prev.group !== opt.group);
              return (
                <div key={opt.value}>
                  {showHeader && (
                    <div
                      style={{
                        padding: "0.375rem 0.75rem 0.125rem",
                        fontSize: 10,
                        fontWeight: 700,
                        color: "var(--text-muted)",
                        textTransform: "uppercase",
                        letterSpacing: "0.05em",
                      }}
                    >
                      {opt.group}
                    </div>
                  )}
                  <div
                    onClick={() => toggle(opt.value)}
                    style={{
                      display: "flex",
                      alignItems: "center",
                      gap: 8,
                      padding: "0.4375rem 0.75rem",
                      cursor: "pointer",
                      fontSize: 13,
                      background: sel
                        ? `${optAccent}14`
                        : "transparent",
                      color: sel ? optAccent : "var(--text)",
                      transition: "background 0.1s",
                    }}
                    onMouseEnter={(e) => {
                      if (!sel)
                        e.currentTarget.style.background =
                          "color-mix(in srgb, var(--text) 5%, transparent)";
                    }}
                    onMouseLeave={(e) => {
                      if (!sel)
                        e.currentTarget.style.background = "transparent";
                    }}
                  >
                    <span
                      style={{
                        width: 16,
                        height: 16,
                        borderRadius: 3,
                        display: "inline-flex",
                        alignItems: "center",
                        justifyContent: "center",
                        fontSize: 11,
                        fontWeight: 700,
                        border: sel
                          ? `0.0625rem solid ${optAccent}`
                          : "0.0625rem solid var(--border)",
                        background: sel ? optAccent : "transparent",
                        color: sel ? "#fff" : "transparent",
                        transition: "all 0.15s",
                        flexShrink: 0,
                      }}
                    >
                      {sel ? "✓" : ""}
                    </span>
                    {opt.color && (
                      <span
                        style={{
                          display: "inline-block",
                          width: 8,
                          height: 8,
                          borderRadius: "50%",
                          background: opt.color,
                          flexShrink: 0,
                        }}
                      />
                    )}
                    <span style={{ flex: 1, minWidth: 0, overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>
                      {opt.label}
                    </span>
                    {opt.key && (
                      <span
                        style={{
                          fontSize: 10,
                          color: "var(--text-muted)",
                          fontFamily: "monospace",
                          flexShrink: 0,
                        }}
                      >
                        {opt.key}
                      </span>
                    )}
                  </div>
                  </div>
                );
              })
            }
          </div>
        </>
      )}
    </div>
  );
}
