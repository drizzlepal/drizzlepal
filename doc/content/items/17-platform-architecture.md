# 平台架构：五层六边形，和一条会让构建失败的规则

> 归档自 `content-004`｜标签：架构

这套结构最初不是为了画图。多域要合成一个单体跑起来，第一次尝试就撞了：SpringDoc 的全局 Bean 互相覆盖，Dubbo 的自动装配一个接一个抢配置，跨域装配连环失败。每一条拆开看都没问题，合到一起全爆。

后来它变成了一件具体的事：让「跨域只走 api 门面」这句口头约定，成为一条 import 错了就会红的测试。

## 一、五层各自守什么

先划边界。五层说的是依赖方向与对话路径，跟「哪个文件放哪个目录」关系不大。层是责任的下界。

| 层 | 职责 | 关键约定 |
| --- | --- | --- |
| api | 对外 Dubbo 契约门面 + command / result | 方法返回 result；command / result 实现 `RpcApiCommand` / `RpcApiResult`（两者都 extends `Serializable`）；实现类用 `@DubboService` 注册 |
| domain | 纯领域模型、仓储接口、领域端口 | 不引入任何框架依赖 |
| application | 用例编排、事务、功能权限校验统一入口、跨域端口 | `AppService` / `AppPort` / `AppDto`；不依赖基础设施 |
| infrastructure | REST 控制器、MyBatis-Plus 仓储、Redis、Liquibase、OpenAPI 分组 | 只扫本域包；只声明本域特有依赖 |
| bootstrap | 启动与装配 | 可依赖全部层，不被任何层依赖 |

ArchUnit 把这张表变成了可执行的名字约定：`domain.model.aggregate` 下的类必须以 `DomainAggregate` 结尾并实现 `DomainAggregate` 接口，`domain.repository` 下的接口必须以 `DomainRepository` 结尾，`domain.port` 的接口带 `DomainPort` 标记。规则在 `commons/archunit`，backend-ci 会跑。

## 二、约定为什么必然烂在单体聚合那天

没有这套结构的平台完全可以「靠约定」长大：新域随手 import 别人的应用类，共享一份全局配置。它会一直没事，直到单体聚合。

爆点很朴素。bootstrap 的 pom 里，每个域的 infrastructure 依赖都要显式排掉两个 starter：

```xml
<!-- bootstrap/pom.xml：15 个域各一段，共 30 条 exclusion -->
<dependency>
  <groupId>com.drizzlepal</groupId>
  <artifactId>drizzlepal-domains-content-infrastructure</artifactId>
  <exclusions>
    <exclusion><artifactId>dubbo-spring-boot-starter</artifactId></exclusion>
    <exclusion><artifactId>dubbo-nacos-spring-boot-starter</artifactId></exclusion>
  </exclusions>
</dependency>
```

不排，十几个域各带一份 Dubbo 自动装配，注册中心地址、协议、超时互相覆盖，最后谁生效取决于依赖顺序。这种问题 code review 看不出来，单模块测试也测不出来，只在「全装在一起」的时候出现。

SpringDoc 那边同理，`AbstractDomainSpringDocConfig` 的注释把话说得很直：

> …供各域以 `GroupedOpenApi.Builder#addOpenApiCustomizer` 挂到**本域分组**上，不得注册为全局 Bean——多域整合（单体）时若各域声明同名全局 Bean 会因 bean 覆盖只剩一个，导致分组信息无法区分。

约定烂在这里：它靠记忆与自觉维持，而这两样会随人员流失蒸发。所以我把边界写成了测试期的事实，不再指望文档。

## 三、把边界写成测试

ArchUnit 的入口是 `ArchitectureTest`：`@AnalyzeClasses` 扫 `com.drizzlepal.domains`，导入时排掉测试类，并用 `OnlyThisModule` 只保留当前模块的 class；否则每个模块的测试会把兄弟模块的类也当成自己的代码再判一遍，规则跑不动。

真正管跨域的是 `PackageRules` 里的三条：

```java
// PackageRules.java:503-516
@ArchTest
static final ArchRule cross_domain_only_through_api =
        classes().should(onlyDependOnOtherDomainsThroughApi())
                .because("领域之间以公开契约为边界").allowEmptyShould(true);

@ArchTest
static final ArchRule external_code_only_depends_on_domain_api =
        classes().should(externalCodeOnlyUsesDomainApi())
                .because("domains 之外的代码只能通过领域的 api 使用领域").allowEmptyShould(true);

@ArchTest
static final ArchRule shared_kernel_must_not_depend_on_business_domains =
        classes().should(sharedKernelStaysIndependent())
                .because("共享内核只放稳定的通用抽象，不能反向依赖业务领域").allowEmptyShould(true);
```

