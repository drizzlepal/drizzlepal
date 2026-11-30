import { okJson } from "../utils/http";
import { resetAgent } from "../utils/runtime";

export default defineEventHandler((event) => {
  resetAgent();
  okJson(event, { reset: true });
});
