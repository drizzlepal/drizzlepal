// Markdown 正文的展示样式（GitHub 风）+ highlight.js 明暗两套配色。
//
// 抽成独立模块是因为现在有两处消费方：
// - markdown-content.tsx（服务端渲染正文，文章页/博客页用）
// - markdown-preview.tsx（客户端实时预览，后台编辑器用）
// 两边必须是同一份样式，否则「预览」和「发布后」长得不一样。

const baseStyles = `
  .markdown-body {
    font-size: 0.875rem;
    line-height: 1.7;
    color: #24292e;
    overflow-wrap: break-word;
  }
  .markdown-body > :first-child { margin-top: 0; }
  .markdown-body > :last-child { margin-bottom: 0; }
  .markdown-body h1 { font-size: 1.75em; font-weight: 700; margin: 1em 0 0.6em; border-bottom: 0.0625rem solid #eaecef; padding-bottom: 0.3em; }
  .markdown-body h2 { font-size: 1.4em; font-weight: 700; margin: 1.1em 0 0.55em; border-bottom: 0.0625rem solid #eaecef; padding-bottom: 0.3em; }
  .markdown-body h3 { font-size: 1.2em; font-weight: 600; margin: 1em 0 0.5em; }
  .markdown-body h4 { font-size: 1.05em; font-weight: 600; margin: 1em 0 0.5em; }
  .markdown-body h5 { font-size: 0.95em; font-weight: 600; margin: 1em 0 0.5em; }
  .markdown-body h6 { font-size: 0.875em; font-weight: 600; margin: 1em 0 0.5em; color: #6a737d; }
  .markdown-body p { margin: 0 0 1rem; }
  .markdown-body a { color: #0969da; text-decoration: none; }
  .markdown-body a:hover { text-decoration: underline; }
  .markdown-body strong { font-weight: 600; }
  .markdown-body em { font-style: italic; }
  .markdown-body del { text-decoration: line-through; }
  .markdown-body code { padding: 0.2em 0.4em; margin: 0; font-size: 0.85em; background-color: rgba(27,31,35,0.06); border-radius: 0.3125rem; font-family: var(--font-mono), ui-monospace, SFMono-Regular, Menlo, Consolas, monospace; }
  .markdown-body pre { padding: 1rem 1.125rem; overflow: auto; font-size: 0.8rem; line-height: 1.55; background-color: #f6f8fa; border-radius: 0.5rem; margin: 0 0 1rem; }
  .markdown-body pre code { padding: 0; margin: 0; background-color: transparent; border-radius: 0; font-size: 100%; }
  .markdown-body ul, .markdown-body ol { padding-left: 1.5em; margin: 0 0 1rem; }
  .markdown-body li + li { margin-top: 0.25em; }
  .markdown-body li > p { margin-bottom: 0.5rem; }
  .markdown-body ul.task-list { list-style: none; padding-left: 0.125rem; }
  .markdown-body .task-list-item { display: flex; align-items: flex-start; gap: 0.5rem; }
  .markdown-body .task-list-item input[type="checkbox"] { margin-top: 0.25em; accent-color: #0969da; cursor: default; }
  .markdown-body blockquote { padding: 0.125rem 0 0.125rem 1em; color: #57606a; border-left: 0.25em solid #d0d7de; margin: 0 0 1rem; }
  .markdown-body blockquote p { margin-bottom: 0.25rem; }
  .markdown-body hr { height: 0.125rem; padding: 0; margin: 1.5rem 0; background-color: #d0d7de; border: 0; }
  .markdown-body table { border-collapse: collapse; width: 100%; margin: 0 0 1rem; display: block; overflow-x: auto; }
  .markdown-body table th, .markdown-body table td { padding: 0.375rem 0.875rem; border: 0.0625rem solid #d0d7de; }
  .markdown-body table th { font-weight: 600; background-color: #f6f8fa; }
  .markdown-body table tr:nth-child(2n) { background-color: #f6f8fa; }
  .markdown-body img { max-width: 100%; height: auto; border-radius: 0.375rem; cursor: zoom-in; }
  /* 代码块横向滚动条：亮色浅灰底（#f6f8fa）配深灰半透明滑块，
     与页面全局滚动条的浅色样式区分开，避免深色代码块上出现突兀的浅色条。 */
  .markdown-body pre { scrollbar-width: thin; scrollbar-color: rgba(9,30,66,0.25) transparent; }
  .markdown-body pre::-webkit-scrollbar { height: 0.375rem; }
  .markdown-body pre::-webkit-scrollbar-thumb { background: rgba(9,30,66,0.25); border-radius: 0.1875rem; }
  .markdown-body pre::-webkit-scrollbar-track { background: transparent; }
`;

const darkStyles = `
  .markdown-body.dark { color: #d1d9e0; }
  .markdown-body.dark h1, .markdown-body.dark h2 { border-bottom-color: #30363d; }
  .markdown-body.dark h6 { color: #8d99a6; }
  .markdown-body.dark a { color: #58a6ff; }
  .markdown-body.dark code { background-color: rgba(110,118,129,0.4); }
  .markdown-body.dark pre { background-color: #161b22; }
  /* 块级代码不能吃到行内代码的浅色底：.markdown-body.dark code (0,2,1) 的权重高于
     .markdown-body pre code (0,1,2)，不覆盖的话 pre 里会叠出 #393f48 的底色，
     语法高亮的红色（#ff7b72）对比度掉到 4.21，注释（#8d99a6）掉到 3.66，双双不达 4.5。 */
  .markdown-body.dark pre code { background-color: transparent; }
  .markdown-body.dark blockquote { color: #8d99a6; border-left-color: #30363d; }
  .markdown-body.dark hr { background-color: #30363d; }
  .markdown-body.dark table th, .markdown-body.dark table td { border-color: #30363d; }
  .markdown-body.dark table th { background-color: #161b22; }
  .markdown-body.dark table tr:nth-child(2n) { background-color: #161b22; }
  .markdown-body.dark .task-list-item input[type="checkbox"] { accent-color: #58a6ff; }
  /* 暗色代码块（#161b22 深底）滚动条改用浅灰半透明，全局浅色滚动条在深底上很突兀。 */
  .markdown-body.dark pre { scrollbar-color: rgba(110,118,129,0.4) transparent; }
  .markdown-body.dark pre::-webkit-scrollbar-thumb { background: rgba(110,118,129,0.4); }
`;

