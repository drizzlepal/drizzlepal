import { effectiveApiKey, readConfig } from "../utils/config";
import { failJson } from "../utils/http";
import { runAgentPrompt, type AgentStreamEvent } from "../utils/runtime";

export default defineEventHandler(async (event) => {
  const body = await readBody<{ message?: string }>(event);
  const message = body.message?.trim() ?? "";
  if (!message) return failJson(event, "消息不能为空");
  if (!effectiveApiKey(readConfig())) return failJson(event, "尚未配置 OpenRouter API Key", 400);

  const encoder = new TextEncoder();
  const controller = new AbortController();
  event.node.res.on("close", () => controller.abort());
  const stream = new ReadableStream<Uint8Array>({
    async start(streamController) {
      const emit = (item: AgentStreamEvent) => {
        if (!event.node.res.writableEnded) {
          streamController.enqueue(encoder.encode(`data: ${JSON.stringify(item)}\n\n`));
        }
      };
      try {
        await runAgentPrompt(message, emit, controller.signal);
      } catch {
        emit({ type: "error", message: "智能体执行失败" });
      } finally {
        streamController.close();
      }
    },
  });
  setHeader(event, "Content-Type", "text/event-stream; charset=utf-8");
  setHeader(event, "Cache-Control", "no-cache, no-transform");
  setHeader(event, "Connection", "keep-alive");
  setHeader(event, "X-Accel-Buffering", "no");
  return stream;
});
