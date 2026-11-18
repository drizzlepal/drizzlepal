# commons 公共组件：十四个模块各自守什么边界

> 归档自 `content-005`｜标签：工程实践、架构

打开 `backend/settings/import-control.xml`，80 行里只有一条 `<disallow>`，其余全是 `<allow>`。这个比例就是 commons 的设计：默认放行框架，只在少数几处收紧，然后把收紧的那几处变成编译错误。

公共组件最容易被问「它提供了什么」。读这个文件会发现，更值得问的是「它禁止了什么」：提供的能力可以被绕开，禁止的东西绕不开。

## 一、清单：十四个模块

源稿写的是「十个模块」，表格里列了九行。现在 `backend/commons/` 下是十四个（不含 `pom.xml` 与 `target`）：

| 模块 | 守什么 |
| --- | --- |
| utils | Java 8 目标（全仓唯一，`maven.compiler.release=8`）+ 唯一 hutool 引入点，且 shade 改包名 |
| jdbc | 名义上是数据库连接装配，实际只剩一个 `Main.java` 示例类（见第五节） |
| test | 测试基础设施：`TestIo`、`BaseArchTest`、SPI 自动注册 |
| logging | `LogAspect`（`@TraceLog` / `@AuditLog`）、`AsyncLogAppender`、Marker 分类、`TraceId` |
| security | `JwtTokenCodec`（HS256）、`TokenContext` / `TokenContextProvider`、加解密 |
| cache | 淘汰策略（LRU / LFU / FIFO / TTL）、两级缓存、Redis 适配 |
| web | `TraceIdFilter`（响应头回写 + `TokenContext` 清理）、`GlobalExceptionHandler` |
| rpc | Dubbo 过滤器：上下文透传、异常归一、attachment |
| gateway | 限流（Redis Lua 滑动窗口）、流量统计、接口日志，MVC 与 Reactive 各一套 |
| geoip | 隔离两个离线 IP 库：国内 ip2region、国外 MaxMind GeoLite2 |
| archunit | 分层与命名规则：包后缀、层间依赖方向 |
| springtest | `DrizzlepalSpringTest` 基类 |
| ai | 模型调用抽象：`ChatRequest` / `ChatMessage` / `ToolCallRequest` |
| agent | `Agent` / `Session` / `FileSessionStore` |

十四个模块里，真正带「禁止」性质的只有 utils、test、logging 三个，其余是能力供给。这个比例是有意的：能力可以多，收口必须少，否则规则会先于代码腐烂。八十行读下来不费劲，靠的也是这个比例。

## 二、import-control 的写法：白名单加逐个开洞

顶层一次性放行了 spring、springdoc、dubbo、mybatis、jackson、logback、lombok 等等，然后在末尾单独禁掉 hutool：

```xml
<import-control pkg="com.drizzlepal">
    <allow pkg="java" />
    <allow pkg="org.springframework" />
    ...
    <disallow pkg="cn.hutool" />

    <subpackage name="commons.utils">
        <allow pkg="cn.hutool" />
    </subpackage>
</import-control>
```

然后是十个 `subpackage` 开洞。这些洞不是设计出来的，是长出来的，每一条都对应一次「确实需要」：

| 开洞位置 | 放行什么 | 为什么 |
| --- | --- | --- |
| `commons.utils` | `cn.hutool` | 全仓唯一入口，且经 shade 改名 |
| `commons.test` | `org.junit`、`archunit` | 测试基建；`archunit` 模块的类也在这个包下 |
| `commons.logging` | `slf4j`、`aspectj`、`fastjson2` | 切面要写日志，日志要序列化 |
| `commons.web` | `slf4j` | 过滤器与异常处理器要留痕 |
| `commons.gateway` | `reactor.util.context`、`io.micrometer.context`、`slf4j` | Reactive 里 MDC 要跨线程传播 |
| `commons.geoip` | `org.lionsoul`、`com.maxmind`、`slf4j` | 两个 IP 库不外泄 |
| `commons.ai` | `slf4j` | 同 web |
| `commons.agent` | `slf4j` | 同 web |
| `domains.audit.infrastructure` | `slf4j`、`aspectj` | 运行日志采集要程序化挂 Appender |
| `domains.tool.infrastructure` | `org.w3c.dom`、`org.xml.sax` | XML 执行器用 JDK 自带 API |

