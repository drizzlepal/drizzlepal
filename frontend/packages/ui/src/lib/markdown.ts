type TokenType =
  | "heading"
  | "paragraph"
  | "codeBlock"
  | "list"
  | "taskList"
  | "listItem"
  | "blockquote"
  | "hr"
  | "table"
  | "link"
  | "image";

interface Token {
  type: TokenType;
  content: string;
  level?: number;
  /** 标题锚点 id（slug 化并去重），用于文章大纲导航。 */
  id?: string;
  language?: string;
  items?: string[];
  ordered?: boolean;
  tasks?: { checked: boolean; text: string }[];
  align?: ("left" | "center" | "right")[];
  src?: string;
  alt?: string;
  href?: string;
}

function escapeHtml(text: string): string {
  return text
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#039;");
}

function convertImageUrl(url: string): string {
  // Already a full URL, data URL, blob URL, or site-relative path - pass through
  if (
    url.startsWith("http://") ||
    url.startsWith("https://") ||
    url.startsWith("data:") ||
    url.startsWith("blob:") ||
    // 站内相对路径直接使用（如内容附件公开直链 /api/contents/<id>/attachments/<aid>/raw）
    url.startsWith("/")
  ) {
    return url;
  }
  // Convert bucket-style relative path to proxy URL
  // e.g., drizzlepal-content/files/xxx.png -> /api/files/proxy/drizzlepal-content/files/xxx.png
  return `/api/files/proxy/${url}`;
}

function parseInline(text: string): string {
  let result = escapeHtml(text);

  result = result.replace(/\\`\\`\\`(\w*)\n([\s\S]*?)\\`\\`\\`/g, (_, lang, code) => {
    return `<pre><code class="language-${lang}">${code.trim()}</code></pre>`;
  });

  result = result.replace(/`([^`]+)`/g, '<code class="inline">$1</code>');

  result = result.replace(/\*\*\*(.+?)\*\*\*/g, "<strong><em>$1</em></strong>");
  result = result.replace(/\*\*(.+?)\*\*/g, "<strong>$1</strong>");
  result = result.replace(/\*(.+?)\*/g, "<em>$1</em>");
  result = result.replace(/~~(.+?)~~/g, "<del>$1</del>");

  result = result.replace(/!\[([^\]]*)\]\(([^)]+)\)/g, (_, alt, url) => {
    return `<img src="${convertImageUrl(url)}" alt="${alt}" class="markdown-image" loading="lazy" />`;
  });
  result = result.replace(/\[([^\]]+)\]\(([^)]+)\)/g, '<a href="$2">$1</a>');

  return result;
}

/**
 * 标题 slug 化：去掉行内标记与链接语法，保留字母（含中文）、数字、空格、连字符，
 * 空格折叠为连字符。全标点标题（如纯符号）回退为 "heading"。
 */
function slugifyHeading(text: string): string {
  const slug = text
    .replace(/\[([^\]]*)\]\([^)]*\)/g, "$1") // 链接只保留文字
    .replace(/[*_`~]/g, "") // 去掉行内加粗/斜体/代码/删除线标记
    .trim()
    .toLowerCase()
    .replace(/[^\p{L}\p{N}\s-]/gu, "")
    .replace(/\s+/g, "-");
  return slug || "heading";
}

