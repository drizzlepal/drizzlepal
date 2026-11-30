import { readConfig } from "../utils/config";
import { errorMessage, failJson, okJson } from "../utils/http";
import { writeTextFile } from "../utils/paths";

export default defineEventHandler(async (event) => {
  try {
    const body = await readBody<{ path?: string; content?: string }>(event);
    if (!body.path?.trim() || typeof body.content !== "string") {
      return failJson(event, "缺少 path 或 content");
    }
    okJson(event, writeTextFile(readConfig().workspace, body.path, body.content));
  } catch (error) {
    failJson(event, errorMessage(error));
  }
});
