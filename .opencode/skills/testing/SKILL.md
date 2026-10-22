# 测试执行技能：已验证事实

本文件只记录**已实际验证**的口径、障碍与坑，不含推测。每次新的故障模式/口径变化后更新。

## 后端 JUnit 运行口径

标准通道：

```bash
mise exec -- mvn -s backend/settings/settings.xml -f backend/pom.xml -pl <模块列表> -am test
```

要求：真跑 `mvn test`，**禁止**用 `-Dmaven.test.skip` / `-DskipTests` 冒充有效执行。

## 坑：-pl 选中聚合 POM 会产生「假绿」（严重）

**已验证事实（2026-10-22，message 域）**：

命令

```bash
mise exec -- mvn -s backend/settings/settings.xml -f backend/pom.xml -pl domains/message -am test
```

会输出 `BUILD SUCCESS`（约 4 秒），但 **Reactor 只有 3 项且全部为 `pom` 打包**：

```
Drizzlepal Parent ............ SUCCESS [0.640 s]
DrizzlePal Domains ........... SUCCESS [1.413 s]
Drizzlepal Domains Message ... SUCCESS [0.233 s]
```

原因：`domains/message/pom.xml` 是 `<packaging>pom</packaging>` 的聚合 POM，子模块在 `<modules>` 中声明（api / application / domain / infrastructure / bootstrap）。`-pl <聚合POM>` 只选中该 POM 自身，`-am` 只向上追溯**父级/依赖**，**不会向下递归子模块**。结果：零测试被编译、零测试被执行，surefire 阶段完全没有出现 `T E S T S` 段落。

**识别特征**（满足任一即高度可疑）：
- Reactor Summary 中条目全为 `pom`
- 无 `T E S T S` 分隔区块
- 总耗时异常短（几秒级）
- 日志出现 `Nothing to compile - all classes are up to date.`

**正确口径**：显式列出真实子模块

```bash
mise exec -- mvn -s backend/settings/settings.xml -f backend/pom.xml \
  -pl domains/message/api,domains/message/domain,domains/message/application,domains/message/infrastructure,domains/message/bootstrap \
  -am test
```

**执行纪律**：`-pl domains/<域>` 这类只指聚合层的命令，其 "BUILD SUCCESS" 一律**不得**作为测试通过结论采信；必须先确认 reactor 内出现真实 `jar` 模块且跑出 `Tests run:`。

## 坑：Nothing to compile 与陈旧 target 干扰

`mvn test` 在增量模式下常输出 `Nothing to compile - all classes are up to date.`。这不等于出错，但在**验证"修复后代码是否真跑过测试"**的场景下构成证据缺陷——测试可能跑在旧 `.class` 上。

判定与处理（已用 `stat -c '%y %n' <src.java> <target.class>` 比对时间戳）：
- 若 `.class` 晚于 `.java`：确认为修复后编译，可接受
- 若仍有疑虑：追加 `clean test` 做全量重编译验证，各模块应出现 `Recompiling the module because of changed dependency.` + `Compiling N source files`
- **流程建议**：凡作为发版/推流闸门的测试，统一用 `clean test` 作为最终依据

## 上游连带回归

`-am` 会拉起依赖模块并跑其测试，这是免费的回归信号，应一并记录（如 message 域会拉起 commons-web 21、commons-rpc 8、domains-common-infrastructure 10）。

## 日志中的异常栈不等于失败

负向断言用例会**主动抛出**异常以验证异常处理器，surefire 打印完整栈但它计为通过。已确认的典型场景：
- `GlobalExceptionHandlerMvcTest` 的 `unknownErrorType`（主动抛 `AssertionError: secret error detail`）用于验证未知异常兜底
- `DrizzlepalExceptionFilterTest` 的 Dubbo 过滤器透传用例（打印 `ERROR ... Dubbo 提供方处理已知异常`）

**定性依据只能是 `Tests run: N, Failures: 0, Errors: 0` 行，不能凭栈/ERROR 字眼判断失败。**

另有 `-Xlint:unchecked` 编译告警（如 Mockito 泛型 mock），属存量噪音，不影响构建。

## 环境依赖：与单元测试的关系（重要）

message 域 JUnit 全部为**单元测试**：`@WebMvcTest` + MockMvc 切片、Mockito mock，**不连真实数据库**。因此 dev 集群的依赖噪声（如 PG 持续刷 `FATAL: database "devuser" does not exist`）**不影响**执行结果——前提是该套件确实不含 `@SpringBootTest` 集成用例。

判断要点：探活发现依赖告警时，先判断被跑的测试是否真的触达该依赖，再决定是否升级为阻塞项。避免把无关的存量日志噪声当成验收失败。

## 报告核验习惯

- 用例总数应落到 surefire XML 独立核验，而非只信控制台汇总：
  `grep -o 'tests="[0-9]*"' backend/domains/<域>/*/target/surefire-reports/TEST-*.xml`
- 报告每条结论都要能指向具体 `测试文件路径[:行]`；无文件指向的结论视为未落盘
- curl 探针 / 手工验证 = **诊断**，只进报告，不构成覆盖
