/**
 * JSONPath matching for the JSON editor's search.
 *
 * Supports a practical JSONPath subset:
 *   - `$`             root
 *   - `.name`         object member
 *   - `..name`        recursive descent over members named `name`
 *   - `.*` / `[*]`    all direct children
 *   - `..*`           all descendants
 *   - `[N]`           array element
 *   - `['x']`/`["x"]` object member (bracket form, comma lists allowed)
 *
 * Matched nodes are mapped back to their first source line so the editor can
 * highlight and jump between them.
 */

export function isJsonPathQuery(query: string): boolean {
  return query.trimStart().startsWith("$");
}

interface JNode {
  kind: "object" | "array" | "string" | "number" | "boolean" | "null";
  start: number;
  end: number;
  key?: string;
  keyStart?: number;
  children: JNode[];
}

type Step =
  | { op: "child"; name?: string }
  | { op: "descendant"; name?: string }
  | { op: "index"; index: number };

function parseJsonTree(text: string): JNode | null {
  let pos = 0;
  const n = text.length;

  function skipWs() {
    while (pos < n) {
      const c = text.charAt(pos);
      if (c === " " || c === "\t" || c === "\n" || c === "\r") pos++;
      else break;
    }
  }

  function parseString(): JNode | null {
    const start = pos;
    if (text.charAt(pos) !== '"') return null;
    pos++;
    while (pos < n) {
      const c = text.charAt(pos);
      if (c === "\\") {
        pos += 2;
        continue;
      }
      pos++;
      if (c === '"') break;
    }
    if (pos > n || text.charAt(pos - 1) !== '"') return null;
    return { kind: "string", start, end: pos, children: [] };
  }

  function parseNumber(): JNode | null {
    const start = pos;
    if (text.charAt(pos) === "-") pos++;
    let digits = false;
    while (pos < n && /[0-9]/.test(text.charAt(pos))) {
      digits = true;
      pos++;
    }
    if (!digits) return null;
    if (text.charAt(pos) === ".") {
      pos++;
      digits = false;
      while (pos < n && /[0-9]/.test(text.charAt(pos))) {
        digits = true;
        pos++;
      }
      if (!digits) return null;
    }
    const e = text.charAt(pos);
    if (e === "e" || e === "E") {
      pos++;
      const sign = text.charAt(pos);
      if (sign === "+" || sign === "-") pos++;
      digits = false;
      while (pos < n && /[0-9]/.test(text.charAt(pos))) {
        digits = true;
        pos++;
      }
      if (!digits) return null;
    }
    return { kind: "number", start, end: pos, children: [] };
  }

  function parseKeyword(): JNode | null {
    for (const kw of ["true", "false", "null"]) {
      if (text.startsWith(kw, pos)) {
        const node: JNode = {
          kind: kw === "null" ? "null" : "boolean",
          start: pos,
          end: pos + kw.length,
          children: [],
        };
        pos += kw.length;
        return node;
      }
    }
    return null;
  }

  function parseObject(): JNode | null {
    const start = pos;
    pos++;
    const node: JNode = { kind: "object", start, end: start, children: [] };
    skipWs();
    if (text.charAt(pos) === "}") {
      pos++;
      node.end = pos;
      return node;
    }
    while (pos < n) {
      skipWs();
      const keyTok = parseString();
      if (!keyTok) return null;
      let key = "";
      try {
        key = JSON.parse(text.slice(keyTok.start, keyTok.end)) as string;
      } catch {
        return null;
      }
      skipWs();
      if (text.charAt(pos) !== ":") return null;
      pos++;
      skipWs();
      const val = parseValue();
      if (!val) return null;
      node.children.push({ ...val, key, keyStart: keyTok.start });
      skipWs();
      const c = text.charAt(pos);
      if (c === ",") {
        pos++;
        continue;
      }
      if (c === "}") {
        pos++;
        node.end = pos;
        return node;
      }
      return null;
    }
    return null;
  }

  function parseArray(): JNode | null {
    const start = pos;
    pos++;
    const node: JNode = { kind: "array", start, end: start, children: [] };
    skipWs();
    if (text.charAt(pos) === "]") {
      pos++;
      node.end = pos;
      return node;
    }
    while (pos < n) {
      skipWs();
      const item = parseValue();
      if (!item) return null;
      node.children.push(item);
      skipWs();
      const c = text.charAt(pos);
      if (c === ",") {
        pos++;
        continue;
      }
      if (c === "]") {
        pos++;
        node.end = pos;
        return node;
      }
      return null;
    }
    return null;
  }

  function parseValue(): JNode | null {
    if (pos >= n) return null;
    const c = text.charAt(pos);
    if (c === "{") return parseObject();
    if (c === "[") return parseArray();
    if (c === '"') return parseString();
    if (c === "-" || /[0-9]/.test(c)) return parseNumber();
    return parseKeyword();
  }

  skipWs();
  const root = parseValue();
  if (!root) return null;
  skipWs();
  return pos < n ? null : root;
}

