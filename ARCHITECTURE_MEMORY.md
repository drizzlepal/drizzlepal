# DrizzlePal 架构速查记忆

## 三工程定位

| 工程               | 技术栈                         | 核心职责          | 端口范围    |
| ------------------ | ------------------------------ | ----------------- | ----------- |
| **infrastructure** | Docker Compose                 | 中间件服务编排    | 10000-39999 |
| **backend**        | Java 17 + Spring Boot 3.5      | 业务逻辑 + API    | 9000-9999   |
| **frontend**       | Next.js 16 + React 19 + Taro 4 | 用户界面 + 小程序 | 3000        |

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
├── agentic    → 模型提供商管理（provider CRUD；权限资源 api.agentic.providers.*）
 └── medgo      → 医院挂号（子域化，**仅子域微服务形态**，无聚合 bootstrap）
     ├── shared        → 子域共享值对象（StaffingDoctorInfo/ShiftBookingInfo）
     ├── staffing     → 科室医生：api/domain/application/infrastructure/bootstrap
     ├── shift        → 号源排班：同上四层（跨域消费 staffing 经 Dubbo 门面）
     └── registration → 挂号单：同上（跨域消费 shift）

bootstrap → 单体启动（DrizzlepalApplication，profile monolith，9005）
gateway   → API 网关 (Spring Cloud Gateway WebFlux)
tools/nacos-config-init → （规划中）配置初始化工具
```

**medgo 子域形态（唯一形态）**：medgo-staffing（9070）/ medgo-shift（9080）/ medgo-registration（9090）
各自独立 bootstrap + 独立 Nacos 注册 + 独立 schema（`medgo_staffing`/`medgo_shift`/`medgo_registration`）。
跨子域 port 定义在**消费方 domain**，提供方只暴露 api 门面
（`@Component @DubboService `）；消费端 `XxxDubboReferenceConfig`
（`@Profile("microservice")` + ReferenceBean）。旧聚合 bootstrap（9050）及其 `medgo` schema 已移除/废弃。
**注意**：子域 bootstrap pom 必须自带 `spring-cloud-starter-alibaba-nacos-discovery`
（聚合时代曾因缺失导致 HTTP 实例不注册、网关 `lb://` 503）。

---

## Backend 端口分配（每域 +0/+1/+2/+3 = HTTP/Dubbo/Metadata/QOS）

| 服务               | HTTP                   | Dubbo | Metadata | QOS  |
| ------------------ | ---------------------- | ----- | -------- | ---- |
| Gateway            | 9000（本地 .env 9005） | -     | -        | -    |
| Auth               | 9010                   | 9011  | 9012     | 9013 |
| Tag                | 9020                   | 9021  | 9022     | 9023 |
| Schedule           | 9030                   | 9031  | 9032     | 9033 |
| Content            | 9040                   | 9041  | 9042     | 9043 |
| workflow           | 9060                   | 9061  | 9062     | 9063 |
| medgo-staffing     | 9070                   | 9071  | 9072     | 9073 |
| medgo-shift        | 9080                   | 9081  | 9082     | 9083 |
| medgo-registration | 9090                   | 9091  | 9092     | 9093 |
| agentic            | 9110                   | 9111  | 9112     | 9113 |

> agentic 域（`domains/agentic`，provider 主键 varchar(64) 对齐 BaseDO，软删除布尔列）
> 已同时纳入单体 bootstrap（见下），schema `agentic`，权限资源
> `api.agentic.providers.{page,create,update,detail,all,delete}`。

> medgo 域**只有子域微服务形态**（聚合 bootstrap 已删除）。网关按精确 Path 分流：
> `/api/medgo/departments|doctors/**`（含 `/api/admin/medgo/同名`）→ medgo-staffing、
> `/api/medgo/shifts/**` → medgo-shift、`/api/medgo/registrations/**` → medgo-registration；
> 文档前缀 `/docs/medgo-staffing|medgo-shift|medgo-registration/**`。
> 三子域 compose：`backend-medgo-staffing/-shift/-registration.yml`，各有 ci/release/deploy job
> （`backend-ci-medgo-<子域>`、`backend-release-medgo-<子域>`、`deploy-backend-medgo-<子域>`）。
> 数据库 schema：`medgo_staffing` / `medgo_shift` / `medgo_registration`（旧 `medgo` schema 为
> 聚合时代遗留，已无应用写入）。

---

## 组合微服务（多域单进程）模式

