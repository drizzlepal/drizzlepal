# Sentinel 网关限流：单机限流、集群流控与多实例部署

> 归档自 `drizzlepal-tech-blog` | 标签：Sentinel、网关、流量治理

Sentinel 支持分布式网关：对 Spring Cloud Gateway、Zuul 等有专门的适配模块，以路由 ID 和自定义 API 分组为资源，支持按 IP、Header、参数等维度限流和熔断。

## 一、支持哪些网关

| 网关 | 适配方式 |
|---|---|
| Spring Cloud Gateway | 官方适配，sentinel-spring-cloud-gateway-adapter，Spring Cloud Alibaba 也有 starter 封装 |
| Zuul 1.x / 2.x | 官方适配模块 |
| Apache APISIX、Envoy / Istio | 通过 Sentinel 的 Go 版本或集群流控 token server 等方式对接，不属于 Java 版的直接适配，具体方案以官方文档为准 |

![网关层架构：客户端 → 多实例网关 → Sentinel 适配 → 后端服务](assets/sentinel-gateway-01-arch.drawio.svg)

Sentinel 在网关场景下，不是以接口方法为资源，而是以"路由"和"自定义 API 分组"为资源。

## 二、网关限流的两个维度

| 资源类型 | 说明 |
|---|---|
| Route ID | 按网关里配置的路由限流，如 order-service 路由 |
| 自定义 API 分组 | 把一批路径归成一组再限流，如 /order/** 和 /trade/** 归为"交易类 API" |

java
// 自定义 API 分组示例
Set<ApiDefinition> definitions = new HashSet<>();
ApiDefinition api = new ApiDefinition("trade_api")
        .setPredicateItems(new HashSet<ApiPredicateItem>() {{
            add(new ApiPathPredicateItem().setPattern("/order/**")
                    .setMatchStrategy(SentinelGatewayConstants.URL_MATCH_STRATEGY_PREFIX));
        }});
definitions.add(api);
GatewayApiDefinitionManager.loadApiDefinitions(definitions);

网关流控规则（GatewayFlowRule）比普通流控规则多了一些针对请求的维度：

| 能力 | 说明 |
|---|---|
| 按客户端 IP 限流 | 防止单个 IP 刷接口 |
| 按 Header、URL 参数、Cookie 限流 | 比如按用户 ID（放在 Header 里）限流 |
| 请求属性匹配 | 精确、前缀、正则匹配参数值 |
| 流控效果 | 快速失败、匀速排队 |
| 限流后的响应 | 自定义（BlockRequestHandler），可以返回统一的 JSON 或 429 状态码 |

## 三、关键点：这是"单机限流"还是"全局限流"

网关多实例部署时，Sentinel 默认的限流是每个实例各自统计各自限：

网关实例 A：QPS 阈值 100  
网关实例 B：QPS 阈值 100  
网关实例 C：QPS 阈值 100  
→ 整体实际放行最多约 300 QPS（取决于流量分配是否均匀）

要做到真正的全局总量限制，有两种做法：

| 做法 | 说明 |
|---|---|
| 单机阈值 × 实例数 | 最简单，流量被负载均衡较均匀分配时误差可接受；实例数变化要重新调整 |
| 集群流控（Cluster Flow Control） | 部署 Token Server，各网关实例（Token Client）每次请求前向它申请令牌，实现全局统一计数 |

![单机 vs 集群流控：Token Server 实现全局总量限制](assets/sentinel-gateway-02-token-server.drawio.svg)

集群流控的代价：

多一次网络往返，增加延迟。
Token Server 是潜在单点，需要考虑高可用；Sentinel 提供了在失败时退化为单机限流的策略（fallbackToLocalWhenFail）。
部署和运维更复杂。

所以多数场景的取舍是：网关层用单机限流加较大的安全冗余，对必须精确的资源再用集群流控或 Redis 令牌桶等方案。

## 四、规则怎么在多实例间共享

多个网关实例都要加载同一份规则，否则各实例规则不一致。

配置中心（Nacos / Apollo / ZooKeeper）  
        ↑ 控制台发布规则  
  Sentinel Dashboard  
        ↓ 监听  
  网关实例 1、2、3…（通过 datasource 动态加载同一份规则）

在配置中心维护 GatewayFlowRule、ApiDefinition 等规则，网关通过 sentinel-datasource-nacos 之类的模块读取并监听变更。不做持久化的话，规则只在内存里，重启丢失、各实例不一致。官方 Dashboard 默认对网关规则的持久化推送支持有限，通常需要改造或自行对接配置中心，具体支持程度随版本而变，以官方文档为准。

## 五、网关层限流的价值与边界

![两层配合：网关挡总量，服务内保核心资源](assets/sentinel-gateway-03-layered.drawio.svg)

适合在网关做的：

入口总流量控制，保护后端整体。
按 IP、用户、API Key 等维度的限流、防刷。
对特定路由或 API 分组的熔断降级。
黑白名单。

不适合只依赖网关的：

网关限流保护不了服务内部的慢调用和下游依赖（比如服务调数据库、调第三方），这部分要在服务内再接入 Sentinel（熔断、并发线程数限制）。
网关到服务的内部调用（绕过网关的流量）网关管不到。

推荐做法是两层配合：网关挡总量和恶意流量，服务内保护核心资源和调用链。

## 六、一个简化的集成示例

xml
<dependency>
    <groupId>com.alibaba.cloud</groupId>
    <artifactId>spring-cloud-alibaba-sentinel-gateway</artifactId>
</dependency>
<dependency>
    <groupId>com.alibaba.cloud</groupId>
    <artifactId>spring-cloud-starter-alibaba-sentinel</artifactId>
</dependency>

yaml
spring:
  cloud:
    sentinel:
      transport:
        dashboard: localhost:8080      # 控制台地址，网关实例会向它上报
      scg:
        fallback:                      # 被限流后的响应
          mode: response
          response-status: 429
          response-body: '{"code":429,"msg":"请求过于频繁"}'

具体依赖名和配置项会随 Spring Cloud Alibaba 版本调整，以所用版本的官方文档为准。

## 七、一句话总结

Sentinel 支持分布式网关：对 Spring Cloud Gateway、Zuul 等有专门的适配模块，以路由 ID 和自定义 API 分组为资源，支持按 IP、Header、参数等维度限流和熔断；网关多实例部署时，默认是各实例独立的单机限流，要得到全局总量限制，可以用"单机阈值乘以实例数"近似，或使用集群流控（Token Server，注意额外延迟和单点），同时规则要接入 Nacos 等配置中心做持久化和多实例同步；网关层限流还要和服务内部的熔断、限流配合，才能完整保护调用链。
