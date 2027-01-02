# 前后端全链路追踪日志：从一条 Ip: -- 的日志说起

> 归档自 `drizzlepal-tech-blog` | 标签：日志、链路追踪、Spring Boot、Next.js、MDC

线上排查问题的时候，日志里最能回答「谁在什么时候请求了什么」的四个信息是：客户端 IP、请求路径、User-Agent、耗时。我的项目（Spring Boot 网关 + Next.js 前端）最初只做到了一半：耗时和 TraceId 有，IP 和 UA 没有。生产环境里看到这样的日志：

```
Cost 264ms; TraceId: 2075af40-...; Code: ResponseEntity ToolInfraController.execute(...); Desc: 执行工具计算; InterfaceParams {...}; DomainParams: null;
```

一个公网站点，每天都有真实访客和爬虫在访问，日志却看不出请求来自哪里。这篇文章记录把这个链路补完整的过程：后端 Filter 链加 MDC 上下文，前端三个透传通道，浏览器指纹从两个 ID 合并成一个，中间踩过的四个坑（Filter 无序、SSR 回环、指纹漂移、爬虫刷屏），以及最后留在框架层面的一个边界。所有代码和日志样例都来自实际改动，文末附自查清单。

## 一、先定字段，再动手

动手前先回答一个问题：一条入口日志到底要留下什么？我把目标定成这一行：

```
Cost {}ms; TraceId: {}; Ip: {}; Method: {}; Path: {}; Status: {}; Ua: {}; Fp: {}; Code: {}; Desc: {}; InterfaceParams {}; DomainParams: {};
```

各字段负责回答一个问题：

| 字段 | 回答的问题 | 取不到时的兜底 |
| --- | --- | --- |
| `Cost` / `TraceId` | 耗时多久、属于哪条链路 | 已有机制 |
| `Ip` | 请求来自哪个客户端 | `--` |
| `Method` / `Path` | 动了什么资源（含查询串） | `-` |
| `Status` | 结果如何 | `-` |
| `Ua` | 用什么客户端发的 | `-` |
| `Fp` | 浏览器指纹，跨请求关联同一访客 | `-` |
| `Code` / `Desc` / `InterfaceParams` | 进了哪个业务方法、参数是什么 | 已有机制（AOP 切面记录） |

部署形态决定了两件事。一是前端是 Next.js 服务端渲染（SSR），大量请求由 Node 进程转发到网关，不是浏览器直达；二是站点挂在反向代理和内网穿透后面，网关拿到的 `remoteAddr` 往往是代理地址。所以 IP、UA、指纹都必须靠请求头一路透传，任何一跳丢了就会回落到错误的值。整条链路长这样：

![全链路追踪日志总览：浏览器到后端网关各跳的写入与透传](assets/trace-01-full-chain.drawio.svg)

浏览器发出请求，带上第一次访问时种下的 Cookie；反向代理负责把真实 IP 写进 `X-Forwarded-For`；Next.js 的 middleware（proxy.ts）为每个请求补齐追踪头和指纹；Next.js 内部再分两条路到网关，业务数据由 `serverFetch` 直连，浏览器直连的 API 由 Route Handler 反向代理；网关的 Filter 链把所有信息收进 MDC，统一格式输出。下面按这个顺序讲每一跳的实现。

## 二、后端：Filter 链加 MDC，一处写入处处可读

### 2.1 LogContext：MDC 上的类型化封装

后端的基础设施是 `commons/logging` 模块里的 `LogContext`，本质是对 SLF4J MDC 的类型化封装。每个字段一对静态方法：

```java
public class LogContext {
    public static final String REMOTE_CLIENT_IP = LogContext.class.getSimpleName() + ".remoteClientIp";

    public static void setRemoteClientIp(String ip) {
        MDC.put(REMOTE_CLIENT_IP, ip);
    }

    public static Optional<String> getRemoteClientIp() {
        return Optional.ofNullable(MDC.get(REMOTE_CLIENT_IP));
    }
    // traceId、deviceId、userAgent、httpMethod、httpPath、httpStatus、
    // interfaceCode、interfaceDesc、interfaceParams、domainTraceParams 同理
}
```