多个不相干领域可合并进**一个启动模块**（模块化单体切片）。已落地示例：
`domains/combined/auth-shift/bootstrap`（auth 域 + medgo-shift 子域，HTTP 9100/Dubbo 9101-9103，
schema `auth_shift`，服务名 `drizzlepal-auth-shift`，compose `backend-auth-shift.yml`，
job 三件套 `*-auth-shift`）。

**配方**：

1. bootstrap pom 只依赖各域 `infrastructure`（共享依赖随 domains/common 透传）
   - `nacos-discovery` + `nacos-config`（组合服务也是完整微服务：注册+配置中心都要接）
2. 主类 `@SpringBootApplication(scanBasePackages = "com.drizzlepal")` + `@EnableDubbo` 同域扫描
   （fat jar classpath 上只有参与组合的域，扫描全包即只装配它们）
3. 单数据源 + 汇总 changelog（新建 master `<include>` 两域各自的 master，classpath 相对路径，
   不复制 changeset）；组合域独占 schema（如 `auth_shift`），与单体/独立服务 schema 互不影响
4. profile `microservice`：对**组合外**域的 Dubbo 消费照常走注册中心（示例中 auth→tag、
   shift→staffing 远程调用），组合内不相干域之间零调用
5. **Nacos 配置中心**：resources 加 `application-microservice.yml`（`optional:nacos:
${spring.application.name}.yaml` + `common.yaml`，refresh-enabled）；可调参数放
   `backend/config/nacos/drizzlepal-auth-shift.yaml`，经 `nacos-import.sh` 发布
   （DataId 命名 = 服务名.yaml）
6. 文档零配置：两域 `SpringDocConfig` 的 GroupedOpenApi 自动出 2 个分组（`/docs/auth-shift/v3/api-docs/{auth,medgo-shift}`）
7. 交付件照既定模式：Dockerfile.<名> + compose + ci/release/deploy 三件套

**约束/坑**：

- 同名 Bean 跨域静默覆盖（`allow-bean-definition-overriding`）——customizer 一律按分组挂
- 组合服务与被组合域的独立服务**互斥**（API 路径冲突，同 bootstrap/gateway 关系）；
  网关如需路由组合形态，按 medgo 子域相同方式补精确 Path 路由
- 多域 Maven 聚合的 `relativePath`：子模块嵌套超过一层时父 POM 须显式 `<relativePath>../../pom.xml</relativePath>`
  （Maven 默认只看 `../pom.xml`，否则 `${revision}` 字面量进仓库路径 400）
- 独立 schema 意味着数据不共享：auth_shift 的种子管理员密码需单独设置
  （已设 `admin`/`Admin@123456`）

---

## 单体（bootstrap）纳入新域的配方

`domains/combined/auth-shift` 是**微服务组合**；把某个域并入**单体 bootstrap**（profile
`monolith`，与 gateway 互斥共用 9005）是另一套动作（agentic 已落地）：

1. `bootstrap/pom.xml` 加 `<域>-infrastructure` 依赖，并 **exclude
   `dubbo-spring-boot-starter` / `dubbo-nacos-spring-boot-starter`**（对齐其他域）
2. `bootstrap/src/main/resources/db/changelog/db.changelog-master.xml` 追加本域 master 的
   `<include>`（classpath 相对路径，不复制 changeset）
3. `bootstrap/application.yml` 增本域特有的 `drizzlepal.<域>.*` 配置
   （agentic 需 `drizzlepal.agentic.encryption.key` + `provider.default-model`）
4. **跨域授权零改动**：消费端 `XxxDubboReferenceConfig` 标了 `@Profile("microservice")`，
   单体不加载；提供端 `AuthApiServiceImpl` 是 `@Component`，同进程内被
   `@Resource AuthApiService` 直接本地注入（Dubbo 注解在无 starter 时被忽略）
5. 本域 `@MapperScan`/`GroupedOpenApi`/`@Configuration` 随 `scanBasePackages=com.drizzlepal`
   自动装配，无需显式声明

**单体请求上下文安全坑（2026-10-10 实测修复）**：`TokenContext`（`commons/security`）是
**线程级令牌缓存**，保证同线程只解析一次；但 Tomcat 复用工作线程，若请求结束不清理，
**下一个未认证请求会命中同线程残留令牌 → 403 变 200 的越权**（重启后首个请求正常 403，
跑几次认证请求后再发未认证请求即可复现）。修复：`TraceIdFilter`（`commons/web`，最高优先级
`Filter`）`finally` 内除 `TraceId.clear()` 外一并 `TokenContext.clear()`。新增任何
请求级 ThreadLocal 缓存都必须同点清理。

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

