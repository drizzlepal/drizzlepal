# 网关横切：接口日志、流量统计与限流

> 归档自 `content-008`｜标签：后端开发、工程实践

判断一个横切能力做得好不好，有个很土的办法：在业务代码里搜它的名字。搜得到，说明它漏了。

`commons/gateway` 想做到的是另一件事：业务服务加一个依赖，接口日志、流量统计、限流、请求上下文就都在了；不加，业务代码一行都不受影响。同一个包还要同时供两套运行时使用——Servlet 的业务服务和 Netty 的独立网关。

## 一、先划清边界

横切是与业务正交、可开关的机制。判据只有一条：**明天下线任何一个业务，这些能力不该改一行。**

接口日志、流量统计、限流、请求上下文都符合。反过来，凡是「某个业务需要特殊处理」的东西就不该塞进来。比如某接口要记业务参数摘要，那是业务自己的事，横切层只提供上下文和落点。

这条判据的用处在于挡需求。「顺便在网关里加个业务校验」听起来省事，加完这一层就开始认识业务了，再往后每次业务调整都要动它——横切层一旦有业务知识，就不再横切。

## 二、两套运行时，一份能力

平台横跨两个栈：业务服务与单体聚合跑在 Servlet 容器里（MVC），独立网关跑在 Netty 上（WebFlux，`spring-cloud-starter-gateway-server-webflux`）。同一套能力写两遍是双倍维护，只写一遍就在另一半运行时缺位。

解法落在装配层，不在实现层：

```java
@ConditionalOnWebApplication(type = Type.SERVLET)
class GatewayMvcAutoConfiguration { /* 注册 filter 包 */ }

@ConditionalOnWebApplication(type = Type.REACTIVE)
class GatewayReactiveAutoConfiguration { /* 注册 reactive 包 */ }
```

能力本身是两份实现（`Filter` 与 `WebFilter`），对外只有 starter。业务服务不需要知道自己在哪套运行时里，也不需要为切换运行时改代码。

![一份能力，两套运行时装配](assets/06-dual-runtime.svg)

Filter 顺序是固定的：上下文 +1 → 访问日志 +10 → 统计 +20 → 限流 +30。

这个顺序不是随手排的。上下文必须最先，后面三层都要读 IP、traceId、起始时间；限流必须最后，因为统计在 `finally` 里记状态码——限流要是排在统计前面，被 429 拒掉的请求就进不了分钟桶。等到有人问「为什么突然全是 429」，你手上只有一条上升曲线，没有拒绝原因。

顺序本身就是设计的一部分，只是它藏在一个 `@Order` 里，改起来毫无阻力。所以我倾向于把它写在文档里：改这个数字之前，先想清楚谁在读谁的输出。

顺带交代两个容易对不上的值：独立网关按 `/api/<prefix>/**` 路由到 `lb://<service>`，代码里的默认端口是 9000，本仓 `.env` 覆盖成 9005。代码默认值和环境实际值不一致是常态，写文档时一并说清，排查时才不用两边猜。

## 三、统计：一分钟一个桶

key 是 `gateway:stat:<yyyyMMddHHmm>`，Hash 的 field 是 `方法 路径 状态码`，一次 `HINCRBY` 累加，过期 2 小时：

```java
String field = method + " " + path + " " + status;
redis.opsForHash().increment(key, field, 1);
redis.expire(key, Duration.ofHours(2));
```

分钟桶的好处是读写都不需要聚合：写入一条命令，查询按分钟取几个 key 拼起来就行。2 小时过期是给自己留的余量——实时看板只看最近几分钟，但排查「半小时前那波 5xx」时还得翻得到。

状态码进 field 而不是只统计总量，是因为 200 和 500 混在一起的平均值毫无意义。

这套口径有个已知的粗糙处：`path` 取的是原始 `requestURI`，没有做模板归一化。`/api/articles/123` 和 `/api/articles/456` 会各占一个 field，带 ID 的列表页、详情页在高流量下会把 Hash 撑得很难看，统计出来的「每分钟请求数」也得先自己加总。要做细的话得在写统计前把路径按路由模板归一，这一步目前没有。

