# 风控域五层架构：名单先于规则，判定留痕

> 归档自 `content-002`｜标签：架构

风控域是从零落地的：四张表、一个判定引擎、六个控制器、五个 Maven 模块。写完之后回头看，真正决定这套结构成不成立的只有一句话——名单是判定的宪法，规则是判定的法律。宪法一句话，法律就得让路。

## 一、五层各自能替换什么

分层最常被读成目录仪式：api 放契约、domain 放实体、infrastructure 放 SQL，摆得整齐，什么也没保证。分层的实际承诺只有一条——**让某物可替换**。判定引擎只依赖领域抽象，那么规则怎么存、名单放哪里、事件怎么流，都是可换的零件。

| 层 | 交付物 | 职责 |
| --- | --- | --- |
| api | `RiskRpcApi.judge(command)`、`RiskJudgeRpcApiCommand/Result` | 跨域 Dubbo 契约，POJO 实现 `Serializable` |
| domain | `RiskEngineDomainService` / `RiskEngineImplDomainService`、规则与名单值对象、四个仓储接口 | 纯判定逻辑，不碰持久化 |
| application | 规则增删改查、判定编排、事件查询、验证码 | 用例编排 |
| infrastructure | 六个控制器、MyBatis-Plus 仓储、Liquibase schema、引擎装配、授权端口 | 技术实现 |
| bootstrap | 微服务启动编排 | 独立部署形态 |

`domain` 里那句「零框架依赖」得打个折：引擎为了解析规则的 `conditions_json`，直接 `new ObjectMapper()` 了。Jackson 是库不是容器，ArchUnit 不会拦，但序列化格式确实从基础设施渗进了领域——条件表达式的 JSON 结构一旦变，domain 要跟着改。这处妥协我认，因为它换来的是引擎可以完全脱离 Spring 单测：`RiskEngineDomainServiceTest` 直接 new 三个 `List` 就能把白名单、黑名单、拒绝、待核验、放行、最高分、默认放行、场景不匹配、阈值边界九种情形跑一遍。

![五层的依赖方向：箭头指向被依赖的一方，仓储接口由 infrastructure 实现](assets/15-layers.svg)

## 二、两条别处少见的矛盾

**规则要能在运营态改。** 凌晨三点把误杀的账户加回白名单，这件事不能等发版。所以规则和名单必须是数据，不能是常量或枚举。

**名单和规则不能一起失效。** 名单错了要能摁住规则，规则错了要能被名单绕过——这两种错误从来不商量着一起发生。所以它们在判定时序上必须是短路关系，而不是「都算一遍再加权」。

两个答案指向同一个结构：可变的存储归 infrastructure，判定自洽归 domain，编排归 application。语义变了才发版，数据变了不该发版。

## 三、判定时序与规则表达力

`RiskEngineImplDomainService.judge` 的骨架长这样，没有额外分支：

```text
judge(scene, userId, identifier, ip, deviceId, extraParams)
  1  白名单命中 → PASS   score=0    level=LOW
  2  黑名单命中 → BLOCK  score=100  level=CRITICAL
  3  规则：scene 相同且 status=ACTIVE，逐条匹配 conditions_json
  4  一条都没命中 → PASS，score=0
  5  取命中规则的最高分（DENY=100 / CHALLENGE=60 / ALLOW=0）
  6  score ≥ 80 → BLOCK；≥ 50 → CHALLENGE；否则 PASS
  7  无论走哪条路，application 层写一条 RiskEvent
```

**为什么名单先于规则。** 规则是模式匹配，命中只说明「像」；名单是事实陈述，命中说明「就是」。让模式去覆盖事实，误杀就会变成常态。白名单命中直接 `PASS`，连规则都不评估——这条短路不是优化，是语义。

**为什么取最高分而不是求和。** 三条 60 分的规则叠成 180，会把「待核验」硬凑成「拦截」。分数在这里表达的是单条规则的严重度，不是证据数量。这条语义有专门的用例守着（`shouldUseMaxScoreAcrossRules`），因为它太容易被后来人「顺手改成累计」——累计看起来更合理，实际是把阈值变成了一个跟规则条数相关的变量。

代价也在这儿：多条中等风险同时命中，系统仍然只给 `CHALLENGE`。要表达「叠加」，现在只能写一条 `DENY` 规则，或者以后改成加权模型。这是一个明确的未完成项。

**名单没有场景维度。** 名单行的 `type`（`USER` / `IP` / `DEVICE` / `IDENTIFIER`）决定跟哪个字段比，`scene` 只用来筛规则集。也就是说，一条 `USER` 白名单在任何场景都放行，一条 `IP` 黑名单在任何场景都拒绝。运营加名单之前得知道这一点——按场景收窄现在做不到。

还有一处缺口：`risk_whitelist` / `risk_blacklist` 都有 `expired_at` 列，但引擎匹配时不比时间，过期靠人删。列建了、索引也建了，判定逻辑没读它。

**规则能表达什么。** `conditions_json` 是一个条件数组，数组内是 AND——全部满足才算命中。可用的字段只有四个：`userId`、`identifier`、`ip`、`deviceId`；比较符有 `equals`、`not_equals`、`contains`、`in`、`gt`、`lt`、`gte`、`lte`、`regex`、`is_null`、`is_not_null`。够写出「IP 落在某段网段」「登录标识匹配某批号段」这类规则，但也就到这儿——没有计数窗口，写不出「十分钟内失败三次」。