用 MDC 而不是显式传参，是因为同一条请求会穿过 Filter、Controller、AOP 切面三层，MDC 挂在当前线程上，任何一层都能读能写，日志输出的位置不用关心信息是谁存进来的。异步场景（`AsyncLogAppender`）通过 `LogContext.getAll()` 拷贝快照到 worker 线程。

### 2.2 Filter 链的分工

网关侧有两个 Servlet Filter，职责分得很清：

```java
// RequestContextFilterOrder01：请求入口，收集上下文
LogContext.setTraceId(traceId);
LogContext.setDeviceId(httpRequest.getHeader(SpecHeaders.DEVICE_ID));
// X-Device-Id 缺失时回退读 X-Device-Fingerprint（前端统一透传浏览器指纹）
LogContext.setRemoteClientIp(RemoteAddressResolver.resolve(httpRequest));
// 记录完整路径（含查询串），便于还原分页、筛选等请求参数
String queryString = httpRequest.getQueryString();
LogContext.setHttpPath(queryString != null ? requestURI + "?" + queryString : requestURI);
try {
    chain.doFilter(request, response);
} finally {
    LogContext.clear();   // 关键：线程归还线程池前清干净
}
```

```java
// AccessLogFilterOrder02：请求出口，采样 + 打点
} finally {
    int status = response instanceof HttpServletResponse httpResponse ? httpResponse.getStatus() : 200;
    if (!shouldSkip(httpRequest, status)) {
        LogContext.setRemoteClientIp(getClientIp(httpRequest)); // trace 前重新解析
        LogContext.setHttpStatus(status);
        GatewayLogUtils.trace(start);
    }
}
```

![后端 Filter 链与 MDC 生命周期：入口收集、业务执行、出口打点、clear 的时序](assets/trace-02-backend-filter-mdc.drawio.svg)

出口 Filter 在打点前重新解析一次 IP 和状态码，这两个值必须以出口时刻的最终事实为准。`getClientIp` 的解析顺序是这套链路的核心：

```java
private String getClientIp(HttpServletRequest request) {
    // 优先从代理头读真实客户端 IP，Docker/反向代理下 remoteAddr 是 127.0.0.1 或网桥地址
    String ip = request.getHeader("X-Forwarded-For");
    if (isBlank(ip)) ip = request.getHeader("X-Real-IP");
    if (isBlank(ip)) ip = LogContext.getRemoteClientIp().orElse(null); // 入口 Filter 已解析的值
    if (isBlank(ip)) ip = request.getRemoteAddr();                      // 直连场景兜底
    return ip != null ? ip : "unknown";
}
```

![IP 解析优先级：代理头、MDC、remoteAddr 的取值顺序与三种典型场景](assets/trace-04-ip-resolution.drawio.svg)

这个优先级解决了一个真实问题：最初版本先读 MDC 再读代理头，在 Docker 环境里 MDC 存的是入口 Filter 解析的 `remoteAddr`（`127.0.0.1`），于是日志里所有 IP 全是 `127.0.0.1`，代理头里的真实地址反而读不到。代理头优先，直连地址兜底，顺序不能反。

### 2.3 输出：LogUtils.trace 统一格式

打点入口是 `LogUtils.trace(startMs)`，从 MDC 读全部字段拼一行：

```java
public static void trace(long startMs) {
    LogContext.setTraceHappenedAt(startMs);
    log(LogMarkers.TRACE, Level.INFO,
            "Cost {}ms; TraceId: {}; Ip: {}; Method: {}; Path: {}; Status: {}; Ua: {}; Fp: {}; Code: {}; Desc: {}; InterfaceParams {}; DomainParams: {};",
            LogContext.getTraceCostMs().orElseGet(() -> null),
            LogContext.getTraceId().orElseGet(() -> null),
            LogContext.getRemoteClientIp().orElse("--"),
            LogContext.getHttpMethod().orElse("-"),
            LogContext.getHttpPath().orElse("-"),
            LogContext.getHttpStatus().map(String::valueOf).orElse("-"),
            LogContext.getUserAgent().orElse("-"),
            LogContext.getDeviceId().orElse("-"),
            LogContext.getInterfaceCode().orElseGet(() -> null),
            LogContext.getInterfaceDesc().orElseGet(() -> null),
            LogContext.getInterfaceParams().orElseGet(() -> null),
            LogContext.getDomainTraceParams().orElseGet(() -> null));
}
```

