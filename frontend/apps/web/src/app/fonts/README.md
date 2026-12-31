# 自托管字体

本目录存放自托管的 Geist 字体（latin 子集 woff2），由 `app/layout.tsx` 通过 `next/font/local` 加载。

## 为什么自托管

构建/部署环境通常没有外网直连 `fonts.googleapis.com`，`next/font/google` 会在 build 阶段
请求 Google Fonts 失败，导致构建中断：

```
Error: next/font: error: Failed to fetch Geist from Google Fonts.
```

改为 `next/font/local` + 仓库内字体文件后，构建不再依赖外网。

## 文件来源

| 文件 | 来源 | unicode-range |
|------|------|---------------|
| `geist-latin.woff2` | Geist (Sans) 官方 latin 子集，Google Fonts 分发 | `U+??, U+131, U+152-153, ...` |
| `geist-mono-latin.woff2` | Geist Mono 官方 latin 子集，Google Fonts 分发 | 同上 |

仅包含 latin 子集。中文（CJK）不使用 Geist，由 `--dp-font-family`
（PingFang SC / Microsoft YaHei）兜底，因此无需 CJK 字重文件。

## 许可

Geist 与 Geist Mono 由 Vercel 发布，采用 **SIL Open Font License 1.1**。
允许自托管、嵌入与再分发；再分发时需保留本说明与许可信息。

- https://github.com/vercel/geist-font
- https://openfontlicense.org/
