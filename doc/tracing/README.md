# 前后端全链路追踪日志设计（Trace Log Pipeline）

**项目**：DrizzlePal
**模块**：后端 `commons/logging` + `commons/gateway`，前端 `apps/web`
**涉及代码**：`backend/commons/logging/`（LogContext / LogUtils / 输出策略）、`backend/commons/gateway/`（Filter 链 / RemoteAddressResolver / SpecHeaders）、`apps/web/src/proxy.ts`（middleware）、`apps/web/src/lib/server/http/`（serverFetch / backend-proxy / abstract-route-handler）
**状态**：已实施并验证（2027-01）
**配图**：`assets/`（draw.io 源内嵌，明暗主题自适应）

---

## 1. 背景与目标

网关入口日志最初只输出耗时、TraceId 与 AOP 切面记录的接口信息，缺少客户端来源，无法回答「谁在什么时候请求了什么、结果如何」。生产站点（drizzlepal.space）每天都有真实访客与爬虫访问，这个问题直接影响线上排障效率。

### 1.1 目标日志格式

所有入口请求最终在网关出口输出一行 trace 日志：

```
Cost {}ms; TraceId: {}; Ip: {}; Method: {}; Path: {}; Status: {}; Ua: {}; Fp: {}; Code: {}; Desc: {}; InterfaceParams {}; DomainParams: {};
```

实际输出示例：

```
Cost 12ms; TraceId: 493ad6d3-...; Ip: 66.249.70.1; Method: GET;
Path: /api/contents?page=1&size=10&tagIds=...&scope=public; Status: 200;
Ua: Mozilla/5.0 ... GPTBot/1.4; Fp: d74891a6-...; Code: null; Desc: null;
InterfaceParams null; DomainParams: null;
```

### 1.2 字段职责

| 字段 | 回答的问题 | 取不到时的兜底 | 写入方 |
| --- | --- | --- | --- |
| `Cost` / `TraceId` | 耗时、链路标识 | 已有机制 | 出口 Filter / 入口 Filter |
| `Ip` | 请求来源 | `--` | 出口 Filter（重解析） |
| `Method` / `Path` | 动了什么资源（Path 含查询串） | `-` | 入口 Filter |
| `Status` | 结果 | `-` | 出口 Filter |
| `Ua` | 客户端类型 | `-` | 前端透传 / 原始请求头 |
| `Fp` | 浏览器指纹，跨请求关联访客 | `-` | 前端透传 → 入口 Filter |
| `Code` / `Desc` / `InterfaceParams` | 业务方法、参数 | `null` | AOP 切面（LogAspect） |

### 1.3 约束

部署形态决定了两个硬约束：

1. 前端为 Next.js 服务端渲染（SSR），大量请求由 Node 进程转发到网关，`remoteAddr` 是回环或代理地址，不能作为客户端 IP。
2. 站点挂在反向代理与内网穿透之后，IP、UA、指纹全部依赖请求头透传，任何一跳丢失都会回落到错误值。

## 2. 总体设计

![全链路总览](assets/trace-01-full-chain.drawio.svg)

链路共五跳：

