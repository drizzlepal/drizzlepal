import os from "node:os";
import { errorMessage, failJson, okJson } from "../utils/http";
import { listTree } from "../utils/paths";

export default defineEventHandler((event) => {
  try {
    const query = getQuery(event);
    const target = typeof query.path === "string" && query.path.trim() ? query.path.trim() : os.homedir();
    const depth = Math.min(Math.max(Number(query.depth ?? 2), 0), 4);
    okJson(event, listTree(target, Number.isFinite(depth) ? depth : 2, 200));
  } catch (error) {
    failJson(event, errorMessage(error));
  }
});