文件日志的 logback pattern 同样加了 IP 列：`[%X{LogContext.remoteClientIp:--}]`，控制台和 `trace.log` 落盘一个来源。业务方法层的 `Code`、`Desc`、`InterfaceParams` 由 AOP 切面（`LogAspect`）在方法执行时写入 MDC，同一行日志就能串起入口和方法两层。

## 三、前端：三个透传通道各管一段

Next.js 这一侧的请求有三条路到后端，每条路的透传方式不一样，这是整个方案里最容易出错的部分。

![前端三个透传通道：middleware、serverFetch、反向代理各自的头注入策略](assets/trace-03-frontend-channels.drawio.svg)

### 3.1 middleware（proxy.ts）：所有请求的第一跳

每个进入 Next.js 的请求先过 middleware，它做两件事。第一件是把浏览器上下文种进 Cookie，供后续 SSR 读取：

```typescript
response.headers.append(
    "set-cookie",
    `drizzlepal_client_ip=${encodeURIComponent(clientIp)}; Path=/; Max-Age=2592000; SameSite=Lax`,
);
// trace_id、user_agent、device_fingerprint 同理
```

第二件事常被忽略：不保留 Cookie 的客户端（爬虫、监控探针）第二次来还是没有 Cookie。所以 middleware 在响应之外，还要把指纹注入请求头，让本次请求的 SSR 上下文立刻可用：

```typescript
function withFingerprintHeader(): Headers {
    const headers = new Headers(req.headers);
    if (!existingFingerprint) {
        headers.set("x-device-fingerprint", browserFingerprint);
    }
    return headers;
}

return NextResponse.next({ request: { headers: withFingerprintHeader() } });
```

这一步的直接收益：Meta 爬虫在日志里有了稳定的指纹（同一会话两次请求 `Fp` 一致），而不是每次一个新 UUID。

### 3.2 serverFetch：SSR 数据请求直连网关

页面级 SSR（Server Component）取数走 `serverFetch`，直连网关端口。Node fetch 不会自动带浏览器的任何东西，所以头部要手动补齐。解析顺序统一为 Cookie 优先、原始请求头兜底：

```typescript
const userAgentCookie = (await cookies()).get("drizzlepal_user_agent")?.value;
const resolvedUserAgent = userAgentCookie
    ? decodeURIComponent(userAgentCookie)
    : (await headers()).get("user-agent") ?? undefined;

const clientIpCookie = (await cookies()).get("drizzlepal_client_ip")?.value;
const resolvedClientIp = clientIpCookie
    ? decodeURIComponent(clientIpCookie)
    : (await headers()).get("x-forwarded-for")?.split(",")[0]?.trim() ?? undefined;

const headers = {
    ...(resolvedBrowserFingerprint ? { "X-Device-Fingerprint": resolvedBrowserFingerprint } : {}),
    ...(resolvedClientIp ? { "X-Forwarded-For": resolvedClientIp } : {}),
    ...(resolvedUserAgent ? { "User-Agent": resolvedUserAgent } : {}),
    "X-Trace-Id": resolvedTraceId,
    ...init.headers,
};
```

Cookie 兜底的设计是为了爬虫场景：爬虫不带 Cookie，从 `headers()` 读原始请求的真实 IP 和 UA，日志照样能定位来源。

### 3.3 反向代理（backend-proxy）：浏览器直连 API 原样转发

浏览器直接调用的 `/api/*` 由 Route Handler 反向代理到网关。这条通道的原则是原样转发请求头，只在缺失时补齐：

