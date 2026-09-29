# DrizzlePal 架构速查记忆

## 三工程定位

| 工程 | 技术栈 | 核心职责 | 端口范围 |
|------|--------|----------|----------|
| **infrastructure** | Docker Compose | 中间件服务编排 | 10000-39999 |
| **backend** | Java 17 + Spring Boot 3.5 | 业务逻辑 + API | 9000-9999 |
| **frontend** | Next.js 16 + React 19 + Taro 4 | 用户界面 + 小程序 | 3000 |

---

## Backend 模块速查

```
commons/
├── security   → JWT/Token 认证
├── web        → 异常处理/TraceId
├── rpc        → Dubbo 过滤器（上下文透传单一 attachment）
├── gateway    → 日志/限流/统计（MVC+WebFlux 双栈）
├── logging    → 异步日志/文件策略
├── cache      → 公共缓存：本地/Redis/二级(L1+L2)策略，LRU/LFU/FIFO/TTL，
│                miss 自动刷新 + CacheWarmer 预热 SPI + Pub/Sub 失效广播
├── jdbc/ai/agent → 其余基础能力
└── test       → 测试基础设施（TestIo 埋点扩展）

domains/
├── common     → 共享抽象 (分层异常/DO基类/仓储基类/PageResult/TreeBuilder)
├── auth       → RBAC + 数据权限（权限读路径缓存 TWO_LEVEL）
├── tag        → 标签管理（标签树/单项缓存 LOCAL 60s）
├── schedule   → 日程
├── content    → 内容管理
├── workflow   → 工作流引擎
└── medgo      → 医院挂号（子域化，子域可独立启动为微服务）
    ├── shared        → 子域共享值对象（StaffingDoctorInfo/ShiftBookingInfo）
    ├── staffing     → 科室医生：api/domain/application/infrastructure/bootstrap
    ├── shift        → 号源排班：同上四层（跨域消费 staffing 经 Dubbo 门面）
    ├── registration → 挂号单：同上（跨域消费 shift）
    └── bootstrap    → 聚合启动（单进程托管三子域）

bootstrap → 根启动占位
gateway   → API 网关 (Spring Cloud Gateway WebFlux)
tools/nacos-config-init → （规划中）配置初始化工具
```

**medgo 双形态启动**：聚合 bootstrap(9050) 单进程 + 进程内 Dubbo injvm；子域独立 bootstrap
（staffing 9070/shift 9080/registration 9090）经注册中心。跨子域 port 定义在**消费方 domain**，
提供方只暴露 api 门面（`@Component @DubboService extends AbstractApiService`）；
消费端 `XxxDubboReferenceConfig`（`@Profile("microservice")` + ReferenceBean）。

---

## Backend 端口分配（每域 +0/+1/+2/+3 = HTTP/Dubbo/Metadata/QOS）

| 服务 | HTTP | Dubbo | Metadata | QOS |
|------|------|-------|----------|-----|
| Gateway | 9000（本地 .env 9005） | - | - | - |
| Auth | 9010 | 9011 | 9012 | 9013 |
| Tag | 9020 | 9021 | 9022 | 9023 |
| Schedule | 9030 | 9031 | 9032 | 9033 |
| Content | 9040 | 9041 | 9042 | 9043 |
| medgo 聚合 | 9050 | 9051 | 9052 | 9053 |
| workflow | 9060 | 9061 | 9062 | 9063 |
| medgo-staffing | 9070 | 9071 | 9072 | 9073 |
| medgo-shift | 9080 | 9081 | 9082 | 9083 |
| medgo-registration | 9090 | 9091 | 9092 | 9093 |

> medgo 三个子域端口仅在「独立启动形态」使用；当前交付形态是 **medgo 聚合**（单进程托管
> staffing/shift/registration 全部子域，9050），子域 bootstrap 无独立镜像、无
> release/deploy job、不在 compose 中，因此网关只配聚合路由（`/api/medgo/**`、
> `/api/admin/medgo/**`、`/docs/medgo/**`）。曾因同时配子域精确 Path 路由导致已部署的
> 聚合服务被 503 遮蔽。

---

## 缓存组件速查（commons/cache）