第一条管域与域之间，第二条管 domains 之外的代码，第三条防共享内核反向依赖业务域。再加上 `application_must_not_depend_on_infrastructure`（ApplicationPackageRules:20）和 domain 层禁用 MyBatis / JPA / Hibernate 包的规则，五层的依赖方向就从「文档里的图」变成了「import 错了就红」。

这是这套结构里我最看重的部分。它不靠谁记得住，靠 CI。

![五层的依赖方向：箭头指向被依赖的一方](assets/17-hexagon-layers.svg)

## 四、双形态：业务代码不知道自己在哪

单体只是聚合形态，微服务是另一种装配，业务域代码一行不改。做到这一点靠一个注解和一个注入点。

提供方：

```java
// AuthInfraApi.java:26-28
@Component
@DubboService
public class AuthInfraApi implements AuthRpcApi, InfrastructureApi {
```

消费方：

```java
// AuthContentAuthorizationInfraPort.java:23-24
@Resource
private AuthRpcApi authApiService;
```

`@Component` 让它在单体里是同进程的一个普通 Bean，`@Resource` 按名字拿到；`@DubboService` 让它在微服务里被导出，消费端换成 ReferenceBean：

```java
// ContentDubboInfraConfig.java:19-27，只在 microservice profile 生效
@Configuration
@Profile("microservice")
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.content")
public class ContentDubboInfraConfig {

    @Bean("authApiService")
    public ReferenceBean<AuthRpcApi> authApiService() {
        return DubboReferenceBeanBuilders.ref(AuthRpcApi.class, 1500, 1, "failover");
    }
```

两个 Reference 的失败姿态故意不同。授权接口不配 mock，1500ms 超时、1 次重试，失败就抛：授权读要么给出确定答案，要么拒绝，不能猜。标签展示接口配了 `TagRpcApiMock`，tag 域挂了返回空集合，不阻塞内容展示主流程。

顺手纠正旧稿一处：单体根应用上没有 `@EnableDubbo`，`application.yml` 里也没有 Dubbo 配置段。`@EnableDubbo` 挂在各域自己的 bootstrap 类上（`DrizzlepalDomainsContentBootstrap` 之类），那是微服务形态的入口；单体里 30 条 exclusion 把 starter 全排掉，跨域就是同进程注入，不需要导出服务。

![同一行注入，两种装配：业务代码不知道自己在单体里还是在微服务里](assets/17-dual-form.svg)

## 五、聚合要处理的三件杂事

单体不是把 jar 堆起来就完事，有三处必须逐域处理：

1. changelog 逐域 include：`bootstrap/src/main/resources/db/changelog/db.changelog-master.xml` 一行一个域，域下线就把那行注释掉。workflow 域移除后留的那行注释写得很直白：再 include 一次，单体启动就会 Liquibase 解析失败。
2. SpringDoc 分组合并：各域在自己的 `AbstractDomainSpringDocConfig` 里声明分组，单体里这些 `GroupedOpenApi` 合成一个 UI；`MonolithDocsRouteController` 提供 `/drizzlepal/apidoc/<group>/swagger`（302 到统一 UI 并预选分组）和 `/json`（forward 到 `/v3/api-docs/<group>`），未知分组抛 `NoResourceFoundException`，被全局处理器映射成 404。
3. 端口与 profile：`bootstrap/src/main/resources/application.yml` 里 `spring.profiles.active: monolith` 是默认值，端口取 `GATEWAY_SERVER_PORT`（本仓 `.env` 给的是 9005），不是写死的 9005，换环境换 env 就行。

## 六、分层的税

「过犹不及」这句话得说在前面：为每个简单用例付出的样板代码，是分层征收的利息。一个只有增删改查的域套五层，会写出一堆 Dto / Assembler / Port，收益接近于零。

所以六边形适合的是付得起这笔税的复杂业务，简单业务照抄只会多出空壳。我判断的办法是「去一验证」：去掉 infrastructure 分层，简单业务照样活；去掉 domain 与 application 的边界，判定逻辑与用例编排绞死在一起。前一种可省，后一种不能省。

新域接入目前是五步：模块接入（`domains/pom.xml` 与 `bootstrap/pom.xml` 按依赖顺序）、changelog include、双向端口打通、鉴权收口、日志对齐。五步走完，新域才算接进来。分层在这里的作用有限也实在：新东西来了有地方放，不用先去动别人的类。
