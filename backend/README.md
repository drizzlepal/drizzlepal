# DrizzlePal Backend

Java 17 微服务后端：六边形架构 + 按领域拆分的 Maven 多模块工程。详细工程规范见 [AGENTS.md](AGENTS.md)，CI/CD 见 [CI-CD-流程说明.md](CI-CD-流程说明.md)。

## 技术栈

- Java 17 · Spring Boot 3.5.16 · Spring Cloud 2025.0.3 · Spring Cloud Alibaba 2025.0.0.0
- Dubbo 3.3.6（RPC，Nacos 注册/配置中心）· MyBatis-Plus 3.5.13 · PostgreSQL 18 · Liquibase
- 网关：Spring Cloud Gateway（WebFlux，端口 9000）

## 模块结构

```
backend/
├── commons/                     # 公共能力（跨域复用）
│   ├── utils/                   # 工具类（shaded hutool，Java 8）
│   ├── jdbc/ test/ web/ rpc/    # 测试基建 / Web 基础 / RPC 透传
│   ├── logging/                 # 异步日志（按域滚动文件，Marker 分类）
│   ├── security/                # JWT 编解码 / TokenContext
│   ├── cache/                   # ★ 公共缓存组件：本地 / Redis / 二级(L1+L2) 策略
│   │                            #   淘汰算法 LRU/LFU/FIFO/TTL；miss 自动刷新；
│   │                            #   CacheWarmer 预热 SPI；Pub/Sub 失效广播
│   ├── gateway/                 # 网关横切（接口日志/限流/流量统计，MVC+WebFlux 双栈）
│   ├── ai/ agent/               # AI 能力
│   └── ...
├── domains/                     # 业务域（六边形：api/application/domain/infrastructure/bootstrap）
│   ├── common/                  # 共享通用域（分层异常/分页/TreeBuilder/DO 与仓储基类）
│   ├── auth/                    # 认证授权：RBAC + 数据权限策略（缓存：权限读路径 TWO_LEVEL）
│   ├── tag/                     # 标签管理（缓存：标签树/单项 LOCAL 60s）
│   ├── schedule/                # 日程
│   ├── content/                 # 内容管理
│   ├── workflow/                # 工作流引擎
│   └── medgo/                   # ★ 医院挂号（子域化，仅子域微服务形态）
│       ├── shared/              # 子域共享值对象
│       ├── staffing/            # 科室医生（api/domain/application/infrastructure/bootstrap）
│       ├── shift/               # 号源排班（同上四层；跨域消费 staffing 经 Dubbo 门面）
│       └── registration/        # 挂号单（同上；跨域消费 shift）
├── bootstrap/                   # 单体启动（DrizzlepalApplication，9005）
└── gateway/                     # 统一 API 网关
```

### 子域独立启动（以 medgo 为例）

- medgo 域只有子域形态：staffing（9070）/ shift（9080）/ registration（9090）各自独立 bootstrap，
  跨子域调用经 `@Profile("microservice")` 声明的 Dubbo `ReferenceBean` 走注册中心（本域聚合 bootstrap 已移除）
- 消费端端口接口定义在**消费方 domain**，提供方只暴露 `api` 门面（`@Component @DubboService`）

## 服务端口（9000-9999，每域一段 +0/+1/+2/+3 = HTTP/Dubbo/Metadata/QOS）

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

## 构建 / 测试 / 门禁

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

Checkstyle 要点：120 列（imports/注释除外）、4 空格缩进、方法 ≤80 行、中文 Javadoc、import-control 禁止 hutool 直引（仅 `commons/utils`）、`org.junit` 仅限 `commons/test`。

## 环境与配置

- `backend/.env` 为手工维护文件：服务端口（9000-9999）、Nacos/Redis/PG 连接、每域 `POSTGRES_DOMAIN_<NAME>_JDBC_URL`（`currentSchema=<domain>`）、Dubbo 端口
- 数据库连接必须使用域名级 JDBC 变量显式选择 schema，不允许数据库级回退 URL
- 网关路由集中在 `gateway/src/main/resources/application.yml`（按 `/api/<域>/**`、`/api/admin/<域>/**` 前缀 + `/docs/<域>/**` 文档直通）

### 接口文档地址（两种形态不同，端口同为 `${GATEWAY_SERVER_PORT:9005}`）