- **策略自动切换**：`drizzlepal.cache.type` 显式优先；未配置时 microservice profile →
  TWO_LEVEL，单体 → LOCAL；Redis 不可用兜底回退 LOCAL（工厂分派 `CacheManagerFactory`）
- **per-cache-name specs**：`drizzlepal.cache.specs.<name>.{capacity,expireAfterWrite,
  expireAfterAccess,evictionPolicy}` 按缓存名独立；`default-spec` 兜底；L1 TTL 用
  `l1ExpireAfterWrite`
- **接口**：`get(key,type)`（不刷新）/ `get(key,type,loader)`（miss 自动刷新，锁内
  double-check 防击穿）/ `refresh`（强制刷新，loader 由使用方函数式接口提供）
- **失效**：写路径 evict/evictAll + Redis Pub/Sub 广播（channel
  `drizzlepal:cache:invalidate`，忽略自身消息）
- **预热**：实现 `CacheWarmer`（cacheName/warm/order）自动装配执行
- **已接入**：auth 权限读路径（TWO_LEVEL，4 区域）、tag 树/单项（LOCAL 60s）
- **配置源**：`backend/config/nacos/*.yaml` → `backend/scripts/nacos-import.sh` upsert
  到 Nacos（drizzlepal 命名空间），随 git 管理幂等覆盖

---

## Nacos 速查（鉴权集群 3.1）

| 项 | 值 |
|----|----|
| 集群节点 | dev-nacos-node1/2/3：18948 / 18951 / 18954（console 18842-18844） |
| 存储 | MySQL MGR：nacos 库 @ 127.0.0.1:16033（ProxySQL 读写口） |
| 鉴权 | 开启；管理员 nacos / DevNacos@123456（backend/.env NACOS_PASSWORD） |
| 命名空间/group | drizzlepal / drizzlepal（Dubbo 独立 `-dubbo` 后缀 group） |
| 免鉴权单机 | 18840（nacos-without-auth，备用） |
| 配置初始化 | `bash backend/scripts/nacos-import.sh`（幂等 upsert，v3 登录端点） |

**踩坑**：Nacos 3.1 的 v1 登录端点在集群鉴权下 500，须用 `/nacos/v3/auth/user/login`；
管理员须先经 `/nacos/v3/auth/user/admin` 初始化；MySQL nacos 库须先导入官方
`mysql-schema.sql`（镜像内 /home/nacos/conf/）。

**Nacos 密码禁用字符（Dubbo 致命坑）**：密码不得包含 `#`、`?`、`/`。Dubbo 3.3 的
`NacosRegistryFactory`/`NacosServiceDiscoveryFactory.createRegistryCacheKey` 会执行
`URL.valueOf(url.toServiceStringWithoutResolving())` 往返解析，而
`toServiceStringWithoutResolving()` 会把 userinfo（`nacos:<pwd>@`）写回字符串、
不带参数；`URLStrParser.parseURLBody` 遇 `#` 截断 body（`/` 提前成为 path 起点），
随后 `Integer.parseInt(hostEndIdx+1, endIdx)` 对空串解析 →
`NumberFormatException: For input string: ""`，所有 Dubbo 服务在 export 阶段启动失败。
诊断陷阱：`URL.toString()` 走 `buildString(false,true)` **故意隐藏 userinfo**，
日志里打印的 registry URL 看不到凭据，因此容易误判为地址/多节点问题。
凭据只能走 userinfo（`dubbo.registry.username/password`），改成 registry address 的
query 参数虽也能透传给 nacos-client，但会让密码出现在 URL 日志中，不采用。

---

## Frontend 结构速查

```
apps/
├── web        → 管理端 (Next.js 16 App Router)
├── ui-docs    → 组件文档 (MDX + Playground)
└── med-go     → 挂号小程序 (Taro 4 + React，weapp/h5)

packages/
├── ui         → 共享 UI 组件 (@workspace/ui)
├── taro-ui    → 小程序组件
├── business-ui / commons → 业务组件/公共逻辑
├── domains    → 域 API/领域层 (transport-agnostic)
└── eslint-config / typescript-config → 共享预设
```

---

