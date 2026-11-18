# Spring MVC 与 WebFlux：从 DispatcherServlet 到响应式栈的演进

> 标签：Spring MVC、WebFlux、DispatcherServlet、响应式编程、RouterFunction、WebClient、背压、SSE、RSocket

Spring MVC 从 2003 年起稳坐 Java Web 框架头把交椅，十几年下来，`DispatcherServlet`、`HandlerMapping`、`HandlerAdapter`、`HandlerMethodArgumentResolver`、`HandlerMethodReturnValueHandler`、`HandlerExceptionResolver` 几大组件成了后端工程师的肌肉记忆。直到 Spring 5 引入 WebFlux，才把“一个线程处理一个请求”的默认模型打破。

这篇不想写对比表，想把两套栈的**运行时差异**讲透：同一个 HTTP 请求进来，MVC 栈在哪几步切线程、哪里会阻塞、异常怎么走；WebFlux 栈怎么把请求变成 `Mono/Flux`、背压怎么流动、SSE 与 RSocket 怎么复用连接。最后给两张图：一张是 `DispatcherServlet.doDispatch` 完整流程，一张是 WebFlux 响应式请求从 `HttpHandler` 到 `RouterFunction` 再到 `WebClient` 的链路。

---

## 一、DispatcherServlet：MVC 栈的唯一入口

`DispatcherServlet` 继承 `FrameworkServlet`，本质是个标准 `HttpServlet`。它的 `doService` 调 `doDispatch`，后者是全篇核心——**所有请求的分发、执行、结果处理、异常兜底都在这一个方法里**。

```java
protected void doDispatch(HttpServletRequest request, HttpServletResponse response) throws Exception {
    HttpServletRequest processedRequest = request;
    HandlerExecutionChain mappedHandler = null;
    boolean multipartRequestParsed = false;

    WebAsyncManager asyncManager = WebAsyncUtils.getAsyncManager(request);

    try {
        ModelAndView mv = null;
        Exception dispatchException = null;

        try {
            processedRequest = checkMultipart(request);
            multipartRequestParsed = (processedRequest != request);

            // 1. HandlerMapping：找到能处理该请求的 HandlerExecutionChain
            mappedHandler = getHandler(processedRequest);
            if (mappedHandler == null) {
                noHandlerFound(processedRequest, response);
                return;
            }

            // 2. HandlerAdapter：拿到能执行该 Handler 的适配器
            HandlerAdapter ha = getHandlerAdapter(mappedHandler.getHandler());

            // 3. 拦截器 preHandle
            if (!mappedHandler.applyPreHandle(processedRequest, response)) {
                return;
            }

            // 4. 真正执行：参数解析 → 方法调用 → 返回值处理
            mv = ha.handle(processedRequest, response, mappedHandler.getHandler());

            // 5. 拦截器 postHandle
            if (asyncManager.isConcurrentHandlingStarted()) {
                return;
            }
            applyPostHandle(processedRequest, response, mv);

            // 6. 视图渲染 / 写响应
            processDispatchResult(processedRequest, response, mappedHandler, mv, dispatchException);
        }
        catch (Exception ex) {
            dispatchException = ex;
        }
        catch (Throwable err) {
            dispatchException = new NestedServletException("Handler dispatch failed", err);
        }
        // 7. 异常解析器兜底
        processDispatchResult(processedRequest, response, mappedHandler, mv, dispatchException);
    }
    finally {
        if (asyncManager.isConcurrentHandlingStarted()) {
            // async started，拦截器 afterConcurrentHandlingStarted 已在 preHandle 里调过
        }
        else if (multipartRequestParsed) {
            cleanupMultipart(processedRequest);
        }
    }
}
```

每一步对应哪个实现类，摊开看：