| 形态                       | Swagger UI                                                                                   | OpenAPI JSON                                                                             |
| -------------------------- | -------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------- |
| 单体 `bootstrap`           | `/swagger-ui.html`（分组下拉）或 `/drizzlepal/apidoc/<分组>/swagger`（302 直达并预选该分组） | `/v3/api-docs`（聚合）或 `/v3/api-docs/{group}`，也兼容 `/drizzlepal/apidoc/<分组>/json` |
| 微服务 `backend-<svc>.yml` | `/docs/<域>/swagger-ui.html`（经网关直通）                                                   | `/docs/<域>/v3/api-docs`（经网关直通，无跨服务聚合）                                     |

- 单体的分组由各域 `SpringDocConfig` 的 `GroupedOpenApi` 自动合并：`auth` / `tag` / `schedule` / `content` / `workflow` / `medgo-staffing` / `medgo-shift` / `medgo-registration`（medgo 三子域独立分组，**没有** `medgo` 聚合组）；访问不存在的分组（如 `/v3/api-docs/medgo`）会 500（`OpenApiResourceNotFoundException` 落入全局兜底）
- 单体的分组直达路由由 `MonolithDocsRouteController` 提供，命名空间 `/drizzlepal/apidoc` 与 springdoc 原生路由完全隔离：`/swagger` 302 到统一 Swagger UI 并用 `urls.primaryName` 预选分组，`/json` 转发到 springdoc 分组端点，未知分组 404；微服务各进程原生挂载 `/docs/<域>`，不含该控制器
- 启动日志按生效配置打印文档地址（JSON = `{springdoc.api-docs.path}/{group}`，UI = `{springdoc.swagger-ui.path}`）；`drizzlepal.openapi.group-docs-prefix=/drizzlepal/apidoc`（单体）时额外打印"本分组直达"地址 `/drizzlepal/apidoc/<分组>/swagger`；`springdoc.api-docs.enabled` / `springdoc.swagger-ui.enabled` 为 false 时对应能力与日志一并关闭，两者都关则不打任何文档日志
- 微服务按网关路由 `/docs/<域>/**` 直通到各服务；medgo 域按子域拆分（staffing/shift/registration 各自独立服务），文档前缀为 `/docs/medgo-staffing/**`、`/docs/medgo-shift/**`、`/docs/medgo-registration/**`
- 微服务也可绕过网关直连服务端口（auth 9010 / tag 9020 / schedule 9030 / content 9040 / medgo 9050 / workflow 9060）访问同样的 `/docs/<域>/...` 路径

### Nacos 配置中心（微服务形态）

- `config/nacos/*.yaml` 为各 DataId 的配置源（`common.yaml` + 每服务一份），**随 git 提交管理**
- 一键发布（幂等覆盖）到 Nacos：

```bash
backend/scripts/nacos-import.sh        # 默认 127.0.0.1:18840，支持 NACOS_SERVER_ADDRS/NAMESPACE/GROUP/鉴权 env
```

- 服务端通过 `application-microservice.yml` 的 `optional:nacos:<DataId>` 导入（主配置 + `common.yaml`），Nacos 不可达不阻断启动；`refresh-enabled: true`
- 放置原则：连接/端口/敏感信息留本地 yml+env；可调业务参数（token TTL、限流阈值、缓存 specs、日志级别）放 Nacos
- 注意：`@ConfigurationProperties`（如缓存 specs）重新绑定后**单例 bean 不会重建**（CacheManager 需重启）；运行时读取的项（限流阈值、日志级别）动态生效

## 约定速查（详见 AGENTS.md）

- 所有测试必须埋点 `TestIo.input/output`（`commons/test` 自动注册扩展），报告用 `scripts/test-report.sh`
- `@ConditionalOnMissingBean` 不得直接标在被 `@ComponentScan` 扫描的 `@Component` 上，一律 `@Configuration + @Bean`（或 AutoConfiguration + imports）
- 跨域 Dubbo 消费：消费方 domain 定义 port 接口 + infrastructure `XxxPortImpl`（`@Resource ApiService`）；provider 端 `XxxApiServiceImpl`（`@Component @DubboService `）
- 审计操作人取 `TokenContextProvider.getUserId()`，统一在仓储钩子落库，禁止 mapper.xml 绕过
