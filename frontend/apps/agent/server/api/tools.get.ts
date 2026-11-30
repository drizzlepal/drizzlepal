import { okJson } from "../utils/http";
import { WORKSPACE_TOOL_NAMES } from "../utils/tools";

export default defineEventHandler((event) => {
  okJson(event, {
    tools: [
      { name: WORKSPACE_TOOL_NAMES[0], description: "列出工作空间内目录文件树" },
      { name: WORKSPACE_TOOL_NAMES[1], description: "读取工作空间内的文本文件" },
      { name: WORKSPACE_TOOL_NAMES[2], description: "创建或覆盖工作空间内的文本文件" },
    ],
  });
});