## 四、限流：默认关，开之前先想清楚 key

限流走 Redis ZSet 滑动窗口，和上一篇讲的是同一套逻辑：清过期、计数、判定、写入，四步在一段 Lua 里原子完成。这里只讲装配层面的事。

默认是关的（`drizzlepal.gateway.rate-limit.enabled=false`，本仓 `.env` 里对应 `GATEWAY_RATE_LIMIT=false`），并且限流 bean 挂 `@ConditionalOnBean(StringRedisTemplate.class)`。开关和依赖分开管：配置说要不要，依赖决定能不能。

key 的维度默认 `IP_PATH`，也就是「客户端 IP + 路径」。这里有个容易被忽略的坑：路径同样取原始 URI。于是 `/api/articles/1` 和 `/api/articles/2` 是两个独立配额，客户端换个 ID 就换一个桶——遍历式的爬取几乎不受约束，只有死磕同一个 URL 的才会被拦住。

要真按接口限，路径必须先归一到路由模板；要真按人限，维度该是用户 ID 而不是 IP——NAT 出口后面的一堆人共享同一个地址，按 IP 限等于把他们捆成一个人。

超限返回 429，body 由统一的 `ErrorResponse` 序列化，`code=RATE_LIMITED`，message 是「请求过于频繁，请稍后再试」，traceId 一并带上。这一层不做任何自造格式：状态码走 HTTP 语义，错误体走全局约定。

## 五、上下文：一个值对象，两种绑定

`GatewayRequestContext` 是纯值对象：method、path、ip、traceId、起始时间。它不持有任何请求对象，也不做 IO，所以两种运行时可以共用同一个类。

![请求上下文：一次创建，两种绑定](assets/06-context.svg)

差异只在绑定方式：

- MVC 用 `ThreadLocal`，请求结束时在 `finally` 里解绑；
- Reactive 存进 `ServerWebExchange` 的 attributes，随 exchange 走，不依赖线程。

ThreadLocal 不解绑的后果比内存泄漏更直接：线程池复用时，下一个请求会读到上一个请求的 traceId。日志里就会出现两条不相关的请求共享同一个链路 ID，排查时能把人带沟里。

客户端 IP 统一在 `RemoteAddressResolver` 里处理，优先取 `X-Forwarded-For` 首段，缺省回落 `remoteAddr`。这里得说清楚前提：首段只有在最外层是可信代理时才可信，否则它就是客户端自己写的一句话，谁都能填。网关直接暴露在公网时，这个头不能当身份用。

## 六、默认值也是设计

监控类横切常被默认打开，这套包给限流和统计选了默认关，给接口日志选了默认开（`matchIfMissing = true`）。

区别在依赖：接口日志只写本地日志，零外部依赖；统计和限流要 Redis。所以前者的默认值是 `true`，后两者是 `false` 且带 `@ConditionalOnBean`。

这里有个值得留意的行为：`@ConditionalOnBean` 在缺 Redis 时不报错，它只是不装配。配置里写着 `enabled=true`，实际一层都没装上，中间没有任何提示——这种静默失效比启动失败难查得多。我的建议是启动时把「装配了哪几层」打一行日志，代价很小。

我更愿意把能力想成可安装可拆卸的装置：开箱加配置，关箱删配置。真正的难题在中间态——灰度期间一半服务开了限流、一半没开，阈值该按哪边算；升级时配置项改名，老服务读到新 key 会静默失效。默认值只决定第一印象，治理才是长期成本。

## 七、三条规约

1. **依赖保持 optional。** 没有 Redis 也要能起服务，用 `@ConditionalOnBean` 而不是硬依赖；`commons/gateway` 被所有业务服务引用，它多一个强依赖，所有服务就多一个启动前提。
2. **开关走 env / 配置。** `GATEWAY_RATE_LIMIT`、`GATEWAY_STATISTICS` 这类开关不写死在代码里，环境之间的差异不该靠重新打包解决。
3. **异常与响应码不私造。** 429 和它身后的 `ErrorResponse` 统一走全局序列化，traceId 走响应头。横切层一旦开始自造协议，业务侧的错误处理就得跟着写第二套。