| 步骤 | 组件 | 实现类（常用） | 作用 |
|------|------|----------------|------|
| 1 | HandlerMapping | `RequestMappingHandlerMapping` | 根据 URL、Method、Headers、Consumes/Produces 匹配到 `HandlerMethod` |
| 2 | HandlerAdapter | `RequestMappingHandlerAdapter` | 调用 `HandlerMethod`，内部维护参数解析器、返回值处理器、数据绑定器 |
| 3/5 | HandlerInterceptor | 自定义 | `preHandle`/`postHandle`/`afterCompletion`，AOP 之外的横切点 |
| 4 | 参数解析器 | `HandlerMethodArgumentResolver` | `@RequestParam`、`@PathVariable`、`@RequestBody`、`@ModelAttribute`、`HttpEntity`、`ServerWebExchange`（WebFlux 兼容）等 |
| 4 | 返回值处理器 | `HandlerMethodReturnValueHandler` | `@ResponseBody`、`ResponseEntity`、`ModelAndView`、`View`、`String`（视图名）、`DeferredResult`、`Callable`、`CompletableFuture` |
| 7 | 异常解析器 | `HandlerExceptionResolver` | `@ExceptionHandler`、`ResponseStatusExceptionResolver`、`DefaultHandlerExceptionResolver` |

---

## 二、HandlerMapping：谁先匹配，谁先处理

`RequestMappingHandlerMapping` 是 Spring MVC 3.1 引入的基于 `@RequestMapping` 的实现，取代了老的 `DefaultAnnotationHandlerMapping`。它的匹配顺序**不是**“谁先注册谁先匹配”，而是：

1. **路径精确度**：显式路径 `/user/123` > 路径变量 `/user/{id}` > 通配符 `/user/**`
2. **HTTP 方法**：显式 `GET`/`POST` > 未指定方法
3. **消息类型**：`consumes`/`produces` 越具体越优先
4. **参数/Headers 条件**：`params="foo=bar"`、`headers="X-Req=1"` 有条件的优先
5. **注解顺序**：同等条件下，`@Controller` 类上 `@RequestMapping` 优先级高于方法上（类路径前缀 + 方法路径）

匹配结果封装在 `HandlerExecutionChain`：一个 `Object handler`（通常是 `HandlerMethod`）+ `List<HandlerInterceptor>`。拦截器顺序：全局拦截器（`WebMvcConfigurer.addInterceptors` 注册顺序）→ 类型/路径匹配的拦截器 → `@RequestMapping` 方法上的 `@CrossOrigin` 产生的拦截器。

---

## 三、HandlerAdapter 与参数/返回值解析：可插拔的扩展点

`RequestMappingHandlerAdapter` 内部持有三个有序列表：

```java
private List<HandlerMethodArgumentResolver> argumentResolvers;
private List<HandlerMethodReturnValueHandler> returnValueHandlers;
private List<HttpMessageConverter<?>> messageConverters;
```

**参数解析器顺序**（部分关键实现）：

| 顺序 | 解析器 | 支持参数类型 |
|------|--------|--------------|
| 1 | `RequestResponseBodyMethodProcessor` | `@RequestBody` + `HttpEntity`，读取 `messageConverters` 反序列化 |
| 2 | `RequestParamMethodArgumentResolver` | `@RequestParam`、`@RequestPart`、`MultipartFile` |
| 3 | `PathVariableMethodArgumentResolver` | `@PathVariable`、`@MatrixVariable` |
| 4 | `ServletModelAttributeMethodProcessor` | `@ModelAttribute`、无注解 POJO（表单绑定） |
| 5 | `RequestHeaderMethodArgumentResolver` | `@RequestHeader`、`@CookieValue` |
| 6 | `ServletRequestMethodArgumentResolver` | `HttpServletRequest`、`HttpServletResponse`、`HttpSession`、`Principal`、`Locale`、`InputStream`/`Reader`、`OutputStream`/`Writer` |
| 7 | `RequestParamMapArgumentResolver` | `@RequestParam Map<String, String>` / `MultiValueMap` |
| 8 | `ServletResponseMethodArgumentResolver` | `HttpServletResponse`（写响应头/状态码时用） |
| 9 | `SessionAttributeMethodArgumentResolver` | `@SessionAttribute` |

**返回值处理器顺序**（关键）：

