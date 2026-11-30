import { readConfig } from "../utils/config";
import { okJson } from "../utils/http";

export default defineEventHandler((event) => {
  okJson(event, { workspace: readConfig().workspace });
});