| 跳 | 组件 | 职责 |
| --- | --- | --- |
| 1 | 浏览器 | 携带 Cookie（指纹 / client_ip / user_agent / trace_id） |
| 2 | 反向代理（frp / Cloudflare） | 注入 `X-Forwarded-For`（真实客户端 IP） |
| 3 | proxy.ts middleware | 种 Cookie 四件套；注入 `x-device-fingerprint`、`x-trace-id` 请求头 |
| 4 | Next.js 取数（两通道） | serverFetch 直连网关手动补头；/api/* 反向代理原样转发 |
| 5 | 网关 Filter 链 | 全部信息入 MDC，出口统一打点 |

## 3. 后端设计

### 3.1 LogContext：MDC 的类型化封装

`commons/logging` 的 `LogContext` 封装 SLF4J MDC，每个字段一对静态方法（`setRemoteClientIp` / `getRemoteClientIp` 等）。选 MDC 而不是显式传参的原因：一条请求穿过 Filter、Controller、AOP 三层，MDC 挂在当前线程，任何一层可读可写，输出位置不关心信息来源。异步 appender 通过 `LogContext.getAll()` 拷贝快照到 worker 线程（`threadExtends`）。

MDC key 清单：`traceId`、`remoteClientIp`、`deviceId`、`userAgent`、`httpMethod`、`httpPath`、`httpStatus`、`interfaceCode`、`interfaceDesc`、`interfaceParams`、`domainTraceParams`、`gatewayFlag`。

### 3.2 Filter 链

![后端 Filter 链与 MDC 生命周期](assets/trace-02-backend-filter-mdc.drawio.svg)

`RequestContextFilterOrder01`（入口）：

```java
LogContext.setTraceId(traceId);                          // 优先 X-Trace-Id 头
LogContext.setDeviceId(httpRequest.getHeader(SpecHeaders.DEVICE_ID));
// X-Device-Id 缺失时回退 X-Device-Fingerprint（前端统一透传浏览器指纹）
LogContext.setRemoteClientIp(RemoteAddressResolver.resolve(httpRequest));
String queryString = httpRequest.getQueryString();       // Path 记录完整查询串
LogContext.setHttpPath(queryString != null ? requestURI + "?" + queryString : requestURI);
try {
    chain.doFilter(request, response);
} finally {
    LogContext.clear();                                   // 线程归还前清干净
}
```

`AccessLogFilterOrder02`（出口，`finally` 块）：

```java
if (!shouldSkip(httpRequest, status)) {                   // 采样：只读请求按间隔采样，4xx/5xx 全量
    LogContext.setRemoteClientIp(getClientIp(httpRequest)); // 重解析，不依赖入口残留值
    LogContext.setHttpStatus(status);
    GatewayLogUtils.trace(start);
}
```

Reactive 版（`RequestContextWebFilterOrder01` / reactive `AccessLogFilterOrder02`）语义一致，MDC 通过 Reactor Context（`MdcMapAccessor`）传递。

### 3.3 IP 解析优先级

![IP 解析优先级](assets/trace-04-ip-resolution.drawio.svg)

```
X-Forwarded-For（首跳）→ X-Real-IP → LogContext（MDC）→ remoteAddr → unknown
```

设计决策：代理头优先于直连地址。原因：SSR、容器、代理任何一层存在时 `remoteAddr` 都是中间层地址（`127.0.0.1` 或网桥 IP）；反例是曾把 MDC 值放在最前，Docker 环境下入口 Filter 解析的 `remoteAddr`（回环）先入 MDC，代理头永远读不到，全量日志记成 `127.0.0.1`。

### 3.4 输出

`LogUtils.trace(startMs)` 从 MDC 读全部字段拼一行 INFO（TRACE Marker）。文件日志的 logback pattern 加 IP 列：`[%X{LogContext.remoteClientIp:--}]`。业务方法层的 `Code` / `Desc` / `InterfaceParams` 由 `LogAspect` 在方法执行时写入，同一行日志串起入口与方法两层。

## 4. 前端设计

### 4.1 三个透传通道

![前端三个透传通道](assets/trace-03-frontend-channels.drawio.svg)

| 通道 | 场景 | 头部策略 |
| --- | --- | --- |
| serverFetch（`lib/server/http/fetch.ts`） | 页面 SSR 取数，Node fetch 直连网关 | Cookie 优先、`headers()` 兜底，手动设置 XFF / UA / 指纹 / Trace-Id 四个头 |
| 反向代理（`backend-proxy.ts`） | 浏览器直连 `/api/*` | 原样转发请求头（hop-by-hop 除外），补 Authorization；指纹 Cookie 优先、注入头兜底 |
| BFF 回环（`api-client.ts`） | Server Action → `/api/bff/*` | 从 RSC 上下文 Cookie 取值，转发 x-device-fingerprint / x-trace-id / XFF / UA |

三通道取值规则统一：**Cookie 优先（老客户端），请求头兜底（middleware 注入，覆盖不保留 Cookie 的爬虫），最后缺省 `-`**。

### 4.2 middleware（proxy.ts）

每个进入 Next.js 的请求先过 middleware：

1. 响应种 Cookie 四件套（`drizzlepal_trace_id` / `drizzlepal_user_agent` / `drizzlepal_client_ip` / `drizzlepal_device_fingerprint`），Max-Age 30 天（指纹 365 天）；
2. 无指纹 Cookie 时（爬虫、探针），把本次生成的指纹注入 `x-device-fingerprint` **请求头**（`NextResponse.next({ request: { headers } })`），SSR 上下文当次可用，不等下一次请求；
3. **traceId 统一注入 `x-trace-id` 请求头**：traceId 语义为「每条 HTTP 请求链路唯一」（一次页面加载含其触发的 SSR/内部调用共享一个值，同会话多次加载各自独立），middleware 按「请求头透传 → 生成新值」解析后注入所有下游分支的请求头，Route Handler 日志、serverFetch、backend-proxy、api-client 四处统一从头读取。Cookie 里的 trace_id 只作为响应回写，不作为解析来源（否则同会话所有请求共用一个 traceId，链路失去单请求区分度；实测 Meta 爬虫保留 Cookie，同会话两条请求曾被记为同一 traceId）。会话级聚合由浏览器指纹（Fp）承担。此前还出现过「middleware 的 Set-Cookie 只同步进 `request.cookies`、`next/headers` 的 `cookies()` 仍读旧值」的前后端 traceId 分裂，靠注入头统一后消除。

### 4.3 数据契约汇总

| 契约 | 名称 | 生产方 | 消费方 |
| --- | --- | --- | --- |
| 请求头 | `X-Forwarded-For` | 反向代理 / serverFetch / api-client | RemoteAddressResolver、getClientIp |
| 请求头 | `X-Device-Fingerprint` | proxy.ts 注入、三通道转发 | RequestContextFilterOrder01（X-Device-Id 缺失时回退） |
| 请求头 | `X-Trace-Id` | proxy.ts 注入（每请求链路唯一：透传请求头或生成新值）、三通道转发 | 入口 Filter |
| 请求头 | `User-Agent` | 原始请求（反代原样转发）/ serverFetch 设置 | 入口 Filter → MDC.userAgent |
| Cookie | `drizzlepal_device_fingerprint` | proxy.ts / 登录响应 | 三通道（指纹源） |
| Cookie | `drizzlepal_client_ip` / `drizzlepal_user_agent` / `drizzlepal_trace_id` | proxy.ts | 三通道（兜底源） |
| MDC | `LogContext.remoteClientIp` 等 12 个 key | Filter 链 + LogAspect | LogUtils.trace、logback pattern、异步 appender |

## 5. 浏览器指纹设计

### 5.1 合并决策

项目原有 `deviceId`（登录设备 ID）与 `deviceFingerprint`（FingerprintJS 指纹）两套标识、两个 Cookie、两个请求头，后端只能取其一。合并为单一「浏览器指纹」：生成即 `randomUUID()`（不依赖 FingerprintJS 的浏览器特征，避免隐私模式与 UA 升级导致指纹漂移），Cookie 与请求头统一 `x-device-fingerprint`，后端读 `X-Device-Id` 缺失时回退 `X-Device-Fingerprint`。

### 5.2 生命周期

![浏览器指纹生命周期](assets/trace-05-fingerprint-lifecycle.drawio.svg)

生成（middleware，首次访问）→ 种 Cookie（365 天，不覆盖）→ 注入请求头（当次生效）→ 三通道透传 → 网关 MDC → 日志 `Fp` 字段。

验证位：页脚（`site-footer.tsx`）渲染 `IP FROM` 与 `FINGERPRINT`，肉眼对齐前端 Cookie 与后端日志。

## 6. 设计决策记录

| 决策 | 理由 | 替代方案与放弃原因 |
| --- | --- | --- |
| 出口 Filter 打点前重解析 IP / Status | Filter 未实现 `Ordered` 时顺序不确定，出口打点可能发生在入口 `clear()` 之后；出口时刻的值才是最终事实 | 给 Filter 实现 `Ordered` 接口：仍无法防御其他中间件的清理行为，重解析是根本解 |
| IP 解析代理头优先 | SSR / 容器 / 代理下 `remoteAddr` 是中间层地址 | MDC 优先：Docker 环境实测全量记成 `127.0.0.1` |
| middleware 注入请求头（不只种 Cookie） | 爬虫不保留 Cookie，纯 Cookie 方案首次访问的 SSR 上下文永远读不到指纹 | 仅 Set-Cookie：爬虫请求日志无指纹，且每次生成新值无法关联 |
| 首页 SSR 取数走 serverFetch 直连（不走 BFF 回环） | api-client 用 host 头拼 URL，回环绕公网一圈再回来，多一跳延迟且每次爬虫访问产生两条 BFF 日志 | 保留 BFF 回环：日志噪音与延迟不可接受 |
| 每个日志字段都有缺省占位（`--` / `-`） | 任何一跳取不到值都不能影响整行可读性 | 无占位：一行日志因单字段缺失报错或截断 |
| 指纹用服务端 UUID 而非浏览器特征 | FingerprintJS 指纹在隐私模式、UA 变化时漂移，违背"同一访客可关联"的目标 | 浏览器特征指纹：不稳定且引入依赖 |
| 日志保留诊断字段（host、cookieKeys） | 实测排障价值极高：直接区分「谁发的请求」；成本仅两列 | 精简字段：排查 SSR 回环丢头问题耗时翻倍 |

## 7. 已知边界

**PPR 后台 revalidate 的头部精简**：Next.js Cache Components（`cacheComponents: true`）对首页这类 PPR 页面会在后台重新验证动态段，该上下文的 `headers()` 只保留代理头（`x-forwarded-for` 可读），丢弃 `user-agent` 与注入的 `x-device-fingerprint`。表现为：PPR 后台渲染触发的 SSR 取数在日志中 `Ua: node; Fp: -`，而 `Ip` 与 `Path` 完整。

这是框架内部行为，应用层无法根治。缓解措施：这类请求的 `Ip` + `Path`（含查询串）足够定位来源；同一爬虫会话的 UA 与指纹可从其前台请求（如工具调用接口，浏览器直连走反向代理原样转发）关联获得。

## 8. 排障记录（设计验证）

以下四个断点在实施过程中真实出现，每个都验证了对应设计决策的必要性。

### 8.1 `Ip: --`：Filter 顺序不确定

日志格式加上 `Ip` 后全量输出 `--`。根因：入口 Filter 明明写入了 MDC，但两个 Filter 均未实现 `Ordered`，出口打点可能发生在入口 `finally { LogContext.clear() }` 之后。修复：出口 Filter 打点前重解析（3.2）。验证结论：跨 Filter 传状态，读取方必须有独立兜底来源。

### 8.2 `Ip: 127.0.0.1`：SSR 转发无代理头

Next.js SSR 直连网关，Node fetch 不带 `X-Forwarded-For`，网关按优先级落到 `remoteAddr`（回环）。修复：serverFetch 加 Cookie 与原始请求头双通道解析（4.1）。验证结论：`remoteAddr` 在有中间层的架构里几乎永远不是客户端 IP。

### 8.3 指纹每次变化：SSR 回环不带 Cookie

BFF 日志的 `browserFingerprint` 每次都是新 UUID。加 `host` / `cookieKeys` 诊断字段后确认 `cookieKeys` 恒为空：SSR 回环请求由 Node fetch 发出，浏览器 Cookie 不在上面。修复：middleware 注入请求头（4.2）+ 三通道请求头兜底。验证结论：诊断字段的价值远超实现成本，保留在生产日志中。

### 8.4 BFF 日志刷屏：爬虫 + PPR 后台渲染

链路打通后 BFF 日志每半秒两条 `fetchContentPage`，`userAgent: node`，表面像「无人访问却在轮询」。三步定位：middleware 诊断日志抓到请求源全部是爬虫（Meta `meta-externalagent`、Googlebot、OpenAI `GPTBot`，每 1~2 秒一次）；BFF 调用栈出现 `h.revalidate` 确认由 PPR 后台重新验证触发；发现 api-client 用 host 头拼回环 URL，SSR 取数绕公网一圈。修复：首页取数改 serverFetch 直连 + 60 秒内存缓存挡爬虫重复查询，BFF 日志 `fetchContentPage` 归零。验证结论：数据请求通道应与 HTTP 入口分离，直连消除回环噪音。

## 9. 自查清单（可迁移）

- [ ] 日志每个字段有缺省占位，单字段缺失不断整行
- [ ] IP 解析顺序：代理头（XFF 首跳）→ X-Real-IP → MDC → remoteAddr
- [ ] 出口 Filter 打点前重解析 IP / Status，不依赖入口 MDC 残留
- [ ] MDC 在请求结束 clear，线程归还前不残留
- [ ] 前端所有透传通道遵循同一取值顺序：Cookie → 注入头 → 缺省
- [ ] middleware 为不保留 Cookie 的客户端注入请求头
- [ ] SSR 直连请求显式设置 XFF / UA / 指纹 / Trace-Id 头
- [ ] 日志保留低成本诊断字段（cookieKeys、host）
- [ ] 页面渲染验证位（IP + 指纹），前后端肉眼可对齐