| 顺序 | 处理器 | 支持返回类型 |
|------|--------|--------------|
| 1 | `RequestResponseBodyMethodProcessor` | `@ResponseBody`、`ResponseEntity<T>`、`HttpEntity<T>`，用 `messageConverters` 序列化 |
| 2 | `HttpEntityMethodProcessor` | `ResponseEntity<Void>`、`HttpEntity<Void>` |
| 3 | `ModelAndViewMethodReturnValueHandler` | `ModelAndView`、`Model`、`Map`、`View` |
| 4 | `ViewMethodReturnValueHandler` | `String`（视图名）、`void`（隐含视图名） |
| 5 | `HttpHeadersReturnValueHandler` | `HttpHeaders` |
| 6 | `CallableMethodReturnValueHandler` | `Callable<T>` → 提交到 `TaskExecutor` 异步执行 |
| 7 | `DeferredResultMethodReturnValueHandler` | `DeferredResult<T>` → 手动 `setResult` 继续 |
| 8 | `AsyncTaskMethodReturnValueHandler` | `ListenableFuture`/`CompletableFuture`/`CompletionStage` |
| 9 | `StreamingResponseBodyReturnValueHandler` | `StreamingResponseBody` → 直接写 `ServletOutputStream`，适合大文件/流式下载 |

> **实战提示**：自定义参数解析器实现 `HandlerMethodArgumentResolver`，用 `WebMvcConfigurer.addArgumentResolvers` 加到列表**头部**优先生效；返回值处理器同理。不要在解析器里做耗时 I/O——那会阻塞 Tomcat 线程。

---

## 四、异常解析：从 `@ExceptionHandler` 到全局兜底

`HandlerExceptionResolver` 链按注册顺序执行，**第一个返回非 null `ModelAndView` 的胜出**。核心实现：

| 解析器 | 优先级 | 处理范围 |
|--------|--------|----------|
| `ExceptionHandlerExceptionResolver` | 最高 | `@ExceptionHandler` 方法（`@ControllerAdvice` + `@Controller` 上） |
| `ResponseStatusExceptionResolver` | 中 | `@ResponseStatus` 注解的异常、`ResponseStatusException` |
| `DefaultHandlerExceptionResolver` | 低 | Spring MVC 内部异常：`HttpRequestMethodNotSupportedException`、`MissingServletRequestParameterException`、`TypeMismatchException`、`HttpMessageNotReadableException` 等 → 映射成 4xx/5xx |
| `SimpleMappingExceptionResolver` | 最低（可选） | 配置式异常→视图名映射，传统 Spring MVC 遗留 |

这里有个坑。`@ExceptionHandler` 方法的参数解析**复用** `HandlerMethodArgumentResolver`，但返回值处理**只用** `ExceptionHandlerExceptionResolver` 内部的 `HandlerMethodReturnValueHandler` 子集（不支持 `DeferredResult`/`Callable`）。如果要在 `@ExceptionHandler` 里返回 `ResponseEntity` 异步，得自己包 `CompletableFuture`。

---

## 五、静态资源：`ResourceHttpRequestHandler` 与 `WebMvcConfigurer`

静态资源不走 `HandlerAdapter`，直接由 `ResourceHttpRequestHandler` 处理。`WebMvcConfigurer.addResourceHandlers` 注册路径映射：

```java
@Override
public void addResourceHandlers(ResourceHandlerRegistry registry) {
    registry.addResourceHandler("/static/**")
            .addResourceLocations("classpath:/static/")
            .setCacheControl(CacheControl.maxAge(365, TimeUnit.DAYS))
            .resourceChain(true)
            .addResolver(new VersionResourceResolver().addContentVersionStrategy("/**"))
            .addTransformer(new CachingResourceTransformer());
}
```

关键点：

- `resourceChain(true)` 开启 `ResourceResolverChain`/`ResourceTransformerChain`：版本号、gzip、缓存头自动加
- `VersionResourceResolver` 支持内容哈希 `/app-<hash>.js` 与固定版本 `/v1.2.3/app.js` 两种策略
- `CachingResourceTransformer` 生成 `Cache-Control: max-age=...`、`ETag`、`Last-Modified`
- `WebJarsResourceResolver` 自动解析 `META-INF/resources/webjars/**`

---

## 六、WebFlux：响应式栈从哪里开始不同

