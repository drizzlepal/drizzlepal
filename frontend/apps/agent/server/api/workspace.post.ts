import { writeConfig } from "../utils/config";
import { errorMessage, failJson, okJson } from "../utils/http";
import { validateWorkspace } from "../utils/paths";
import { resetAgent } from "../utils/runtime";

export default defineEventHandler(async (event) => {
  try {
    const body = await readBody<{ path?: string }>(event);
    if (!body.path?.trim()) return failJson(event, "缺少工作空间路径");
    const workspace = validateWorkspace(body.path);
    writeConfig({ workspace });
    resetAgent();
    okJson(event, { workspace });
  } catch (error) {
    failJson(event, errorMessage(error));
  }
});
