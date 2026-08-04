import { NextRequest } from "next/server";

const AGENT_BASE_URL = process.env.NEXT_PUBLIC_AGENT_API_URL || "http://127.0.0.1:9840";

export async function POST(request: NextRequest) {
  try {
    const body = await request.json();

    const response = await fetch(`${AGENT_BASE_URL}/agent/chat`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify(body),
    });

    const reader = response.body?.getReader();
    if (!reader) {
      return new Response("data: [ERROR] No response body\n\n", {
        headers: { "Content-Type": "text/event-stream" },
      });
    }

    const stream = new ReadableStream({
      async start(controller) {
        try {
          while (true) {
            const { done, value } = await reader.read();
            if (done) {
              break;
            }
            controller.enqueue(value);
          }
          controller.close();
        } catch (error) {
          controller.error(error);
        }
      },
    });

    return new Response(stream, {
      headers: {
        "Content-Type": "text/event-stream",
        "Cache-Control": "no-cache",
        "Connection": "keep-alive",
      },
    });
  } catch (error) {
    return new Response("data: [ERROR] Failed to send message\n\n", {
      headers: { "Content-Type": "text/event-stream" },
    });
  }
}
