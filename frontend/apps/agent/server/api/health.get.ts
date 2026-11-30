import { okJson } from "../utils/http";

export default defineEventHandler((event) => {
  okJson(event, { ok: true, name: "pi-agent-nuxt" });
});