function readBracket(
  query: string,
  from: number,
): { endPos: number; steps: Step[] } | null {
  const n = query.length;
  let pos = from + 1;
  const steps: Step[] = [];

  function skip() {
    while (pos < n && /\s/.test(query.charAt(pos))) pos++;
  }

  for (;;) {
    skip();
    const c = query.charAt(pos);
    if (c === "'" || c === '"') {
      const quote = c;
      pos++;
      let val = "";
      while (pos < n && query.charAt(pos) !== quote) {
        val += query.charAt(pos);
        pos++;
      }
      if (query.charAt(pos) !== quote) return null;
      pos++;
      steps.push({ op: "child", name: val });
    } else if (c === "*") {
      pos++;
      steps.push({ op: "child" });
    } else if (/[0-9]/.test(c)) {
      const start = pos;
      while (pos < n && /[0-9]/.test(query.charAt(pos))) pos++;
      steps.push({ op: "index", index: Number(query.slice(start, pos)) });
    } else {
      return null;
    }
    skip();
    const sep = query.charAt(pos);
    if (sep === ",") {
      pos++;
      continue;
    }
    if (sep === "]") {
      return { endPos: pos + 1, steps };
    }
    return null;
  }
}

function parseJsonPath(query: string): Step[] | null {
  let pos = 0;
  const n = query.length;

  function skipWs() {
    while (pos < n && /\s/.test(query.charAt(pos))) pos++;
  }

  skipWs();
  if (query.charAt(pos) !== "$") return null;
  pos++;

  const steps: Step[] = [];
  while (pos < n) {
    skipWs();
    if (pos >= n) break;
    const c = query.charAt(pos);
    if (c === ".") {
      const recursive = query.charAt(pos + 1) === ".";
      pos += recursive ? 2 : 1;
      skipWs();
      const next = query.charAt(pos);
      if (next === "*") {
        pos++;
        steps.push(recursive ? { op: "descendant" } : { op: "child" });
      } else if (next === "[") {
        const sub = readBracket(query, pos);
        if (!sub) return null;
        pos = sub.endPos;
        steps.push(...sub.steps);
      } else if (/[A-Za-z0-9_\-]/.test(next)) {
        const start = pos;
        while (pos < n && /[A-Za-z0-9_\-]/.test(query.charAt(pos))) pos++;
        steps.push(
          recursive
            ? { op: "descendant", name: query.slice(start, pos) }
            : { op: "child", name: query.slice(start, pos) },
        );
      } else {
        return null;
      }
    } else if (c === "[") {
      const sub = readBracket(query, pos);
      if (!sub) return null;
      pos = sub.endPos;
      steps.push(...sub.steps);
    } else {
      return null;
    }
  }
  return steps;
}

function collectDescendants(
  node: JNode,
  name: string | undefined,
  out: JNode[],
) {
  for (const child of node.children) {
    if (name == null || child.key === name) out.push(child);
    collectDescendants(child, name, out);
  }
}

function offsetToLine(lineOffsets: number[], offset: number): number {
  let lo = 0;
  let hi = lineOffsets.length - 1;
  let res = 0;
  while (lo <= hi) {
    const mid = (lo + hi) >> 1;
    if (lineOffsets[mid]! <= offset) {
      res = mid;
      lo = mid + 1;
    } else {
      hi = mid - 1;
    }
  }
  return res;
}

/**
 * Resolves a JSONPath query against a JSON document and returns the unique,
 * sorted, zero-based line indices that contain each matched node (object
 * members resolve to the line holding their key). Returns an empty array for
 * malformed JSON, malformed paths, or no matches.
 */
export function resolveJsonPathLines(text: string, query: string): number[] {
  const tree = parseJsonTree(text);
  if (!tree) return [];
  const steps = parseJsonPath(query);
  if (!steps) return [];

  let matched: JNode[] = [tree];
  for (const step of steps) {
    const next: JNode[] = [];
    if (step.op === "child") {
      for (const node of matched) {
        if (node.kind !== "object") continue;
        for (const child of node.children) {
          if (step.name == null || child.key === step.name) next.push(child);
        }
      }
    } else if (step.op === "descendant") {
      for (const node of matched) collectDescendants(node, step.name, next);
    } else {
      for (const node of matched) {
        if (node.kind !== "array") continue;
        const item = node.children[step.index];
        if (item) next.push(item);
      }
    }
    matched = next;
  }

  const seen = new Set<number>();
  const nodes: JNode[] = [];
  for (const node of matched) {
    if (seen.has(node.start)) continue;
    seen.add(node.start);
    nodes.push(node);
  }

  const lineOffsets = [0];
  for (let i = 0; i < text.length; i++) {
    if (text.charAt(i) === "\n") lineOffsets.push(i + 1);
  }
  const lineSet = new Set<number>();
  for (const node of nodes) {
    const offset = node.keyStart != null ? node.keyStart : node.start;
    lineSet.add(offsetToLine(lineOffsets, offset));
  }
  return [...lineSet].sort((a, b) => a - b);
}