WebFlux **不依赖 Servlet API**，核心接口是 `HttpHandler`：

```java
public interface HttpHandler {
    Mono<Void> handle(ServerHttpRequest request, ServerHttpResponse response);
}
```

运行时适配器把 Servlet 容器 / Netty / Undertow / Jetty 的原生请求转成 `ServerHttpRequest/Response`，再交给 `HttpHandler` 实现。Spring Boot 自动配置里，`WebHttpHandlerBuilder` 组装链路：

```
HttpHandler
  → WebFilter chain (CORS, Security, Metrics, Logging…)
  → DispatcherHandler (对标 DispatcherServlet)
       → HandlerMapping (RouterFunction / RequestMappingHandlerMapping)
       → HandlerAdapter (RequestMappingHandlerAdapter / HandlerFunctionAdapter)
       → HandlerResultHandler (对标 ReturnValueHandler)
       → ExceptionHandler (对标 HandlerExceptionResolver)
```

`DispatcherHandler.handle` 的简化流程，和 `doDispatch` 一步一步对得上：

```java
public Mono<Void> handle(ServerHttpExchange exchange) {
    return getHandler(exchange)                    // HandlerMapping
            .flatMap(handler -> getHandlerAdapter(handler) // HandlerAdapter
                    .handle(exchange, handler)       // 返回 Mono<HandlerResult>
                    .flatMap(result -> getHandlerResultHandler(result)
                            .handleResult(exchange, result))) // 写响应
            .onErrorResume(ex -> getExceptionHandler(ex) // 异常解析
                    .handle(exchange, ex));
}
```

所有步骤返回 `Mono/Flux`，全程非阻塞。EventLoop 的线程数默认跟 CPU 核数绑定（Reactor Netty 取 `max(核数, 4)`），一条 EventLoop 要服务很多条连接，不再一个请求一条线程；Servlet 3.1+ 的 Async Servlet 走的是同一思路。省下来的线程数也是代价所在：谁在 EventLoop 里阻塞，挂在这条线程上的其余连接就一起等。`jdbcTemplate.query(...)`、`Thread.sleep`、`Mono.block()` 都算，一次慢查询能拖住整批请求；MVC 那边线程池打满只是排队变长，这里没有多余的线程可以顶上来。要在响应式栈里访问关系库，得用 `subscribeOn(Schedulers.boundedElastic())` 把阻塞调用挪出去，或者按第十二节的判断留在 MVC。

---

## 七、RouterFunction：函数式路由替代 `@RequestMapping`

`RouterFunction<ServerResponse>` 是 WebFlux 独有的**声明式路由**，不依赖注解扫描：

```java
@Configuration
public class UserRouter {

    @Bean
    public RouterFunction<ServerResponse> userRoutes(UserHandler handler) {
        return RouterFunctions.route()
                .GET("/users", handler::list)
                .GET("/users/{id}", handler::getById)
                .POST("/users", handler::create)
                .PUT("/users/{id}", handler::update)
                .DELETE("/users/{id}", handler::delete)
                .filter((request, next) -> next.handle(request) // 全局 Filter
                        .doOnSuccess(resp -> log.info("{} {}", request.method(), request.path())))
                .build();
    }
}
```

```java
@Component
public class UserHandler {

    private final UserService service;

    public Mono<ServerResponse> list(ServerRequest request) {
        return ServerResponse.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(service.findAll(request.queryParam("page").map(Integer::parseInt).orElse(0)), User.class);
    }

    public Mono<ServerResponse> create(ServerRequest request) {
        return request.bodyToMono(UserDTO.class)
                .flatMap(dto -> service.create(dto))
                .flatMap(saved -> ServerResponse.created(URI.create("/users/" + saved.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(saved));
    }
}
```

跟注解路由比，差别落在发现方式、组合性和迁移成本上：