## Infrastructure 服务速查

| 服务 | 端口 | 用途 |
|------|------|------|
| etcd 3.5 | 12379-12381 | Patroni DCS（PG 集群必需先启动） |
| PostgreSQL 18 HA (Patroni×3 + HAProxy) | 15450 读写 / 15432-15434 节点直连 | 主数据库（每域独立 schema） |
| MySQL 8.0 MGR + ProxySQL | 16033 读写 | Nacos 集群存储 |
| Redis 7.2 Cluster | 17379-17384 | 缓存/会话 |
| Nacos 3.1 集群 | 18948/18951/18954 | 注册/配置中心（鉴权） |
| Elasticsearch 8.15 | 19200-19202 | 内容搜索 |
| MinIO | 19000-19005 | 对象存储 |
| Nexus3 / Jenkins / Gitea / SonarQube | 18081 / 18082 / 13000 / 19900 | DevOps |

**PG 栈启动顺序**：etcd → patroni 三节点（自动选主）→ haproxy。
**踩坑**：重建的挂载目录须 `chown 999:999`（容器内 postgres uid）；etcd 数据卷残留
旧集群元数据会让 patroni 卡死 bootstrap，须清空重建；PG 全新集群后需重建 `devuser`
角色与各域 schema，业务表随各域服务 Liquibase 自动重建。

---

## 集成测试规范（全容器化，零外部依赖）

- PG / Redis / Nacos 一律 Testcontainers（auth 基类 `AbstractIntegrationTest` 静态单例容器）
- **Nacos 容器坑**：v2.4.3-slim 内置 JDK8 在 cgroup v2 宿主上 micrometer NPE——entrypoint
  wrapper 注入 `-XX:-UseContainerSupport`；gRPC 端口=主端口+1000 硬偏移 → 固定端口绑定
  28848→8848、29848→9848（集成测试串行执行，端口互不冲突）
- auth 基类 `@ActiveProfiles({"integration","microservice"})`；`application-integration.yml`
  指向容器 Nacos 28848
- 集成测试一次只跑一个类：`-Dapi.version=1.44 -Dtest=<类> -DfailIfNoTests=false clean test`
- 所有测试埋点 `TestIo.input/output`，报告 `scripts/test-report.sh`

---

## 关键命令速查

```bash
# 启动全部基础设施（顺序：etcd/nacos/mysql → postgres-18-cluster → redis → 其它）
cd infrastructure && bash docker/scripts/dev.sh up-all

# 构建后端 (Java 17；工作目录必须在 backend/，checkstyle 相对路径依赖)
JAVA_HOME=/home/songyu/data/mise/installs/java/liberica-17.0.16+12 \
/home/songyu/data/mise/installs/mvnd/1.0.6/maven-mvnd-1.0.6-linux-amd64/bin/mvnd \
  -e -s settings/settings.xml -f pom.xml '-Dmaven.test.skip=true' clean compile

# 质量门禁（Checkstyle+PMD+SpotBugs）
mvnd -s settings/settings.xml -f domains/tag/pom.xml -Pchecks clean install

# 启动前端
cd frontend && pnpm install && pnpm --filter web dev
```

---

## 架构核心规则

1. **六边形架构**: api → infrastructure → application → domain (由外向内依赖)
2. **域隔离**: 每个业务域独立数据库 schema、独立部署
3. **域间通信**: Dubbo RPC；跨子域 port 定义在消费方 domain，提供方暴露 api 门面
4. **统一入口**: Gateway 路由转发（`/api/<域>/**`、`/api/admin/<域>/**`、`/docs/<域>/**`）
5. **配置分两层**: 启动必需/敏感信息 → 本地 yml + `.env`；可调业务参数 → Nacos
   （microservice profile `optional:nacos:` 导入，drizzlepal 命名空间）
6. **缓存策略**: 微服务 TWO_LEVEL（L1 本地短 TTL + L2 Redis + 广播）、单体 LOCAL；
   按缓存名独立过期/容量/淘汰策略（specs）
7. **集成测试**: 全 Testcontainers 容器化，禁止依赖宿主机任何外部服务

---

*速查记忆 - 2026-09-28 更新*
