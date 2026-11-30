import { publicConfig, readConfig } from "../utils/config";
import { okJson } from "../utils/http";

export default defineEventHandler((event) => {
  okJson(event, publicConfig(readConfig()));
});