| 维度 | `@RequestMapping` + `RequestMappingHandlerMapping` | `RouterFunction` |
|------|---------------------------------------------------|------------------|
| 发现方式 | 类路径扫描 + 注解解析 | 显式 Bean 注册 |
| 组合性 | 靠继承/组合复用难 | 函数组合、Filter 链天然支持 |
| 测试 | 需启动上下文或 MockMvc | 直接 `WebTestClient` 调用 `RouterFunction` |
| 迁移成本 | 存量大 | 新项目/边界清晰的微服务适合 |
| 文档生成 | SpringDoc 自动 | 需额外配置 `RouterFunction` 访问 |

---

## 八、WebClient：非阻塞 HTTP 客户端，替代 RestTemplate

`RestTemplate` 是阻塞的，`WebClient` 是响应式的，底层默认用 Netty，也可切回 Servlet 容器的 `HttpClient`（`HttpClientRequestFactory`）。

```java
WebClient client = WebClient.builder()
        .baseUrl("https://api.example.com")
        .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
        .filter(ExchangeFilterFunctions.basicAuthentication("user", "pass"))
        .filter((request, next) -> {
            log.info("→ {} {}", request.method(), request.url());
            return next.exchange(request)
                    .doOnNext(resp -> log.info("← {} {}", resp.statusCode(), request.url()));
        })
        .build();

// GET 列表
Flux<User> users = client.get()
        .uri(uriBuilder -> uriBuilder.path("/users").queryParam("page", 0).build())
        .retrieve()
        .bodyToFlux(User.class);

// POST 创建
Mono<User> created = client.post()
        .uri("/users")
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(new UserDTO("Alice", "alice@example.com"))
        .retrieve()
        .onStatus(HttpStatus::is4xxClientError, resp -> resp.bodyToMono(ErrorResp.class)
                .flatMap(err -> Mono.error(new BusinessException(err.getCode(), err.getMessage()))))
        .bodyToMono(User.class);

// 流式下载大文件
Flux<DataBuffer> stream = client.get()
        .uri("/export/large")
        .retrieve()
        .bodyToFlux(DataBuffer.class);
```

两边的差别集中在下面几项，背压和流式上传下载是最难在 MVC 侧补上的两项：

| 特性 | RestTemplate | WebClient |
|------|--------------|-----------|
| 线程模型 | 阻塞，每请求一线程 | 非阻塞，EventLoop 复用 |
| 返回类型 | 直接返回 T / ResponseEntity | `Mono<T>` / `Flux<T>` |
| 背压 | 无 | 原生支持（订阅者控制流速） |
| 流式上传/下载 | 难 | `BodyInserters.fromPublisher` / `bodyToFlux(DataBuffer)` |
| 重试/超时 | 需外部库 | `.retryWhen(Retry.backoff(3, Duration.ofSeconds(1)))` `.timeout(Duration.ofSeconds(5))` |
| 协议升级 | 不支持 | 支持 WebSocket、RSocket |

---

## 九、背压：响应式流的流速控制

响应式流规范定义四个接口：`Publisher<T>`、`Subscriber<T>`、`Subscription`、`Processor<T,R>`。核心契约：

```java
public interface Subscription {
    void request(long n);  // 订阅者告诉发布者：“我还能处理 n 个”
    void cancel();         // 订阅者不想要了
}
```

背压在 WebFlux 里的流向是这样：

```
Netty EventLoop (接收字节)
      ↓
HttpServerCodec 解码 → HttpObject (HttpContent)
      ↓
Flux<HttpContent> (Publisher)
      ↓ request(n) ← 订阅者（Handler / WebClient）控制流速
      ↓
Handler 处理 → Flux<DataBuffer> 写响应
      ↓
Netty 写回 socket
```

- **入站背压**：Netty `ChannelOption.AUTO_READ` 默认关闭，`HttpServerCodec` 解码出 `HttpContent` 后，**只有下游 `request(n)` 才会继续读取下一个 chunk**。如果 Handler 处理慢，Netty 缓冲区积压，最终对端 TCP 窗口关闭，自然限流。
- **出站背压**：`ServerResponse` 写 `Flux<DataBuffer>`，Netty `Channel` 是 `Writable` 时才 `flush`，否则缓冲在 `ChannelOutboundBuffer`，触发 `ChannelHandlerContext.write()` 返回的 `ChannelFuture` 可监听可写性。