function parseBlock(code: string): Token[] {
  const lines = code.split("\n");
  const tokens: Token[] = [];
  // 标题 slug 去重计数（parseBlock 每次 parseMarkdown 调用只跑一次，天然按篇重置）。
  const seenSlugs = new Map<string, number>();
  let i = 0;

  while (i < lines.length) {
    const line = lines[i] ?? '';

    if (line.match(/^```/)) {
      const language = line.slice(3).trim();
      const codeLines: string[] = [];
      i++;
      while (i < lines.length && !(lines[i] ?? '').match(/^```/)) {
        codeLines.push(lines[i] ?? '');
        i++;
      }
      tokens.push({
        type: "codeBlock",
        content: codeLines.join("\n"),
        language,
      });
      i++;
      continue;
    }

    if (line.match(/^#{1,6}\s/)) {
      const match = line.match(/^(#{1,6})\s+(.*)/);
      if (match?.[1] && match?.[2]) {
        const base = slugifyHeading(match[2]);
        const seen = seenSlugs.get(base) ?? 0;
        seenSlugs.set(base, seen + 1);
        tokens.push({
          type: "heading",
          level: match[1].length,
          content: match[2],
          id: seen === 0 ? base : `${base}-${seen}`,
        });
      }
      i++;
      continue;
    }

    if (line.match(/^[-*+]\s/)) {
      const taskItems: { checked: boolean; text: string }[] = [];
      const plainItems: string[] = [];
      let isTaskList = true;

      while (i < lines.length && (lines[i] ?? '').match(/^[-*+]\s/)) {
        const raw = (lines[i] ?? '').replace(/^[-*+]\s/, "");
        const taskMatch = raw.match(/^\[([ xX])\]\s+(.*)/);
        if (taskMatch) {
          taskItems.push({
            checked: (taskMatch[1] ?? " ").toLowerCase() === "x",
            text: taskMatch[2] ?? "",
          });
          plainItems.push(raw);
        } else {
          isTaskList = false;
          plainItems.push(raw);
        }
        i++;
      }

      if (isTaskList && taskItems.length > 0) {
        tokens.push({ type: "taskList", content: "", tasks: taskItems });
      } else {
        tokens.push({ type: "list", content: "", items: plainItems, ordered: false });
      }
      continue;
    }

    if (line.match(/^\d+\.\s/)) {
      const items: string[] = [];
      while (i < lines.length && (lines[i] ?? '').match(/^\d+\.\s/)) {
        items.push((lines[i] ?? '').replace(/^\d+\.\s/, ""));
        i++;
      }
      tokens.push({ type: "list", content: "", items, ordered: true });
      continue;
    }

    if (line.match(/^>\s/)) {
      const items: string[] = [];
      while (i < lines.length && (lines[i] ?? '').match(/^>\s/)) {
        items.push((lines[i] ?? '').replace(/^>\s/, ""));
        i++;
      }
      tokens.push({ type: "blockquote", content: "", items });
      continue;
    }

    if (line.match(/^---$/) || line.match(/^\*\*\*$/)) {
      tokens.push({ type: "hr", content: "" });
      i++;
      continue;
    }

    if (line.match(/^\|.+/)) {
      const tableLines: string[] = [];
      while (i < lines.length && (lines[i] ?? '').match(/^\|.+/)) {
        tableLines.push(lines[i] ?? '');
        i++;
      }
      const align: ("left" | "center" | "right")[] = [];
      if (tableLines[1] && tableLines[1].match(/^[\s|:|-]+$/)) {
        const cells = tableLines[1].split("|").filter((c) => c.trim());
        cells.forEach((cell) => {
          if (cell.match(/^:-+$/)) align.push("left");
          else if (cell.match(/^-+:$/)) align.push("right");
          else if (cell.match(/^:-+:$/)) align.push("center");
          else align.push("left");
        });
      }
      tokens.push({ type: "table", content: tableLines.join("\n"), align });
      continue;
    }

    if (line.trim()) {
      const paraLines: string[] = [];
      while (i < lines.length && (lines[i] ?? '').trim() && !(lines[i] ?? '').match(/^(#{1,6}\s|[-*+]\s|\d+\.\s|>\s|```|\||---|\*\*\*)/)) {
        paraLines.push(lines[i] ?? '');
        i++;
      }
      if (paraLines.length > 0) {
        tokens.push({ type: "paragraph", content: paraLines.join(" ") });
      }
      continue;
    }

    i++;
  }

  return tokens;
}

function renderToken(token: Token): string {
  switch (token.type) {
    case "heading":
      return `<h${token.level}${token.id ? ` id="${token.id}"` : ""}>${parseInline(token.content)}</h${token.level}>`;

    case "paragraph":
      return `<p>${parseInline(token.content)}</p>`;

    case "codeBlock":
      return `<pre><code class="language-${token.language || ""}">${escapeHtml(token.content)}</code></pre>`;

    case "list": {
      const tag = token.ordered ? "ol" : "ul";
      const listItems = token.items?.map((item) => `<li>${parseInline(item)}</li>`).join("");
      return `<${tag}>${listItems}</${tag}>`;
    }

    case "taskList": {
      const taskItems = token.tasks
        ?.map(
          (task) =>
            `<li class="task-list-item"><input type="checkbox" disabled${task.checked ? " checked" : ""} /><span>${parseInline(task.text)}</span></li>`,
        )
        .join("");
      return `<ul class="task-list">${taskItems}</ul>`;
    }

    case "blockquote": {
      const quoteItems = token.items?.map((item) => `<p>${parseInline(item)}</p>`).join("");
      return `<blockquote>${quoteItems}</blockquote>`;
    }

    case "hr":
      return "<hr />";

    case "table": {
      const tableLines = token.content.split("\n");
      const headerCells = (tableLines[0] ?? '').split("|").filter((c) => c.trim());
      let tableHtml = "<table><thead><tr>";
      headerCells.forEach((cell, idx) => {
        const align = token.align?.[idx] || "left";
        tableHtml += `<th style="text-align:${align}">${parseInline(cell.trim())}</th>`;
      });
      tableHtml += "</tr></thead><tbody>";
      for (let i = 2; i < tableLines.length; i++) {
        const line = tableLines[i] ?? '';
        // 分隔行 = 整行仅由竖线/空格/冒号/短横组成；数据行（含 GFM 常见的 "| cell |" 带空格写法）一律渲染
        if (!line.match(/^[\s|:|-]+$/)) {
          const cells = line.split("|").filter((c) => c.trim());
          tableHtml += "<tr>";
          cells.forEach((cell, idx) => {
            const align = token.align?.[idx] || "left";
            tableHtml += `<td style="text-align:${align}">${parseInline(cell.trim())}</td>`;
          });
          tableHtml += "</tr>";
        }
      }
      tableHtml += "</tbody></table>";
      return tableHtml;
    }

    default:
      return "";
  }
}

export function parseMarkdown(markdown: string): string {
  if (!markdown) return "";
  const tokens = parseBlock(markdown);
  return tokens.map(renderToken).join("");
}
