import { readConfig } from "../utils/config";
import { errorMessage, failJson, okJson } from "../utils/http";
import { readTextFile } from "../utils/paths";

export default defineEventHandler((event) => {
  try {
    const query = getQuery(event);
    const requested = typeof query.path === "string" ? query.path : "";
    if (!requested.trim()) return failJson(event, "缺少文件路径");
    okJson(event, readTextFile(readConfig().workspace, requested));
  } catch (error) {
    failJson(event, errorMessage(error));
  }
});
