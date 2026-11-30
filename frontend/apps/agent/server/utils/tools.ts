import type { AgentTool } from "@earendil-works/pi-agent-core";
import { readTextFile, resolveWorkspacePath, writeTextFile, listTree } from "./paths";

function textResult(text: string, details: Record<string, unknown>) {
  return { content: [{ type: "text" as const, text }], details };
}

/** PI Agent 工具集，所有路径强制收敛到当前工作空间。 */
export function createWorkspaceTools(workspace: string): AgentTool<any>[] {
  const listDirectoryTool: AgentTool<any> = {
    name: "list_directory",
    label: "列出目录",
    description:
      "列出工作空间内某个目录的文件树。path 为相对工作空间的路径，留空表示工作空间根目录。",
    parameters: {
      type: "object",
      properties: { path: { type: "string", description: "相对工作空间的目录路径，例如 src/lib" } },
    },
    execute: async (_id, params) => {
      const absolute = resolveWorkspacePath(workspace, String(params.path ?? "."));
      return textResult(
        JSON.stringify(listTree(absolute, 2, 200), null, 2),
        { path: absolute },
      );
    },
  };

  const readFileTool: AgentTool<any> = {
    name: "read_file",
    label: "读取文件",
    description: "读取工作空间内文本文件内容。path 可以是绝对路径或相对工作空间的路径。",
    parameters: {
      type: "object",
      properties: { path: { type: "string", description: "文件路径" } },
      required: ["path"],
    },
    execute: async (_id, params) => {
      const file = readTextFile(workspace, String(params.path ?? ""));
      return textResult(
        `路径：${file.path}\n大小：${file.size} 字节\n修改时间：${file.modifiedAt}\n\n${file.content}`,
        { path: file.path, size: file.size },
      );
    },
  };

  const writeFileTool: AgentTool<any> = {
    name: "write_file",
    label: "写入文件",
    description: "创建或覆盖工作空间内的文本文件（必要时创建父目录）。",
    parameters: {
      type: "object",
      properties: {
        path: { type: "string", description: "目标文件路径" },
        content: { type: "string", description: "完整文本内容" },
      },
      required: ["path", "content"],
    },
    execute: async (_id, params) => {
      const result = writeTextFile(workspace, String(params.path ?? ""), String(params.content ?? ""));
      return textResult(`已写入 ${result.path}（${result.bytes} 字节）`, result);
    },
  };

  return [listDirectoryTool, readFileTool, writeFileTool];
}

export const WORKSPACE_TOOL_NAMES = ["list_directory", "read_file", "write_file"] as const;