| 项             | 值                                                                  |
| -------------- | ------------------------------------------------------------------- |
| 集群节点       | dev-nacos-node1/2/3：18948 / 18951 / 18954（console 18842-18844）   |
| 存储           | MySQL MGR：nacos 库 @ 127.0.0.1:16033（ProxySQL 读写口）            |
| 鉴权           | 开启；管理员 nacos / DevNacos@123456（backend/.env NACOS_PASSWORD） |
| 命名空间/group | drizzlepal / drizzlepal（Dubbo 独立 `-dubbo` 后缀 group）           |
| 免鉴权单机     | 18840（nacos-without-auth，备用）                                   |
| 配置初始化     | `bash backend/scripts/nacos-import.sh`（幂等 upsert，v3 登录端点）  |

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

### 前端领域层与页面约定（MUST，参考 tags / agentic）

**接口层是工程无关的，放领域包，不放 `app/api`**。分层与后端六边形对齐：

1. `packages/domains/<域>/src/`
   - `domain/index.ts`：实体/值对象（Provider、Tag…），无框架无传输
   - `application/index.ts`：命令/查询 DTO（*Payload/*Query）+ 表单状态（`EMPTY_*_FORM`、`*FormState`）
   - `infrastructure/<域>-api.ts`：**传输无关**的 request 定义，`create<域>Api(request: ApiRequest)`，
     路径用 `toQueryString`（`@workspace/commons/utils/query`），不依赖 Next/浏览器
   - `infrastructure/index.ts`：汇总导出
   - `package.json` 须依赖 `@workspace/commons` + `@workspace/domains-common`，`eslint.config.js`
     复用 `@workspace/eslint-config/base`，`tsconfig.json` 配 `paths`
2. 组合根 `apps/web/lib/<域>-api.ts`：文件头 `"use server"` + `create<域>Api(serverFetch)`，
   **只可导出 async server action 与 `export type`**；表单常量改从
   `@workspace/domains-<域>/application` 直接导入（`"use server"` 文件不能导出常量值）
3. 页面 `apps/web/app/(dashboard)/<域>/.../page.tsx` 是 **async RSC**（`searchParams` 为
   `Promise`），直接 `await lib/<域>-api` 的 server action 取数，把 `initial*` props 传给
   页面本地 client 组件（`.../components/<域>-client.tsx`）
4. client 组件导入 `@/lib/<域>-api` 的 server action 做增删改，成功后 `router.refresh()`
   触发 RSC 重取；复用 `@workspace/business-ui`（AdminToolbar/DialogFooterActions/
   DataTableState）+ `@workspace/ui`（Dialog/Table/Pagination/confirm/sonner）
5. **禁止**在 `app/api/<域>/**` 自建 BFF 路由（`app/api` 仅保留 frame 级
   `session/*`）。曾错误地在 `app/api/agentic/**` + `app/api/agentic/_lib` 建 BFF，
   已全部删除改为上述模式
6. **无侧边栏页面**：`app/(dashboard)/dashboard-shell.tsx` 按 `pathname` 判定
   `isStandaloneSection`（tags / schedules / contents / workflow / medgo / **agentic**）
   走免侧边栏分支，其余走认证侧边栏（`SidebarNav`）。新增这类页面须把其前缀加进该判定
7. **agentic 工作台布局**：`/agentic` 主体是**对话界面**（`components/chat-panel.tsx`，
   顶栏菜单「智能体」指向它），「模型提供商」「工具调用」是右侧 **Drawer**
   （`provider-drawer.tsx` 内含可用的 providers CRUD；`tool-drawer.tsx` 为占位，后端
   未实现）。对话后端同样未实现：发送后经 `sendChatMessage` server action 失败，
   前端显示「对话后端尚未接入」占位。E2E 见 `apps/web/e2e/agentic.spec.ts`
8. **内置标签/类别不可删**：`/tags` 前端对 `builtIn` 的标签/类别不渲染删除入口

---

## Infrastructure 服务速查

| 服务                                   | 端口                              | 用途                             |
| -------------------------------------- | --------------------------------- | -------------------------------- |
| etcd 3.5                               | 12379-12381                       | Patroni DCS（PG 集群必需先启动） |
| PostgreSQL 18 HA (Patroni×3 + HAProxy) | 15450 读写 / 15432-15434 节点直连 | 主数据库（每域独立 schema）      |
| MySQL 8.0 MGR + ProxySQL               | 16033 读写                        | Nacos 集群存储                   |
| Redis 7.2 Cluster                      | 17379-17384                       | 缓存/会话                        |
| Nacos 3.1 集群                         | 18948/18951/18954                 | 注册/配置中心（鉴权）            |
| Elasticsearch 8.15                     | 19200-19202                       | 内容搜索                         |
| MinIO                                  | 19000-19005                       | 对象存储                         |
| Nexus3 / Jenkins / Gitea / SonarQube   | 18081 / 18082 / 13000 / 19900     | DevOps                           |

**PG 栈启动顺序**：etcd → patroni 三节点（自动选主）→ haproxy。
**踩坑**：重建的挂载目录须 `chown 999:999`（容器内 postgres uid）；etcd 数据卷残留
旧集群元数据会让 patroni 卡死 bootstrap，须清空重建；PG 全新集群后需重建 `devuser`
角色与各域 schema，业务表随各域服务 Liquibase 自动重建。

**Redis 7.2 集群必须初始化**：compose 只起 6 个 cluster-enabled 节点，不自动建集群；
未执行 `bash infrastructure/docker/scripts/redis-cluster-init.sh 7.2` 前
`cluster_state=fail/cluster_size=0`，应用所有走 Redis 的请求报
`PartitionSelectorException: Cannot determine a partition for slot N`（登录/会话/缓存全挂，
但 swagger-config 探针 200 → 服务"看起来健康"）。验证：`redis-cli -p 17379 cluster info`
须 `cluster_state:ok, cluster_size:3`。后端只允许连 7.2（application.yml 无 6.2 兜底，
`backend/.env` 已删 `REDIS_6_2_ADDRS`）。**Lettuce 拓扑缓存**：集群组好前启动过的应用进程
持有旧拓扑，须重启应用（或等自适应刷新）才能恢复。

**宿主重启后的恢复顺序与两个坑（2026-09-30 实测）**：

1. 后端/前端容器全是 `restart: no`（前端已从 `unless-stopped` 改为 `no`）→ Docker 守护进程
   重启后**全部不自动恢复**，须手工拉起
2. ES 6 节点会以 **exit 78** 反复起不来：宿主 `vm.max_map_count` 重启后回落 65530，
   ES 绑定非 loopback 即强制 bootstrap 检查（要求 ≥262144）。**已持久化**
   （`/etc/wsl.conf` → `[boot] command=sysctl -w vm.max_map_count=262144`，
   2026-10-06 整机重启后实测有效：宿主与 ES 容器内均为 262144）。
   **禁止在同一文件写 `systemd=true`**（用户实测导致 WSL 启动失败，嫌疑
   `/mnt/c/Users/23177/.wslconfig` 的 `networkingMode=mirrored`）；PID1 仍是 WSL init，
   dockerd 由 `/etc/init.d/docker` 拉起。万一回落，报告值并把命令交给用户：
   `sudo sysctl -w vm.max_map_count=262144`
3. ES/Kafka 数据卷属主须与容器内 uid 一致（当前宿主 `songyu` uid=1000，正好匹配）
4. Nacos node2 偶发端口未就绪 → 单节点重启即可
5. 单体启动很快（~10s 就绪）；`drizzlepal-backend-bootstrap` 与 gateway 互斥，共用 9005
6. **网段/网卡可能整体变化**（2026-10-06 实测：LAN `192.168.0.102`→`192.168.1.11`，
   `eth0`→`eth2`，`.200` VIP 段同变）。`.env` 里的 IP/网卡名是快照，过期会连环出错：
   MinIO `MINIO_HOST_IP` 过期 → `grid: local host () not found in cluster setup` 6 节点全崩；
   keepalived 模板硬编码 `interface eth0` + 挂载死路径 → VIP 从未真正绑定。
   **`dev.sh` 已内置 `export_runtime_host_env()`**（按默认路由探测网卡/实绑 IP/本网段
   `.200`，在 `run()`、`render_templates()`、`up-all`/`down-all` 调用），`.env` 仅作
   检测失败的兜底。校验：
   ```bash
   bash infrastructure/docker/scripts/dev.sh config >/dev/null && echo ok   # 33 个 compose 全过
   ip -4 addr show | grep "inet 192.168.1.200"                              # VIP 是否在
   ```

**Dev 凭据（仅 dev 库）**：种子管理员 `admin` 的密码为 `Admin@123456`
（即 `0009` 种子哈希明文；`public.users` 单体用 + `auth.users`/`auth_shift.users` 微服务用，
三处同步）。注意账号锁定：连续错 5 次 → `AccountLocked`
（解锁 `POST /api/admin/users/super.admin.user/unlock` 或清 `lockout_until`）。
token 15 分钟过期，`POST /api/auth/refresh` 续期。
**前端登录态双轨**：`drizzlepal_session` cookie（服务端读）+ `sessionStorage.auth_user`
（`DashboardShell` 判权限用，只认 `roleIds/permissionIds` 非空）。绕过 UI 直接打
`/api/session/login` 只会拿到 cookie，`sessionStorage` 为空 → 访问 `(dashboard)` 下页面
会被 `router.replace("/")` 弹回首页，看起来像"登录失败"。

---

## 接口文档（OpenAPI/Swagger UI）速查

| 形态           | Swagger UI                                                          | OpenAPI JSON                                                     |
| -------------- | ------------------------------------------------------------------- | ---------------------------------------------------------------- |
| 单体 bootstrap | `/swagger-ui.html`（分组下拉）                                      | `/v3/api-docs`（聚合）或 `/v3/api-docs/{group}`                  |
| 单体分组直达   | `/drizzlepal/apidoc/{group}/swagger`（302 预选 `urls.primaryName`） | `/drizzlepal/apidoc/{group}/json`（forward）                     |
| 微服务         | `/docs/<域>/swagger-ui.html`（经网关直通）                          | `/docs/<域>/v3/api-docs`（基础路径，分组 JSON 为 `.../{group}`） |

- 分组由各域 `SpringDocConfig`（继承 `AbstractDomainSpringDocConfig`）的 `GroupedOpenApi`
  Bean 自动合并：auth/tag/schedule/content/workflow/medgo-staffing/medgo-shift/medgo-registration
- **customizer 必须按分组挂**（`addOpenApiCustomizer(domainOpenApiCustomizer())`）：
  注册为全局 Bean 时 8 个域同名 Bean 在单体因 `allow-bean-definition-overriding` 互相覆盖
- **认证**：`components.securitySchemes.bearerAuth`（HTTP Bearer JWT）+ 根级 `security`；
  匿名路径（`drizzlepal.openapi.anonymous-paths`，默认 `/api/auth/login,/api/auth/refresh`）
  的 operation 显式 `security: []`（**置 null 会继承根级要求**，锁图标照旧显示）。
  UI Authorize 填 accessToken 后 Try it out 自动带 `Authorization: Bearer ...`
- 启动日志按生效配置推导地址（JSON=`{springdoc.api-docs.path}/{group}`、UI=`{springdoc.swagger-ui.path}`），
  `drizzlepal.openapi.group-docs-prefix=/drizzlepal/apidoc`（单体）时额外打"本分组直达"行；
  `springdoc.api-docs.enabled`/`springdoc.swagger-ui.enabled` 为 false 时对应日志一并关闭
- **三坑**：① 不要固定 `springdoc.swagger-ui.configUrl`（会抑制 swagger-config 的 `urls`
  下发 → UI 回退内联 petstore 演示页）；已加 `disable-swagger-default-url: true` 兜底；
  ② springdoc 会按请求前缀动态推导 configUrl 并固化到单例参数，非常规前缀（如字面量
  `{group}`）访问会污染后续所有 initializer——单体分组直达路由因此走独立命名空间
  `/drizzlepal/apidoc`（与 `/swagger-ui`、`/v3/api-docs` 完全隔离）；③ 标题需确定性设置
  `"<分组> API"`（springdoc 预填默认 Info，`info==null` 守卫永不触发 → 所有分组同名）

### 品牌配置（外观设置）

外观记录 `ui.appearance` 的 `branding` 字段：网页标题 + svg/ico/16/32/apple/192/512 图标，
编辑入口为设置页「品牌与标题」区（每行：预览缩略图 + URL 输入 + 上传按钮）。
后端 `SettingValueDO.value` 为 String，schemaless，无需后端改动。

**上传图标 = 内容管理附件文件（不是 data URL）**：

- `POST /api/session/appearance/upload`（multipart `key` + `file`，≤300KB，仅图片类型）
  → `lib/server/branding-assets.ts`：
  1. `ensureAssetsContentId()`：读系统级 `ui.appearance` 的 `branding.assetsContentId`；
     没有就 `createContent({type: MULTIMEDIA, title: "站点品牌图标", visibility: PRIVATE})`
     并回写该字段（专用内容实体，避免散落到业务内容里）
  2. `uploadContentAttachment(contentId, file)` → `POST /api/contents/{id}/attachments`（MinIO）
  3. `fetchContentAttachmentUrl` 换预签名直链
  4. 返回 `{attachmentId, url}`，外观记录里存 **`att:<attachmentId>` 引用**
- 位图在客户端经 canvas 归一为目标尺寸 PNG（`normalizeIconFile`），再作为文件上传；svg/ico 原样
- MinIO 预签名 URL 有效期 1 小时（`drizzlepal.content.storage.presigned-expiry-seconds`），
  **绝不能存进外观记录**；只存 `att:` 短引用（~40 字符）

**消费链路（三处都必须解析 att:）**：

1. `GET /api/session/appearance`：对客户端返回前把 `att:` 换成直链（`resolveBrandingIcons`，
   30 分钟内存缓存）；cookie 仍写**未解析的引用**
2. SSR `generateMetadata()`：**登录态直接读后端有效值**（`fetchEffectiveAppearanceSetting`，
   DB 是权威源），再凭 token 换直链；无 token 回落外观 cookie（匿名只能拿到站内路径图标）
3. 客户端 `AppearanceProvider`：只应用可加载 URL，`att:` 开头直接跳过（否则
   `link[rel=icon]` 变成 `att:xxx` 报 `ERR_UNKNOWN_URL_SCHEME`）；上传控件用上传响应里的
   直链做行内预览与即时展示，输入框显示直链而底层值保持引用

**坑**：

1. 完整外观记录含 base64 data URL 会超 4KB 单 cookie 上限，浏览器**静默丢弃** Set-Cookie
   （curl 能看到、浏览器不存）；`att:` 引用很短，cookie 不会再爆
2. 登录/外观读取时回写 cookie；SSR 先用默认值渲染，hydration 后客户端 effect 纠正
3. 单体模式下 content 域用 `POSTGRES_DEFAULT_JDBC_URL`（表落在 `public` schema，
   不是 `content` schema）——排障时注意查错 schema

---

**启动前后端之前必须先检查基础设施状态**（用户明确要求，固定动作）：

1. **不改任何 `restart:` 策略**——前后端一律保持 `restart: no` 现状，
   基础设施与应用的生命周期由人显式控制，不靠自动重启兜底
2. 拉起应用前逐项确认基础设施健康（不要盲等）：
   ```bash
   cd infrastructure/docker/developments
   docker ps --format "{{.Names}}\t{{.Status}}" | grep -E "dev-|drizzlepal-"   # 逐个看，不用死等
   redis-cli -p 17379 cluster info | grep -E "cluster_state|cluster_size"       # ok / 3
   curl -s http://127.0.0.1:18948/nacos/v1/console/health/readiness              # UP
   curl -s http://127.0.0.1:19200/_cluster/health | grep -o '"status":"[a-z]*"' # green/yellow
   curl -s -o /dev/null -w "minio=%{http_code}\n" http://127.0.0.1:19000/minio/health/live
   docker run --rm --network host -e PGPASSWORD=DevPg@123456 postgres:18-alpine \
     psql -h 127.0.0.1 -p 15450 -U devuser -d postgres -c "select 1"             # PG HA
   ```
3. 应用侧只探活不重试：单体 `curl -o /dev/null -w '%{http_code}' 127.0.0.1:9005/v3/api-docs/swagger-config`
4. `redis-cluster-init.sh 7.2` 集群初始化、Nacos 建库导入 DataId 等**一次性步骤**在基础设施
   起来后单独确认，不要和启动应用混在一起

---

## Jenkins 流水线（按服务）速查

- **Job 命名**：`backend-ci-<svc>` / `backend-release-<svc>` / `deploy-backend-<svc>`；
  svc ∈ bootstrap/auth/tag/schedule/content/workflow/gateway/medgo-staffing/medgo-shift/
  medgo-registration（+ CI-only：port）。列表来源 `infrastructure/jenkins/seed-jobs.sh`
  的 `BACKEND_SERVICES`/`BACKEND_CI_ONLY_SERVICES`
- **前端同样三件套**：`frontend-ci-<app>` / `frontend-release-<app>` / `deploy-frontend-<app>`，
  app ∈ med-go/web/ui-docs（来源 seed-jobs.sh 的 `FRONTEND_APPS`）。前端**不能只靠本地
  `pnpm dev`/`pnpm e2e`**，改动须实际跑 Jenkins 流水线
  - `frontend-ci-<app>`（`Jenkinsfile.ci`）：Preflight 校验 APP → `pnpm install --frozen-lockfile`
    → `pnpm --filter <app> lint` →（仅 web）`pnpm --filter web typecheck` + `@workspace/ui typecheck`
    →（仅 web）`pnpm --filter web test -- --run`（Vitest 单测）→ `pnpm --filter <app> build`
    →（仅 web）**E2E 阶段（非阻塞）**
  - **E2E 阶段是唯一在后端依赖上跑的一步**：`catchError(buildResult:'SUCCESS',
stageResult:'FAILURE')` 包裹；先 `curl` 探测单体 9005 / 网关 9000，探测不到直接
    `echo ... 跳过`（stage 不标失败）；探测到则 `playwright install chromium` + 跑
    `apps/web/e2e`。因此**后端不在线/浏览器缺失/用例失败都不会让 CI 红**，只在面板上留痕
  - `frontend-release-<app>`（`Jenkinsfile.release`）：版本取 `frontend/apps/<app>/package.json`
    的 `version`（`RELEASE_VERSION` 仅断言）→ 先打并推 git tag `<app>-v<ver>` → Node
    `output: standalone` 镜像 `drizzlepal/<app>:{<ver>,sha-<7>,latest}` → Trivy → 推 Nexus
  - `deploy-frontend-<app>`（`Jenkinsfile.deploy`）：`docker compose -f frontend-<app>.yml
up -d --no-deps --force-recreate`，健康检查=容器 `State.Running=true`
- **seed 脚本直跑会 Permission denied**（`data/jenkins/jobs/` 属主为 jenkins）；
  新增 job 走 Jenkins REST：取同类现有 job 的 `config.xml`，sed 替换
  `<description>` 与 `<defaultValue>`（SERVICE），`POST createItem?name=<新名>`
- **deploy 探针路径按形态区分**（`Jenkinsfile.deploy`）：gateway `/`（任意非 000）、
  bootstrap `/v3/api-docs/swagger-config`、其余服务 `/docs/<域>/v3/api-docs/swagger-config`
  （微服务 springdoc 基础路径在 `/docs/<域>` 下，用默认路径探针会 404 卡死部署）
- release 产物：`docker build -f Dockerfile.<svc> <ctx>`（ctx=Dockerfile 同名模块），
  推 Nexus `drizzlepal/<svc>:<ver>` + `:latest`；镜像内 fat jar + /app/jars 依赖目录

### 发版版本与标签规范（2026-09-30 固化，git tag ↔ docker tag ↔ 构建文件版本必须一致）

- **版本唯一事实来源**
  - 后端：`backend/pom.xml` 的 `<properties><revision>`（全 reactor 用 `${revision}` 继承，
    当前 `1.0.0-SNAPSHOT`）；读到的 `-SNAPSHOT` 自动去掉 → 发版号 `1.0.0`
  - 前端：`frontend/apps/<app>/package.json` 的 `version`（当前三应用均 `2.0.0`）；
    根 `package.json` 仅告警不阻塞（monorepo 根为 private，权威版本在 app 上）
- **禁止**再用 `RELEASE_VERSION` 直接决定版本、也禁止回退到 `TAG_NAME`/`BUILD_NUMBER` 兜底。
  `RELEASE_VERSION` 参数只作**断言**：填了必须与推导值一致（允许带不带 `v` 前缀），不一致直接失败
- **同版本号三件套**
  | 载体 | 形式 | 例 |
  |------|------|-----|
  | git tag（annotated） | `<app\|svc>-v<version>` | `web-v2.0.0`、`bootstrap-v1.0.0` |
  | 正式镜像 | `drizzlepal/<name>:<version>`（不带 v） | `drizzlepal/web:2.0.0` |
  | 回溯镜像 | `drizzlepal/<name>:sha-<短7位>` | `drizzlepal/web:sha-a1b2c3d` |
  | 浮动镜像 | `drizzlepal/<name>:latest`（compose 默认依赖） | — |
  | OCI label | `version` / `revision` / `created` / `source` / `ref.name` | Nexus 界面可查 commit |
- **顺序**：Preflight（读版本+断言+工作区干净+commit）→ **先打并推 git tag** → 打包/构建
  → 推 3 个镜像 tag → Trivy CVE 拦截 → Summary。tag 先于镜像是为了让"发版事实"有唯一记录
- **幂等**：远端 tag 已存在且 peel 后指向同一 commit → 跳过打 tag 继续推镜像（Trivy 拦截后
  修复重跑走这条）；指向其他 commit → 失败，拒绝覆盖历史版本
- tag 推送地址 `http://127.0.0.1:13080/drizzlepal/<backend|frontend>.git`（Jenkins 是**宿主服务**，
  不是容器，故可用 127.0.0.1；systemd 未启用时用 `sudo /etc/init.d/jenkins start` 启动）

### Jenkins 流水线两个必踩的坑（2026-09-30 实测）

- **CPS 不能持有 `java.util.regex.Matcher`**：`script{}` 块里写 `def m = pom =~ /.../`
  会在下一个 `sh` 步骤挂起时序列化局部变量，直接抛
  `NotSerializableException: java.util.regex.Matcher`。**修法**：把正则解析放进
  **不含任何 step 的方法**（`pomRevision(String)` / `packageVersion(String)`），
  Matcher 当场消亡，只把 String 交回 CPS 帧
- **Groovy 方法调用不能混用位置参数与命名参数**：`pomRevision(readFile file: 'pom.xml')`
  语法错误；必须先 `def t = readFile file: 'pom.xml'` 再 `pomRevision(t)`
- **改完 Jenkinsfile 先用 linter 校验再推**（linter 只查语法，查不出上面的 CPS 序列化问题，
  但能查语法）：
  ```bash
  curl -u admin:<pw> --data-urlencode "jenkinsfile@<path>" \
    http://127.0.0.1:18880/pipeline-model-converter/validate
  ```
- **触发带参数的任务必须用 `buildWithParameters`**：`/job/<name>/build` 对参数化任务返回
  `400`；`/job/<name>/buildWithParameters?APP=web&RELEASE_VERSION=` 返回 `201`。
  crumb 与会话绑定，要用同一个 cookie jar：`-c jar -b jar` 先取 crumb 再 POST
- 轮询构建状态读 JSON 的 `building` 字段（`tree=lastBuild[number,building,result]`），
  别 grep 带引号的 JSON 文本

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

### 前端 E2E（Playwright，全自动化脚本）

- 位置 `frontend/apps/web/e2e/*.spec.ts`；跑 `pnpm --filter web e2e`，单文件
  `pnpm --filter web exec playwright test e2e/agentic-providers.spec.ts`（CI workers=1）
- `playwright.config.ts` 的 `webServer` 命令是
  `APP_ENV=test node node_modules/next/dist/bin/next dev -p 3000`（**不要用 `pnpm dev`**：
  Jenkins 以 jenkins 用户运行时会把 `pnpm` 解析到 mise 安装的二进制并 `EACCES`，导致
  webServer 起不来、E2E 整段失败），baseURL `http://127.0.0.1:3000`，本地
  `reuseExistingServer`。**坑**：若复用了自己起的 `APP_ENV=dev` dev server，登录页不渲染
  「测试账号」提示，`auth.spec.ts` 对应用例失败——让 Playwright 自起 test server
  （先停掉手动 dev server）即全绿
- dev 凭据 `admin / Admin@123456`；选择器优先可访问性 API（`getByRole/getByLabel/
getByPlaceholder`），不依赖 `data-testid`
- 现有规格 `auth.spec.ts`（登录/登出）+ `agentic-providers.spec.ts`（providers 全 CRUD、
  表单禁用校验、搜索过滤），断言链路为 **RSC + server actions → 单体后端**
- **CI 中已接入（非阻塞）**：`frontend-ci-web` 的 `E2E (Playwright, non-blocking)` 阶段会
  探测后端并跑 E2E，后端不可用即跳过、失败也不让构建变红（详见「Jenkins 流水线速查」）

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

_速查记忆 - 2026-10-10 更新（agentic 域并入单体 + 前端领域层/页面约定 + 单体 TokenContext 越权修复 + Playwright E2E）_
_此前 - 2026-09-29 更新（medgo 子域化收尾 + 接口文档体系 + Jenkins 按服务流水线）_