```typescript
// 浏览器请求 → proxy.ts 已注入 x-device-fingerprint 头；有 Cookie 则 Cookie 优先
const headerFingerprint = request.headers.get("x-device-fingerprint")?.trim();
const browserFingerprint = deviceFingerprint
    ? safeDecode(deviceFingerprint)
    : headerFingerprint || null;
if (browserFingerprint) headers.set("x-device-fingerprint", browserFingerprint);
```

另外两个通道之间还有一条 BFF 回环路（Server Action 经 HTTP 调回自己的 `/api/bff/*`），它由 `api-client.ts` 负责，同样是 Cookie 取值、请求头转发，这里不展开。

## 四、浏览器指纹：两个 ID 合并成一个

项目里原本同时存在 `deviceId` 和 `deviceFingerprint` 两个标识：一个是登录时的设备 ID，一个是 FingerprintJS 生成的浏览器指纹，两套 Cookie、两个请求头，后端日志只能取其一。这次把它们合并成一个「浏览器指纹」：

![浏览器指纹生命周期：生成、种 Cookie、头注入、透传、MDC 到日志](assets/trace-05-fingerprint-lifecycle.drawio.svg)

1. 首次访问，middleware 生成 `randomUUID()`，`Set-Cookie` 写入 `drizzlepal_device_fingerprint`（365 天），同时注入本次请求的 `x-device-fingerprint` 头；
2. 后续请求，三个通道按「Cookie 优先、注入头兜底」取值，统一用 `x-device-fingerprint` 一个头透传；
3. 网关入口 Filter 读 `X-Device-Id`，缺失时回退 `X-Device-Fingerprint`，存进 `LogContext.DEVICE_ID`；
4. `LogUtils.trace` 输出为 `Fp` 字段。

页脚加了一行验证位，把 IP 和指纹直接渲染出来：

```tsx
<p>IP FROM：<strong className="font-mono">{clientIp}</strong></p>
<p>FINGERPRINT：<strong className="font-mono">{browserFingerprint}</strong></p>
```

排障时打开页面就能对上前端 Cookie 和后端日志里的指纹是不是同一个值，不用再翻浏览器开发者工具。

## 五、排障实录：四个真实断点

链路设计是一回事，跑起来之后的问题全部藏在意想不到的细节里。下面四个断点都真实出现过，每个都花了一轮排查。

### 5.1 Ip: -- ：Filter 没有实现 Ordered 接口

日志格式加上 `Ip` 字段后，打出来全是 `Ip: --`。第一反应是「没初始化」，翻代码发现入口 Filter 明明调用了 `LogContext.setRemoteClientIp`。真正的断点在两个 Filter 的执行顺序上：两个类都没实现 `Ordered` 接口，顺序不确定。当出口 Filter 先执行时，它的 `finally` 打点发生在入口 Filter 的 `finally { LogContext.clear() }` 之后，MDC 里的 IP 已经被清掉了。

修复就是前面 2.2 里看到的：出口 Filter 在打点前重新从请求头解析一次 IP，不依赖前一个 Filter 留下的 MDC 值。跨 Filter 传状态，读的一方永远要有自己的兜底来源。

### 5.2 Ip: 127.0.0.1：SSR 转发没有代理头

第二个版本上线后 IP 有值了，但全是 `127.0.0.1`。这次的原因在前端：Next.js SSR 直连网关，Node fetch 不带 `X-Forwarded-For`，网关按解析顺序落到 `remoteAddr`，拿到的自然是本机回环地址。修复就是给 `serverFetch` 加上 Cookie 与原始请求头的双通道解析（3.2 的代码）。这个案例说明：`remoteAddr` 在有中间层（SSR、容器、代理）的架构里几乎永远不是「客户端 IP」，代理头才是第一优先级。

### 5.3 指纹每次都变：SSR 回环不带 Cookie

