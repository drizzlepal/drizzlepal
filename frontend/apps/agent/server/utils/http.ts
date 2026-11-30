/** 统一响应信封，便于浏览器端 $fetch 解包。 */
export function okJson(event: any, data: unknown): void {
  const res = event.node.res;
  if (res.headersSent || res.writableEnded) return;
  res.statusCode = 200;
  res.setHeader("Content-Type", "application/json; charset=utf-8");
  res.end(JSON.stringify({ success: true, data }));
}

export function failJson(event: any, message: string, status = 400): void {
  const res = event.node.res;
  if (res.headersSent || res.writableEnded) return;
  res.statusCode = status;
  res.setHeader("Content-Type", "application/json; charset=utf-8");
  res.end(JSON.stringify({ success: false, message }));
}

export function errorMessage(error: unknown): string {
  return error instanceof Error ? error.message : String(error);
}