`domains.*.infrastructure` 也能开洞，这一条值得单独说：规则允许业务域申请例外，但例外写在中央文件里、带注释、进 code review。这比「谁需要谁自己加依赖」慢，但它把「为什么这个域能引 aspectj」变成了一行可查的记录。

![import-control：白名单、例外与落地手段](assets/12-import-control.svg)

## 三、为什么必须：泄漏的代价在整合时才到账

模块化开发时，任何一处框架泄漏都只是「这个域多引了个包」，看不出问题。等到多域整合进一个单体，它才开始收利息：

- 同名类。两个域各自引不同版本的 hutool，类加载器只会认其中一个。这就是 shade 存在的理由：`commons/utils/pom.xml` 把 hutool 全量重定位到 `com.drizzlepal.shaded.hutool`，从类名上就切断了和外部 hutool 的竞争。
- `ThreadLocal` 残留。`TraceIdFilter` 在 `finally` 里清 `TraceId` 和 `TokenContext`。线程是容器复用的，不清就会把上一个请求的身份带给下一个。这不是理论风险，是过滤器必须写成 `try/finally` 的唯一原因。
- 全局 Bean 覆盖。源稿记过一次 SpringDoc 相关的覆盖事故，我在仓库里能验证的只有：`org.springdoc` 在顶层 allow 里，全仓可用，没有额外的收口。也就是说这类冲突目前只能靠「别乱加 `@Bean`」的自觉，import-control 管不到。

第三条是这套机制的真实边界：它管 import，不管 Bean。把 import-control 当成万能防线，是另一种形式的「框架会替我兜住」。

## 四、构建链：自下而上，顺序有硬约束

多模块构建的顺序不是风格问题。本地仓库找不到兄弟包时，构建会以「依赖解析失败」的形式失败，而不是以「你顺序写错了」的形式失败，所以顺序得记住：

```
utils
  → { jdbc, test, logging, security, cache, geoip, ai }     （archunit / springtest 依赖 test，同层）
  → agent                                                   （依赖 ai）
  → domains/common/domain        （commons/web 引用它的分层异常，必须先建）
  → { web, rpc, gateway }
  → domains/*
  → bootstrap
  → 根级 gateway
```

口径是 `mvnd -s settings/settings.xml`，`JAVA_HOME` 固定 Java 17；日常构建默认不跑质量插件，门禁加 `-Pchecks`。

依赖版本收拢在 `domains/common/infrastructure`，业务域的 infrastructure 只声明自己特有的依赖。版本升级动一处，这个收益在升 Spring Boot 小版本时最明显。

![commons 的构建链与依赖方向](assets/12-module-layers.svg)

## 五、两处文档与现状不符

写这篇时对着目录核了一遍，有两处得说明白。

`commons/jdbc` 其实是空的。源稿说它负责「数据库连接装配：env / 域级变量、schema 显式选择」，但目录里只有一个 `Main.java`，内容是打印一行 `DateUtils` 的转换结果。真正的 schema 选择落在两处：`backend/.env` 里 16 条带 `currentSchema=` 的 JDBC URL，以及 `domains/message/infrastructure` 的 `application.yml`。同一个 `.env` 里还有一条不带 schema 的 `POSTGRES_DEFAULT_JDBC_URL`——它是兜底，也是后门，规范上禁止域使用它。这条规则目前靠约定，没有工具拦。

模块数也对不上：`geoip`、`archunit`、`springtest`、`ai`、`agent` 都是后来加的，现在是十四个。清单类文档最容易在这里失真：表格不更新，读者就会以为体系没长过。

## 六、这笔摩擦是刻意的

收口的代价不必讳言：业务域想用个字符串工具，得绕道 utils；想写个测试断言，得确认 junit 在不在允许列表里。失去了「自己拉把椅子」的自由。

换来的是：日志总走同一扇门、令牌总同一来源、hutool 不会三胞胎并存。这些收益平时看不见，只在整合、升级、排障的那几个小时里兑现。

业务域想引一个包而被拦住时，下一步该去找正确的模块，而不是往 pom 里抄一段依赖。这套约束只在 `<disallow>` 还在的时候有效，注释掉它，这层拦截就没了。
