import { publicConfig, writeConfig } from "../utils/config";
import { errorMessage, failJson, okJson } from "../utils/http";
import { resetAgent } from "../utils/runtime";

export default defineEventHandler(async (event) => {
  try {
    const body = await readBody<Record<string, unknown>>(event);
    const patch: Parameters<typeof writeConfig>[0] = {};
    if (body.apiKey === "__CLEAR__") patch.apiKey = "";
    else if (typeof body.apiKey === "string" && body.apiKey.trim()) patch.apiKey = body.apiKey;
    if (typeof body.model === "string") patch.model = body.model;
    if (typeof body.baseUrl === "string") patch.baseUrl = body.baseUrl;
    const config = writeConfig(patch);
    resetAgent();
    okJson(event, publicConfig(config));
  } catch (error) {
    failJson(event, errorMessage(error));
  }
});
