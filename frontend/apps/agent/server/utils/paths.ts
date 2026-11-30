import fs from "node:fs";
import path from "node:path";

export interface TreeEntry {
  name: string;
  path: string;
  type: "directory" | "file" | "other";
  size?: number;
  children?: TreeEntry[];
  truncated?: boolean;
  error?: string;
}

const SKIP_NAMES = new Set([
  ".git",
  ".next",
  "node_modules",
  "dist",
  "build",
  "out",
  "target",
  "coverage",
  "__pycache__",
  ".venv",
  "venv",
  ".idea",
  ".gradle",
]);

function isInside(root: string, target: string): boolean {
  const rel = path.relative(root, target);
  return rel === "" || (!rel.startsWith("..") && !path.isAbsolute(rel));
}

export function resolveWorkspacePath(workspace: string, requested: string): string {
  const root = fs.realpathSync(workspace);
  const trimmed = requested.trim();
  if (!trimmed) throw new Error("路径不能为空");
  const absolute = path.isAbsolute(trimmed) ? path.normalize(trimmed) : path.resolve(root, trimmed);
  if (!isInside(root, absolute)) throw new Error(`路径超出工作空间：${requested}`);
  return absolute;
}

function existingPathInsideWorkspace(workspace: string, requested: string): string {
  const absolute = resolveWorkspacePath(workspace, requested);
  const real = fs.realpathSync(absolute);
  if (!isInside(fs.realpathSync(workspace), real)) {
    throw new Error(`路径通过符号链接逃逸工作空间：${requested}`);
  }
  return real;
}

export function validateWorkspace(workspace: string): string {
  const absolute = path.resolve(workspace);
  if (!fs.statSync(absolute).isDirectory()) throw new Error(`工作空间必须是目录：${absolute}`);
  return absolute;
}

export function listTree(targetPath: string, depth = 2, maxEntries = 200): TreeEntry {
  const absolute = path.resolve(targetPath);
  if (!fs.statSync(absolute).isDirectory()) throw new Error(`不是目录：${absolute}`);

  const build = (dir: string, level: number): TreeEntry => {
    const node: TreeEntry = { name: path.basename(dir) || dir, path: dir, type: "directory" };
    if (level >= depth) return node;
    try {
      const names = fs.readdirSync(dir).filter((entry) => !SKIP_NAMES.has(entry));
      names.sort((a, b) => a.localeCompare(b, "zh-CN"));
      node.children = [];
      for (const child of names.slice(0, maxEntries)) {
        const childPath = path.join(dir, child);
        try {
          const stat = fs.lstatSync(childPath);
          if (stat.isDirectory()) {
            node.children.push(build(childPath, level + 1));
          } else {
            node.children.push({
              name: child,
              path: childPath,
              type: stat.isSymbolicLink() || stat.isFile() ? "file" : "other",
              size: stat.size,
            });
          }
        } catch (error) {
          node.children.push({
            name: child,
            path: childPath,
            type: "other",
            error: error instanceof Error ? error.message : String(error),
          });
        }
      }
      node.truncated = names.length > maxEntries;
    } catch (error) {
      node.error = error instanceof Error ? error.message : String(error);
    }
    return node;
  };

  return build(absolute, 0);
}

export interface FilePayload {
  path: string;
  content: string;
  size: number;
  modifiedAt: string;
}

export function readTextFile(workspace: string, requested: string, maxBytes = 200_000): FilePayload {
  const absolute = existingPathInsideWorkspace(workspace, requested);
  const stat = fs.statSync(absolute);
  if (!stat.isFile()) throw new Error(`不是普通文件：${absolute}`);
  if (stat.size > maxBytes) {
    throw new Error(`文件过大（${stat.size} 字节），单次最多读取 ${maxBytes} 字节`);
  }
  return {
    path: absolute,
    content: fs.readFileSync(absolute, "utf-8"),
    size: stat.size,
    modifiedAt: stat.mtime.toISOString(),
  };
}

export function writeTextFile(
  workspace: string,
  requested: string,
  content: string,
): { path: string; bytes: number } {
  const absolute = resolveWorkspacePath(workspace, requested);
  const root = fs.realpathSync(workspace);
  const parent = path.dirname(absolute);
  let existing = parent;
  while (!fs.existsSync(existing)) {
    const ancestor = path.dirname(existing);
    if (ancestor === existing) throw new Error(`无法解析目标目录：${requested}`);
    existing = ancestor;
  }
  if (!isInside(root, fs.realpathSync(existing))) {
    throw new Error(`目标目录逃逸工作空间：${requested}`);
  }
  fs.mkdirSync(parent, { recursive: true });
  const realParent = fs.realpathSync(parent);
  if (!isInside(root, realParent)) throw new Error(`目标目录逃逸工作空间：${requested}`);
  const finalPath = path.join(realParent, path.basename(absolute));
  fs.writeFileSync(finalPath, content, "utf-8");
  return { path: finalPath, bytes: Buffer.byteLength(content, "utf-8") };
}
