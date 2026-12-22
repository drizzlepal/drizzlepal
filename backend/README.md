<div align="center">

# 🐘 DrizzlePal Backend

**Java 17 微服务后端 · 六边形架构 · 单体 / 微服务双形态**

[![Java](https://img.shields.io/badge/Java-17-2f9e44?logo=openjdk&logoColor=white)]()
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.16-6DB33F?logo=springboot&logoColor=white)]()
[![Dubbo](https://img.shields.io/badge/Dubbo-3.3.6-1f9feb)]()
[![MyBatis-Plus](https://img.shields.io/badge/MyBatis--Plus-3.5.13-0769ad)]()
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18-336791?logo=postgresql&logoColor=white)]()

</div>

> 详细工程规范见根目录 [AGENTS.md](../AGENTS.md)，CI/CD 见 [CI-CD-流程说明.md](CI-CD-流程说明.md)。

---

## 📖 目录

- [技术栈](#-技术栈)
- [架构总览](#-架构总览)
- [模块结构](#-模块结构)
- [请求流转](#-请求流转)
- [服务端口](#-服务端口)
- [子域独立启动](#-子域独立启动以-medgo-为例)
- [构建 / 测试 / 门禁](#-构建--测试--门禁)
- [环境与配置](#-环境与配置)
- [接口文档](#-接口文档地址)
- [Nacos 配置中心](#-nacos-配置中心微服务形态)
- [约定速查](#-约定速查详见-agentsmd)

---

## 🧰 技术栈

- Java 17 · Spring Boot 3.5.16 · Spring Cloud 2025.0.3 · Spring Cloud Alibaba 2025.0.0.0
- Dubbo 3.3.6（RPC，Nacos 注册/配置中心）· MyBatis-Plus 3.5.13 · PostgreSQL 18 · Liquibase
- 网关：Spring Cloud Gateway（WebFlux，端口 9000）

---

## 🏗️ 架构总览

每个领域是一个独立的 **六边形（ ports & adapters ）** Maven 模块，分层职责如下：

```mermaid
flowchart TB
    subgraph Domain["领域模块（以 auth 为例）"]
        API["api 层<br/>RPC 契约 / DTO"]
        APP["application 层<br/>应用服务 / 用例编排"]
        DOM["domain 层<br/>聚合 / 实体 / 值对象 / 领域服务"]
        INFRA["infrastructure 层<br/>仓储实现 / 端口适配 / Controller"]
        BOOT["bootstrap<br/>启动与装配"]
        API --> APP --> DOM
        INFRA -.实现端口.-> APP
        INFRA -.实现仓储.-> DOM
        BOOT --> INFRA
    end

    DB[("PostgreSQL<br/>每域独立 schema")]
    REDIS[("Redis")]
    NACOS[("Nacos")]
    INFRA --> DB
    INFRA --> REDIS
    BOOT --> NACOS
```

> **依赖方向永远指向内层**：`domain` 不依赖任何框架与外层；跨域调用通过「消费方定义 port 接口 + 提供方暴露 api 门面」完成。

---

## 🗂️ 模块结构

```
backend/
├── commons/                     # 公共能力（跨域复用）
│   ├── utils/                   # 工具类（shaded hutool，Java 8）
│   ├── jdbc/ test/ web/ rpc/    # 测试基建 / Web 基础 / RPC 透传
│   ├── logging/                 # 异步日志（按域滚动文件，Marker 分类）
│   ├── security/                # JWT 编解码 / TokenContext
│   ├── cache/                   # ★ 公共缓存：本地 / Redis / 二级(L1+L2)
│   │                            #   淘汰 LRU/LFU/FIFO/TTL；miss 自动刷新；
│   │                            #   CacheWarmer 预热 SPI；Pub/Sub 失效广播
│   ├── gateway/                 # 网关横切（接口日志/限流/流量统计，MVC+WebFlux）
│   ├── ai/ agent/ geoip/        # AI / 智能体 / IP 归属地
│   └── archunit/                # 架构规则测试
├── domains/                     # 业务域（六边形）
│   ├── common/                  # 共享通用域（分层异常/分页/TreeBuilder/DO 与仓储基类）
│   ├── auth/                    # 认证授权：RBAC + 数据权限策略
│   ├── tag/                     # 标签管理
│   ├── schedule/                # 日程
│   ├── content/                 # 内容管理
│   ├── workflow/                # 工作流引擎
│   ├── message/                 # 消息与评论
│   ├── risk/                    # 风控（规则/黑白名单/风险事件/评分）
│   ├── audit/                   # 审计（操作审计/认证事件/运行日志）
│   ├── port/                    # 端口管理
│   ├── resume/                  # 个人简历
│   ├── tool/                    # 工具箱
│   ├── agentic/                 # 模型提供商与智能体管理
│   └── medgo/                   # ★ 医院挂号（子域化）
│       ├── shared/              # 子域共享值对象
│       ├── staffing/            # 科室医生
│       ├── shift/               # 号源排班
│       └── registration/        # 挂号单
├── bootstrap/                   # 单体启动（DrizzlepalApplication，9005）
├── gateway/                     # 统一 API 网关
├── cdc-sync/                    # CDC 数据同步（Debezium → RocketMQ → MySQL）
└── res-config/                  # 资源/配置
```

---

## 🔀 请求流转

```mermaid
sequenceDiagram
    autonumber
    participant C as 客户端
    participant G as Gateway / Controller
    participant APP as Application 服务
    participant DOM as Domain 聚合
    participant PORT as Port 接口
    participant ADP as Infrastructure 适配器
    participant DB as PostgreSQL

    C->>G: HTTP /api/<域>/**
    G->>APP: 路由 + 鉴权
    APP->>APP: 事务边界(@Transactional / TransactionPort)
    APP->>DOM: 调用领域方法(校验/状态迁移)
    APP->>PORT: 仓储/跨域端口
    PORT->>ADP: 运行时注入实现
    ADP->>DB: MyBatis-Plus / Liquibase
    DB-->>ADP: 结果
    ADP-->>APP: 领域对象
    APP-->>G: AppDto
    G-->>C: {success,data,message}
```

---

## 🔌 服务端口

> 9000-9999，每域一段 +0/+1/+2/+3 = HTTP / Dubbo / Metadata / QOS

| 服务               | HTTP | Dubbo | Metadata | QOS  |
| ------------------ | ---- | ----- | -------- | ---- |
| Gateway            | 9000 | -     | -        | -    |
| auth               | 9010 | 9011  | 9012     | 9013 |
| tag                | 9020 | 9021  | 9022     | 9023 |
| schedule           | 9030 | 9031  | 9032     | 9033 |
| content            | 9040 | 9041  | 9042     | 9043 |
| workflow           | 9060 | 9061  | 9062     | 9063 |
| medgo-staffing     | 9070 | 9071  | 9072     | 9073 |
| medgo-shift        | 9080 | 9081  | 9082     | 9083 |
| medgo-registration | 9090 | 9091  | 9092     | 9093 |

数据库：PostgreSQL 每域独立 schema（`auth`/`tag`/.../`medgo`），Liquibase changelog 按域存放于本域 infrastructure 的 `db/changelog/<domain>/`。

---

### 子域独立启动（以 medgo 为例）

- medgo 域只有子域形态：staffing（9070）/ shift（9080）/ registration（9090）各自独立 bootstrap，
  跨子域调用经 `@Profile("microservice")` 声明的 Dubbo `ReferenceBean` 走注册中心（本域聚合 bootstrap 已移除）
- 消费端端口接口定义在**消费方 domain**，提供方只暴露 `api` 门面（`@Component @DubboService`）

```mermaid
flowchart LR
    REG["registration 9090"] -.Dubbo tryOccupy/release.-> SH["shift 9080"]
    SH -.Dubbo 查询.-> ST["staffing 9070"]
    REG & SH & ST --> NACOS[("Nacos")]
```

---

## 🔨 构建 / 测试 / 门禁

使用 `mvnd`（非 `mvn`），始终带 `-s settings/settings.xml`，JAVA_HOME 固定 Java 17：

```bash
# 编译（依赖顺序：commons/utils → commons/{jdbc,test,logging,security,cache} → domains/common/domain
#        → commons/{web,rpc,gateway} → domains/* 子模块 → bootstrap → gateway）
JAVA_HOME=$JAVA17 mvnd -s settings/settings.xml -f pom.xml -Dmaven.test.skip=true clean compile

# 单测（无容器）
mvnd -s settings/settings.xml -f domains/tag/application/pom.xml clean test

# 集成测试（Testcontainers 全容器：PG/Redis/Nacos，零外部依赖；一次只跑一个类）
mvnd -s settings/settings.xml -f domains/auth/infrastructure/pom.xml \
  -Dapi.version=1.44 -Dtest=AuthQueryRepositoryImplIntegrationTest -DfailIfNoTests=false clean test

# 质量门禁（Checkstyle + PMD + SpotBugs；PMD/SpotBugs 绑 verify）
mvnd -s settings/settings.xml -f domains/tag/pom.xml -Pchecks clean install

# 格式化（Spotless，按需）
mvnd -s settings/settings.xml -f pom.xml -Pformat
```

> 一键全量重建：`bash scripts/rebuild-backend.sh`（自动使用 Java 17 + mvnd，安装所有模块到本地仓库）。

Checkstyle 要点：120 列（imports/注释除外）、4 空格缩进、方法 ≤80 行、中文 Javadoc、import-control 禁止 hutool 直引（仅 `commons/utils`）、`org.junit` 仅限 `commons/test`。

---

## ⚙️ 环境与配置

- `backend/.env` 为手工维护文件：服务端口（9000-9999）、Nacos/Redis/PG 连接、每域 `POSTGRES_DOMAIN_<NAME>_JDBC_URL`（`currentSchema=<domain>`）、Dubbo 端口
- 数据库连接必须使用域名级 JDBC 变量显式选择 schema，不允许数据库级回退 URL
- 网关路由集中在 `gateway/src/main/resources/application.yml`（按 `/api/<域>/**`、`/api/admin/<域>/**` 前缀 + `/docs/<域>/**` 文档直通）

### 接口文档地址

两种形态端口同为 `${GATEWAY_SERVER_PORT:9005}`：

| 形态                       | Swagger UI                                                                                   | OpenAPI JSON                                                                             |
| -------------------------- | -------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------- |
| 单体 `bootstrap`           | `/swagger-ui.html`（分组下拉）或 `/drizzlepal/apidoc/<分组>/swagger`（302 直达并预选该分组） | `/v3/api-docs`（聚合）或 `/v3/api-docs/{group}`，也兼容 `/drizzlepal/apidoc/<分组>/json` |
| 微服务 `backend-<svc>.yml` | `/docs/<域>/swagger-ui.html`（经网关直通）                                                   | `/docs/<域>/v3/api-docs`（经网关直通，无跨服务聚合）                                     |

- 单体分组由各域 `SpringDocConfig` 的 `GroupedOpenApi` 自动合并：`auth` / `tag` / `schedule` / `content` / `workflow` / `medgo-staffing` / `medgo-shift` / `medgo-registration`（medgo 三子域独立分组，**没有** `medgo` 聚合组）；访问不存在的分组（如 `/v3/api-docs/medgo`）会 500
- 单体分组直达路由由 `MonolithDocsRouteController` 提供，命名空间 `/drizzlepal/apidoc` 与 springdoc 原生路由隔离
- 微服务按网关路由 `/docs/<域>/**` 直通；也可绕过网关直连服务端口访问同样的 `/docs/<域>/...`

### Nacos 配置中心（微服务形态）

- `config/nacos/*.yaml` 为各 DataId 配置源（`common.yaml` + 每服务一份），**随 git 提交管理**
- 一键发布（幂等覆盖）到 Nacos：

```bash
# prod 基础设施（infrastructure/docker/deploy）
set -a && source backend/.env.prod && set +a
backend/scripts/nacos-import.sh        # 幂等：自动初始化 admin/创建命名空间/upsert 全部 DataId

# developments 基础设施
set -a && source backend/.env && set +a
backend/scripts/nacos-import.sh

# 也可显式指定环境变量（默认 127.0.0.1:18948，支持 NACOS_SERVER_ADDRS/NAMESPACE/GROUP/鉴权 env）
NACOS_SERVER_ADDRS=127.0.0.1:58958 NACOS_NAMESPACE=drizzlepal backend/scripts/nacos-import.sh
```

- 服务端通过 `application-microservice.yml` 的 `optional:nacos:<DataId>` 导入；Nacos 不可达不阻断启动；`refresh-enabled: true`
- 放置原则：连接/端口/敏感信息留本地 yml+env；可调业务参数（token TTL、限流阈值、缓存 specs、日志级别）放 Nacos

---

## 📌 约定速查（详见 AGENTS.md）

- 所有测试必须埋点 `TestIo.input/output`（`commons/test` 自动注册扩展），报告用 `scripts/test-report.sh`
- `@ConditionalOnMissingBean` 不得直接标在被 `@ComponentScan` 扫描的 `@Component` 上，一律 `@Configuration + @Bean`
- 跨域 Dubbo 消费：消费方 domain 定义 port 接口 + infrastructure `XxxPortImpl`（`@Resource ApiService`）；provider 端 `XxxApiServiceImpl`（`@Component @DubboService`）
- 审计操作人取 `TokenContextProvider.getUserId()`，统一在仓储钩子落库，禁止 mapper.xml 绕过

<div align="center">

[⬆ 返回根 README](../README.md)

</div>