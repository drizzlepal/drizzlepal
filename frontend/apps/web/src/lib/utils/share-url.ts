// 分享链接统一收敛为当前站点同源地址：即使后端返回了带网关端口的绝对
// URL（如 http://127.0.0.1:9005/api/public/share/<token>），也只保留路径
// 与查询串再拼到当前页面 origin 上，避免浏览器直连 9005。

export function toSameOriginShareUrl(shareUrl: string, origin: string): string {
  const target = new URL(shareUrl, origin);
  return new URL(`${target.pathname}${target.search}${target.hash}`, origin).toString();
}