const lightCodeStyles = `
  .markdown-body .hljs-comment, .markdown-body .hljs-quote { color: #6a737d; font-style: italic; }
  .markdown-body .hljs-keyword, .markdown-body .hljs-selector-tag, .markdown-body .hljs-meta, .markdown-body .hljs-doctag { color: #cf222e; }
  .markdown-body .hljs-string, .markdown-body .hljs-attr, .markdown-body .hljs-regexp, .markdown-body .hljs-addition { color: #0a3069; }
  .markdown-body .hljs-number, .markdown-body .hljs-literal, .markdown-body .hljs-symbol, .markdown-body .hljs-bullet { color: #0550ae; }
  .markdown-body .hljs-title, .markdown-body .hljs-title.function_, .markdown-body .hljs-section { color: #8250df; }
  .markdown-body .hljs-title.class_, .markdown-body .hljs-type { color: #0550ae; }
  .markdown-body .hljs-built_in, .markdown-body .hljs-variable.language_ { color: #953800; }
  .markdown-body .hljs-variable, .markdown-body .hljs-template-variable, .markdown-body .hljs-params { color: #24292e; }
  .markdown-body .hljs-attribute, .markdown-body .hljs-property { color: #0550ae; }
  .markdown-body .hljs-name, .markdown-body .hljs-tag { color: #116329; }
  .markdown-body .hljs-selector-id, .markdown-body .hljs-selector-class { color: #8250df; }
  .markdown-body .hljs-emphasis { font-style: italic; }
  .markdown-body .hljs-strong { font-weight: 600; }
  .markdown-body .hljs-deletion { color: #82071e; }
  .markdown-body .hljs-link, .markdown-body .hljs-link:hover { text-decoration: underline; }
`;

const darkCodeStyles = `
  .markdown-body.dark .hljs-comment, .markdown-body.dark .hljs-quote { color: #8d99a6; font-style: italic; }
  .markdown-body.dark .hljs-keyword, .markdown-body.dark .hljs-selector-tag, .markdown-body.dark .hljs-meta, .markdown-body.dark .hljs-doctag { color: #ff7b72; }
  .markdown-body.dark .hljs-string, .markdown-body.dark .hljs-attr, .markdown-body.dark .hljs-regexp, .markdown-body.dark .hljs-addition { color: #a5d6ff; }
  .markdown-body.dark .hljs-number, .markdown-body.dark .hljs-literal, .markdown-body.dark .hljs-symbol, .markdown-body.dark .hljs-bullet { color: #79c0ff; }
  .markdown-body.dark .hljs-title, .markdown-body.dark .hljs-title.function_, .markdown-body.dark .hljs-section { color: #d2a8ff; }
  .markdown-body.dark .hljs-title.class_, .markdown-body.dark .hljs-type { color: #79c0ff; }
  .markdown-body.dark .hljs-built_in, .markdown-body.dark .hljs-variable.language_ { color: #ffa657; }
  .markdown-body.dark .hljs-variable, .markdown-body.dark .hljs-template-variable, .markdown-body.dark .hljs-params { color: #ffa657; }
  .markdown-body.dark .hljs-attribute, .markdown-body.dark .hljs-property { color: #79c0ff; }
  .markdown-body.dark .hljs-name, .markdown-body.dark .hljs-tag { color: #7ee787; }
  .markdown-body.dark .hljs-selector-id, .markdown-body.dark .hljs-selector-class { color: #d2a8ff; }
  .markdown-body.dark .hljs-emphasis { font-style: italic; }
  .markdown-body.dark .hljs-strong { font-weight: 600; }
  .markdown-body.dark .hljs-deletion { color: #ffa198; }
  .markdown-body.dark .hljs-link, .markdown-body.dark .hljs-link:hover { text-decoration: underline; }
`;

/**
 * 暗色样式的「自动」版本：把 `.markdown-body.dark …` 改写成 `.dark .markdown-body …`。
 *
 * <p>服务端渲染时如果拿不到主题（例如博客页没读 cookie），就没法在 class 上写 dark；
 * 而根节点的主题脚本在首帧前已经把 `html.dark` 设好了，所以靠祖先选择器一样能对上，
 * 不会出现「服务端渲染亮色、客户端闪成暗色」。</p>
 */
const autoDarkStyles = (darkStyles + darkCodeStyles).replaceAll(".markdown-body.dark", ".dark .markdown-body");

/** 合并后的完整样式表（light + dark + 代码高亮两套），主题已知时用。 */
export const markdownStyles = baseStyles + lightCodeStyles + darkStyles + darkCodeStyles;

/** 主题未知时的样式表：暗色靠 `html.dark` 祖先选择器生效。 */
export const markdownStylesAuto = baseStyles + lightCodeStyles + autoDarkStyles;