三个坑得提前知道：

- `judge` 的签名里有 `extraParams`，`resolveField` 里却没有它的分支——所以「转账金额大于 5000」这种最想要的条件，现在根本写不出来。参数一路传进来，最后被丢掉；
- `gt` / `lt` 走 `Integer.parseInt`，解析失败就退化成字符串比较。拿它比小数，`9.5 > 10.2` 是成立的（`'9' > '1'`）；
- 条件 JSON 解析失败时 `matchConditions` 直接 `return false`——一条写错的规则不会报错，只会永不命中。运营以为自己加了一条拦截，实际什么也没发生。

![判定时序：白名单短路、黑名单短路、规则取最高分](assets/15-judge-flow.svg)

## 四、RiskEvent 写在哪一层

判定结果落库不在引擎里，在 `RiskJudgeAppServiceImpl`：先调 `riskEngine.judge(...)` 拿结果，再拼 `RiskEventDomainValueObj`（含 `hit_rule_codes_json`、分数、等级、决策、原因），`eventRepository.save(event)`。

放 application 的理由是 domain 该纯：引擎只算，不留痕，单测才好写。代价是一个真实的耦合——`save` 没有包 try/catch，事件写失败会把异常冒给调用方，判定结果就一起丢了。数据库抖动的时候，「留痕」这件事意外地成了判定的前置条件。要不要把留痕降级成尽力而为，是个需要业务拍板的决定，不是重构能顺手解决的。

每条判定都写事件，包括白名单放行和「一条规则都没命中」的默认放行。看起来是写放大，但只有全量记录，事后才能回答「这个 IP 那天为什么被放过去了」——只记拦截的话，你永远只能看见自己拦住的，看不见自己漏掉的。

`risk_event` 上还有 `trace_id` 和它的索引，这个字段值得单说：它和 audit 域用的是同一条链路标识。出问题时的顺序是，先按 traceId 找到那次判定，再去 audit 域查同一 traceId 的请求日志和运行日志。两边现在是两个入口，没并到一张时间线上——这是可以补的一步。

## 五、能改数据，还没做到不用重启

这一节最容易被写成漂亮话，实际上差着一截。

`RiskEngineInfraConfig` 在启动时用 `page(1, 10000)` 把启用的规则、全部白名单、全部黑名单读进内存，构造一个 `RiskEngineDomainService` 单例。引擎接口上没有 `refresh`，也没有任何缓存失效的钩子。

所以「规则能运营而不用发版」只说对了一半：运营改的是数据库里的行，不用改代码、不用发版；但引擎是启动时的快照，改完得重启才生效。凌晨三点那个场景，重启恰恰是最不能接受的操作。

补法不难想——定时重建、事件触发重建、或者把规则查询挪到判定路径上配本地缓存。没做，是因为这一版先把判定时序和留痕做对，热更新排在后面。但这条不能一直欠着：一个需要重启才生效的「可运营」，在事故里等于不可运营。

## 六、分层的税

不能只唱赞歌。分层是一笔持续支付的成本：每一次「看得见却够不着」的绕行、每一份为接口而接口的样板，都在交税。一个业务如果只有一条规则、一份名单，五层齐备就是给草棚镶大理石。

risk 域付得起：四张表、四个仓储、一个带条件表达式的引擎、六个控制器，复杂度名实相副。但下一个域来的时候，顺序应该是先审复杂度、再定层数，而不是先摆五层再找活干。

还有一笔税已经付了、门还没装上：`RiskAuthorizationAppPort` 定义好了，`RiskAuthAuthorizationInfraPort` 也实现了（走 `AuthRpcApi.resolveResourceAccess`），但应用层的用例里还没有调用点。端口在那儿，校验还没接上。这条写在待办里，不写在成绩里。

## 七、接入清单

1. 按依赖顺序接模块：`domains/pom.xml` 与聚合 `bootstrap/pom.xml`，domain → application → infrastructure → bootstrap；
2. 本域 Liquibase master 按域路径 include，`spring.liquibase.change-log` 指向本域文件——risk 现在是两个 changeset，第二个专门补 `BaseAuditDO` 那几列；
3. 跨域双向打通：对外暴露 api 层 Dubbo 门面，对内消费 auth 走 api 门面（单体本地 bean，微服务 profile 下 `ReferenceBean`）；
4. 鉴权收口：动作级资源编码 `api.<domain>.<entity>.<action>` seed 进 auth，用例入口统一校验；数据权限单独经 `data_permission_policies` 表达。risk 这一步还没接完，别照抄；
5. 日志对齐 audit 约定：管理端写操作标 `@TraceLog`（risk 的规则、名单控制器已经这么做了），跨域认证事件走 `LogUtils.audit(eventType, payload)`，域内异常经 `DomainLogger` 端口——不要在每个域自己拼一套审计表。

集成测试 11 个（规则仓储 6 个、事件仓储 5 个）跑在 Testcontainers 上，覆盖持久化与查询；判定时序由 domain 层单测覆盖。两块加起来，才敢说这套结构是站得住的。