浏览器指纹上线后，BFF 日志里的 `browserFingerprint` 每次请求都是一个新的 UUID。排查的转折点是给 BFF 日志加了 `host` 和 `cookieKeys` 两个字段，输出立刻说明问题：`cookieKeys` 恒为空。SSR 的回环请求由服务端发出，浏览器 Cookie 根本不在上面，而打点代码只读 Cookie。修复是把 3.1 的头注入和 3.2 的请求头兜底补上，爬虫和 SSR 两条路都从请求头拿指纹。

诊断字段的价值在这里体现得很直接：加两个低成本字段（Cookie 名列表、host），比盯着 UUID 猜半天快得多。这两个字段我留在了生产日志里。

### 5.4 日志刷屏：爬虫加 PPR 后台渲染

链路都通之后，BFF 日志开始每半秒两条 `fetchContentPage`，`userAgent` 全是 `node`，看起来像「没人访问却在轮询」。分三步定位：

第一步，给 middleware 加临时诊断日志（打印每个页面请求的 UA、Cookie、XFF），抓到的请求源全部是爬虫：Meta 的 `meta-externalagent`、Googlebot、OpenAI 的 `GPTBot`，每 1~2 秒一次。

第二步，给 BFF 调用点加调用栈日志，栈里出现 `h.revalidate` 和 `processTicksAndRejections`，确认这些渲染由 Next.js 的 PPR 后台重新验证触发，持有的是「种子请求」的上下文。

第三步，发现 `api-client.ts` 用请求的 host 头拼回环 URL，SSR 数据请求绕公网域名一圈再回来，既产生 BFF 日志又多一跳延迟。修复是首页取数改走 `serverFetch` 直连网关（顺带保留 60 秒内存缓存挡爬虫的重复查询），BFF 日志的 `fetchContentPage` 刷屏归零。

## 六、边界：一条 Ua: node 的框架级限制

修复后还剩一种请求的 UA 是 `node`：PPR 后台重新验证触发的 SSR 取数。证据链很完整：同一个 `headers()` 调用能读到 `x-forwarded-for`（所以 `Ip` 正确），却读不到 `user-agent` 和注入的指纹头。Next.js 给后台渲染的请求上下文做了头部精简，保留代理头，丢弃终端头。这是框架内部行为，应用层无法根治。

实际影响可控：这类请求的 `Ip` 和含查询串的 `Path` 完整，同一爬虫会话的 UA 和指纹能从它的前台请求日志（比如工具调用接口）关联出来。留在这里是提醒：跨框架的链路总有少数字段丢在框架手里，日志设计时每个字段都要有「取不到」时的默认值，日志才不会因为一个字段断掉整行的可读性。

## 七、自查清单

把这次实现收敛成可迁移的清单，按链路顺序检查：

- [ ] 日志格式里每个字段都有缺省占位（`--` 或 `-`），任何一跳取不到值都不影响整行输出
- [ ] IP 解析顺序固定为：代理头（X-Forwarded-For 首跳）→ X-Real-IP → MDC → remoteAddr，代理头永远在直连地址前面
- [ ] 网关出口 Filter 打点前重新解析 IP 和状态码，不依赖入口 Filter 的 MDC 残留值
- [ ] Filter 跨层传递的状态，读取方必须有自己的兜底来源；MDC 在请求结束时 clear，线程归还池子前不残留
- [ ] 前端每个透传通道（middleware / SSR 取数 / 反向代理）都遵循 Cookie 优先、请求头兜底的同一套解析顺序
- [ ] 不保留 Cookie 的客户端（爬虫、探针）由 middleware 注入请求头，首次访问即可被追踪
- [ ] SSR 直连后端的请求显式设置 X-Forwarded-For / User-Agent / 指纹头，别指望 Node fetch 自动携带
- [ ] 日志里保留一两个诊断字段（Cookie 名列表、host），排障时能直接区分「谁发的请求」
- [ ] 页面上渲染一个验证位（IP + 指纹），前后端的值能肉眼对齐

链路追踪的本质是在每一跳回答同一个问题：这条请求从哪里来、带着什么身份、要去干什么。字段设计先行，透传通道各自补齐，剩下的问题都交给日志里的诊断字段去暴露。