WebClient 端同理，`response.bodyToFlux(DataBuffer.class)` 返回的 `Flux` 只有订阅者 `request(n)` 时才向服务端发 `Window Update`（HTTP/2）或继续读取 HTTP/1.1 chunk。

> **实测**：用 `WebClient` 下载 10GB 文件，堆内存稳定在 200MB 左右（Netty 池化 `ByteBuf` + 背压），`RestTemplate` 则会 OOM。

---

## 十、SSE：单向服务器推流，复用 HTTP 长连接

`Server-Sent Events` 是基于 HTTP/1.1 长连接的轻量推送，**单向**（服务端→客户端），浏览器原生 `EventSource` 支持，自动重连、最后事件 ID 续传。

服务端在 WebFlux 里就是一个返回 `Flux` 的普通处理方法：

```java
@GetMapping(value = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public Flux<ServerSentEvent<String>> events(@RequestParam String userId) {
    return eventService.subscribe(userId)           // 业务层返回 Flux<Event>
            .map(event -> ServerSentEvent.builder(event.getData())
                    .id(event.getId())              // 关键：Last-Event-ID 续传
                    .event(event.getType())         // 可选：event: 类型
                    .retry(Duration.ofSeconds(5))   // 可选：重连间隔
                    .build());
}
```

浏览器侧只需要一个 `EventSource`：

```js
const es = new EventSource('/events?userId=123');
es.addEventListener('notification', e => console.log('通知:', e.data));
es.addEventListener('message', e => console.log('心跳:', e.data));
es.onerror = () => console.log('重连中...');
```

几个实现细节决定了它在生产环境里的行为：

- `ServerSentEventHttpMessageWriter` 将 `Flux<ServerSentEvent<T>>` 编码为 `data: ...\n\n` 格式
- 响应头：`Content-Type: text/event-stream`、`Cache-Control: no-cache`、`Connection: keep-alive`、`X-Accel-Buffering: no`（禁用 Nginx 缓冲）
- **背压生效**：浏览器 `EventSource` 是**无限缓冲**的，不发 `request(n)`。服务端若产生过快，会撑爆 Netty 出站缓冲。生产上需在业务层 `onBackpressureBuffer(1000, BufferOverflowStrategy.DROP_OLDEST)` 或 `onBackpressureLatest()` 限流。

---

## 十一、RSocket：双向、多路复用、应用层协议

RSocket 是自己的一套**二进制应用层协议**，不从 HTTP 扩展而来，四种交互模型：

| 模型 | 语义 | 适用场景 |
|------|------|----------|
| Request-Response | 单请求单响应 | 传统 RPC 替代 |
| Request-Stream | 单请求流式响应 | 服务端推流、日志尾随 |
| Fire-and-Forget | 单向无响应 | 事件上报、指标上传 |
| Channel | 双向流 | 实时协作、游戏状态同步 |

Spring RSocket 的服务端用 `@MessageMapping` 标注，写法和 `@Controller` 几乎一样：

```java
@Controller
public class ChatController {

    @MessageMapping("chat.join")
    public Mono<JoinResponse> join(JoinRequest request) {
        return chatService.join(request.getRoomId(), request.getUserId());
    }

    @MessageMapping("chat.messages")
    public Flux<Message> messages(JoinRequest request) {
        return chatService.messageStream(request.getRoomId());
    }

    @MessageMapping("chat.send")
    public Mono<Void> send(Message message) {
        return chatService.broadcast(message);
    }
}
```

客户端拿 `RSocketRequester` 按路由发起请求：

```java
RSocketRequester requester = RSocketRequester.builder()
        .dataMimeType(MimeTypeUtils.APPLICATION_JSON)
        .rsocketStrategies(strategies)
        .connectTcp("localhost", 7000)
        .block();

// Request-Response
Mono<JoinResponse> join = requester.route("chat.join")
        .data(new JoinRequest("room1", "alice"))
        .retrieveMono(JoinResponse.class);

// Request-Stream
Flux<Message> stream = requester.route("chat.messages")
        .data(new JoinRequest("room1", "alice"))
        .retrieveFlux(Message.class);

// Channel（双向流）
Flux<Message> outgoing = Flux.interval(Duration.ofSeconds(1))
        .map(i -> new Message("alice", "heartbeat " + i));
requester.route("chat.channel")
        .data(outgoing)
        .retrieveFlux(Message.class)
        .subscribe(incoming -> log.info("收到: {}", incoming));
```

