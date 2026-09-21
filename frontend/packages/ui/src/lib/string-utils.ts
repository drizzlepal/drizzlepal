export function base64Encode(str: string): string {
  return btoa(unescape(encodeURIComponent(str)));
}

export function base64Decode(str: string): string {
  return decodeURIComponent(escape(atob(str)));
}

export function urlEncode(str: string): string {
  return encodeURIComponent(str);
}

export function urlDecode(str: string): string {
  return decodeURIComponent(str);
}

export function htmlEscape(str: string): string {
  return str
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

export function htmlUnescape(str: string): string {
  return str
    .replace(/&amp;/g, "&")
    .replace(/&lt;/g, "<")
    .replace(/&gt;/g, ">")
    .replace(/&quot;/g, '"')
    .replace(/&#39;/g, "'");
}

export function formatJson(str: string): string {
  try {
    return JSON.stringify(JSON.parse(str), null, 2);
  } catch {
    throw new Error("Invalid JSON");
  }
}

export function minifyJson(str: string): string {
  try {
    return JSON.stringify(JSON.parse(str));
  } catch {
    throw new Error("Invalid JSON");
  }
}

export const HTTP_STATUS_CODES: Record<number, { name: string; description: string }> = {
  100: { name: "Continue", description: "继续请求" },
  101: { name: "Switching Protocols", description: "切换协议" },
  200: { name: "OK", description: "请求成功" },
  201: { name: "Created", description: "已创建" },
  204: { name: "No Content", description: "无内容" },
  301: { name: "Moved Permanently", description: "永久重定向" },
  302: { name: "Found", description: "临时重定向" },
  304: { name: "Not Modified", description: "未修改" },
  400: { name: "Bad Request", description: "请求错误" },
  401: { name: "Unauthorized", description: "未授权" },
  403: { name: "Forbidden", description: "禁止访问" },
  404: { name: "Not Found", description: "未找到" },
  405: { name: "Method Not Allowed", description: "方法不允许" },
  408: { name: "Request Timeout", description: "请求超时" },
  409: { name: "Conflict", description: "冲突" },
  415: { name: "Unsupported Media Type", description: "不支持的媒体类型" },
  422: { name: "Unprocessable Entity", description: "无法处理实体" },
  429: { name: "Too Many Requests", description: "请求过多" },
  500: { name: "Internal Server Error", description: "服务器内部错误" },
  501: { name: "Not Implemented", description: "未实现" },
  502: { name: "Bad Gateway", description: "网关错误" },
  503: { name: "Service Unavailable", description: "服务不可用" },
  504: { name: "Gateway Timeout", description: "网关超时" },
};