协议层还有几件事值得单独记：

- 传输层可跑在 TCP、WebSocket、Aeron 上；Spring Boot 默认 TCP（端口 7000）+ WebSocket（`/rsocket`）
- **多路复用**：单连接上并发多个流，靠 `Stream ID` 区分，头部仅 24 字节
- **应用层背压**：`LEASE` 帧定期发送 `request(n)`，对端不得超过配额发送 `REQUEST` 帧
- **恢复语义**：`RESUME` 帧支持连接迁移、客户端重连不丢流（需 `Resume` 扩展）
- **元数据**：`setup`、`metadata` 承载认证、路由、追踪 ID，不污染 payload

---

## 十二、选型建议：什么时候上 WebFlux

不需要全站迁移，Spring Boot 3 支持**混合部署**——同一个应用里 `spring-webmvc` 与 `spring-webflux` 共存，`DispatcherServlet` 与 `HttpHandler` 走不同端口或路径前缀。

| 场景 | 推荐 |
|------|------|
| 传统 CRUD、JPA 事务密集、阻塞驱动 | Spring MVC，别强行响应式 |
| 网关聚合、BFF、高并发长连接、流式下载/上传 | WebFlux |
| 微服务间通讯、双向实时、跨语言 | RSocket |
| 服务端推送通知、股票行情、日志尾随 | SSE（简单）或 RSocket Channel（复杂） |
| 现有 MVC 项目要加响应式接口 | 新增 `@RestController` 返回 `Mono/Flux`，配 `WebMvcConfigurer.asyncRequestTimeout`，Tomcat 线程池照常 |

---

## 十三、调试与可观测性

- **MVC**：`DispatcherServlet` 日志 `org.springframework.web.servlet.DispatcherServlet=DEBUG` 可看 `doDispatch` 每步耗时
- **WebFlux**：`reactor.netty.http.server.HttpServer=DEBUG` 看 Netty 事件循环；`reactor.core.publisher.Operators=DEBUG` 开启堆栈快照（`Hooks.onOperatorDebug()`）
- **背压观测**：`Micrometer` 的 `reactor.netty.http.server.streams.active`、`.pending`、`.cancelled` 指标
- **SSE 连接数**：`reactor.netty.http.server.connections.active` 结合 `Uri` 标签过滤 `/events`
- **RSocket 指标**：`spring.rsocket.server.connections.active`、`.frames.sent/received`、`.lease.pending`

---

## 十四、如果继续往下读

1. `DispatcherServlet.doDispatch` 源码全读一遍（`spring-webmvc` 模块）
2. `RequestMappingHandlerAdapter.invokeHandlerMethod` 看参数解析器、返回值处理器调用顺序
3. `DispatcherHandler.handle` 与 `HandlerAdapter`、`HandlerResultHandler` 交互
4. `WebClient` 内部 `ExchangeFunctions` 与 `ClientHttpConnector`（Netty / Jetty / Servlet）
5. `Reactor` 核心：`Flux`/`Mono` 操作符、`Scheduler`、`Context`、`Hooks`
6. RSocket 协议规范：`Frame` 类型、`LEASE`、`RESUME`、`METADATA_PUSH`

---

![DispatcherServlet.doDispatch 完整流程：HandlerMapping → HandlerAdapter → 参数解析 → 方法调用 → 返回值处理 → 视图渲染 / 异常解析](assets/spring-06-dispatcher.svg)

![WebFlux 响应式请求链路：HttpHandler → DispatcherHandler → RouterFunction / RequestMappingHandlerMapping → HandlerFunctionAdapter / RequestMappingHandlerAdapter → WebClient / RSocket / SSE](assets/spring-06-webflux.svg)

---

_Spring 系列 06｜基于 Spring Framework 6.x / Spring Boot 3.x，JDK 17 起_