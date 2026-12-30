# Maven 自定义构建插件全解：从 Mojo 原理到实战开发

> 归档自 `drizzlepal-tech-blog` | 标签：Maven、构建工具、Mojo、自定义插件、插件开发

---

Maven 内置的 compile、test、package、install、deploy 等插件覆盖了通用构建流程，但像「打包前生成版本资源文件」「构建时校验依赖许可证」「构建完输出摘要」这类团队私有的步骤，内置插件没有对应目标。把这些步骤封装成自定义 Maven 插件，就能用一条 `mvn` 命令触发，构建逻辑也随代码一起做版本管理。

本文先讲清插件在 Maven 架构中的位置：生命周期、目标与描述符；再手写一个在 `package` 阶段生成构建摘要的插件，走通「编写 → 安装 → 引用 → 执行」的完整链路；接着补齐参数注入、测试与调试两个专题，最后整理最容易踩的坑。文中配了 5 张图，随章节依次出现。

读完你应该能回答这些问题：

1. Mojo、目标、生命周期阶段分别指什么，目标怎么绑定到阶段上？
2. 一个 `maven-plugin` 工程由哪些部分组成，描述符从哪来？
3. 参数如何从 pom 配置注入到 Mojo 字段，取值优先级是什么？
4. 插件怎么安装发布，使用方怎么引用和触发？
5. 插件的单元测试、远程调试和常见问题定位怎么做？

## 一、为什么需要自定义 Maven 插件

Maven 内置插件围绕标准生命周期设计，每个阶段关联一组默认目标，例如 `compile` 阶段对应 `maven-compiler-plugin:compile`。这些插件的行为是固定的，配置项有限，遇到下面这些场景就使不上劲：

| 场景 | 内置插件的局限 | 自定义插件能做什么 |
|------|-------------|----------------|
| 打包前生成版本资源文件 | 资源复制只能照搬文件，无法在构建时注入 Git 提交号、构建时间 | 在 `process-resources` 阶段动态写入 `version.properties` |
| 构建后校验依赖许可证 | 没有内置的许可证扫描目标 | 在 `verify` 阶段遍历依赖树，发现禁用许可证就让构建失败 |
| 多模块工程统一自定义检查 | 各模块 pom 重复写脚本，难以统一维护 | 检查逻辑封装成插件，所有模块引用同一坐标 |
| 构建产物附加元数据 | `deploy` 只上传 jar 和 pom，不支持附加自定义文件 | 在 `deploy` 阶段上传构建摘要、扫描报告等附件 |

自定义 Maven 插件的核心单元叫 **Mojo**（Maven plain Old Java Object）：一个标注了 `@Mojo` 注解的 Java 类，绑定到生命周期的某个阶段执行。Maven 在构建时实例化 Mojo、注入参数，再调用它的 `execute()` 方法。

## 二、Maven 插件架构与 Mojo 基础

### 2.1 插件的组成

一个 Maven 插件工程的打包方式是 `maven-plugin`，编译打包后生成的 jar 里包含三样东西：

- **Mojo 类**：继承 `AbstractMojo`（或实现 `Mojo` 接口），标注 `@Mojo`，定义目标名与默认绑定阶段；
- **描述符（plugin.xml）**：由 `maven-plugin-plugin` 扫描 `@Mojo`、`@Parameter` 注解自动生成，记录每个目标的名称、参数、默认值和描述，Maven 靠它知道插件能做什么、参数怎么传；
- **坐标**：`groupId:artifactId:version`，与普通 Maven 工件一致，使用方在 pom 中按坐标引用。

### 2.2 生命周期与目标绑定

Maven 有 `clean`、`default`、`site` 三套相互独立的生命周期，最常用的是 `default`，完整阶段依次是：

```text
validate → initialize → generate-sources → process-sources → generate-resources
→ process-resources → compile → process-classes → generate-test-sources
→ process-test-sources → generate-test-resources → process-test-resources
→ test-compile → process-test-classes → test → prepare-package → package
→ pre-integration-test → integration-test → post-integration-test → verify
→ install → deploy
```

`@Mojo` 的 `defaultPhase` 属性决定目标默认绑定到哪个阶段，使用方也可以在 pom 里用 `<phase>` 显式覆盖。同一个阶段可以叠加多个目标：执行 `mvn package` 时，Maven 从 `validate` 一路执行到 `package`，再把该阶段绑定的全部目标按声明顺序跑一遍，内置的 `maven-jar-plugin:jar` 和我们自定义的目标就是这样叠在同一阶段的。

![Maven default 生命周期的关键阶段与 package 阶段绑定的目标](assets/maven-plugin-01-lifecycle-goal-binding.drawio.svg)

### 2.3 常用注解

| 注解 | 作用 | 典型用法 |
|------|------|---------|
| `@Mojo` | 声明类是一个 Mojo，指定目标名与默认阶段 | `@Mojo(name = "build-summary", defaultPhase = LifecyclePhase.PACKAGE)` |
| `@Parameter` | 声明可从 pom 注入的字段 | `@Parameter(defaultValue = "${project.build.directory}")` |
| `@Component` | 从 Maven 容器注入内部组件 | 依赖解析、仓库操作等进阶场景 |
| `@RequiresDependencyResolution` | 声明执行前需解析的依赖范围 | 参数为 `ResolutionScope` 枚举，如 `TEST` |
| `@Execute` | 让目标以 fork 方式执行，可再跑一段生命周期 | `@Execute(phase = LifecyclePhase.PACKAGE)` |

Maven 里几乎所有构建上下文都能通过 `${...}` 表达式传给 `@Parameter`：`${project}` 拿到当前工程对象，`${project.build.directory}` 拿到 target 路径，细节在第四节展开。

把本节内容串起来，一条 `mvn package` 命令背后，插件侧发生的完整流程是：

![Mojo 从 pom 声明到 execute() 的执行流程](assets/maven-plugin-02-mojo-execution-flow.drawio.svg)

## 三、手写第一个自定义 Mojo

下面实现一个最小可运行的插件：在 `package` 阶段读取当前项目坐标与构建时间，生成 `build-summary.txt` 写入 `target` 目录。这个例子足以串通「编写 → 安装 → 引用 → 执行」全链路。

### 3.1 创建插件工程

插件工程本质是一个 `packaging = maven-plugin` 的普通 Maven 模块，不需要 archetype，手写 pom 即可：

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.drizzlepal.maven</groupId>
    <artifactId>build-summary-maven-plugin</artifactId>
    <version>1.0.0</version>
    <packaging>maven-plugin</packaging>

    <name>Build Summary Maven Plugin</name>
    <description>自定义 Maven 构建插件示例：package 阶段生成构建摘要文件</description>

    <properties>
        <maven.version>3.9.6</maven.version>
        <maven.plugin.tools.version>3.9.0</maven.plugin.tools.version>
        <maven.compiler.release>17</maven.compiler.release>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <dependencies>
        <!-- 插件核心 API 与注解：运行期由 Maven 容器提供，必须 provided -->
        <dependency>
            <groupId>org.apache.maven</groupId>
            <artifactId>maven-plugin-api</artifactId>
            <version>${maven.version}</version>
            <scope>provided</scope>
        </dependency>
        <dependency>
            <groupId>org.apache.maven.plugin-tools</groupId>
            <artifactId>maven-plugin-annotations</artifactId>
            <version>${maven.plugin.tools.version}</version>
            <scope>provided</scope>
        </dependency>
        <!-- 注入 ${project} 需要 MavenProject，它在 maven-core 里 -->
        <dependency>
            <groupId>org.apache.maven</groupId>
            <artifactId>maven-core</artifactId>
            <version>${maven.version}</version>
            <scope>provided</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <!-- 扫描 @Mojo / @Parameter，生成 META-INF/maven/plugin.xml 描述符 -->
            <plugin>
                <groupId>org.apache.maven.plugin-tools</groupId>
                <artifactId>maven-plugin-plugin</artifactId>
                <version>${maven.plugin.tools.version}</version>
                <executions>
                    <execution>
                        <id>default-descriptor</id>
                        <phase>process-classes</phase>
                        <goals>
                            <goal>descriptor</goal>
                        </goals>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>
```

所有 Maven API 依赖的 `<scope>` 必须是 `provided`：这些类在运行期由 Maven 自身提供，如果打进插件 jar，插件自己的类加载器里会多出一份，容易和 Maven 内核的版本冲突。

### 3.2 编写 Mojo 类

```java
package com.drizzlepal.maven.plugin;

import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.project.MavenProject;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 在 package 阶段生成构建摘要文件。
 *
 * @since 1.0.0
 */
@Mojo(name = "build-summary", defaultPhase = LifecyclePhase.PACKAGE, threadSafe = true)
public class BuildSummaryMojo extends AbstractMojo {

    /**
     * 输出目录，默认 ${project.build.directory}，即 target。
     */
    @Parameter(defaultValue = "${project.build.directory}", required = true)
    private File outputDirectory;

    /**
     * 是否启用摘要生成，默认 true。
     */
    @Parameter(defaultValue = "true")
    private boolean enabled;

    /**
     * 当前项目对象，只读，用于读取坐标与版本信息。
     */
    @Parameter(defaultValue = "${project}", required = true, readonly = true)
    private MavenProject project;

    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        if (!enabled) {
            getLog().info("build-summary 插件已禁用，跳过执行。");
            return;
        }

        if (!outputDirectory.exists()) {
            boolean created = outputDirectory.mkdirs();
            if (!created) {
                throw new MojoExecutionException("无法创建输出目录：" + outputDirectory);
            }
        }

        File summaryFile = new File(outputDirectory, "build-summary.txt");
        String content = String.format(
                "构建时间：%s%n项目坐标：%s:%s:%s%n构建阶段：package%n",
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                project.getGroupId(),
                project.getArtifactId(),
                project.getVersion()
        );

        try {
            Files.writeString(summaryFile.toPath(), content);
            getLog().info("已生成构建摘要：" + summaryFile.getAbsolutePath());
        } catch (IOException e) {
            throw new MojoExecutionException("生成构建摘要失败", e);
        }
    }
}
```

几个要点：

- 类继承 `AbstractMojo`，直接用 `getLog()` 输出构建日志；
- `@Mojo` 的 `name` 就是目标名，使用方在 pom 里写 `<goal>build-summary</goal>` 调用；
- `execute()` 用两种异常表达失败：`MojoFailureException` 表示目标自身的「失败结论」（比如校验类插件发现违规），`MojoExecutionException` 表示执行过程中的意外错误。默认配置下两者都会中断构建，配合 `-fae`（fail at end）、`-fn`（fail never）可以调整失败策略。

### 3.3 构建、安装并检查描述符

在插件工程目录执行：

```bash
mvn clean install
```

构建成功后插件会安装到本地仓库 `~/.m2/repository/com/drizzlepal/maven/build-summary-maven-plugin/1.0.0/`。描述符是否生成、生成得对不对，解包看一眼就知道：

```bash
unzip -p target/build-summary-maven-plugin-1.0.0.jar META-INF/maven/plugin.xml
```

输出里应当能看到 `<mojo>` 节点的 `goal = build-summary`，以及 `outputDirectory`、`enabled` 三个参数的声明。如果参数没出现，多半是依赖或注解写错了，此时先修构建，再谈使用。

## 四、参数绑定与注入

插件的灵活性很大程度上来自参数绑定：使用方在 pom 的 `<configuration>` 里改值，Maven 解析后注入 Mojo 字段，插件代码不用动。

### 4.1 @Parameter 常用属性

```java
@Parameter(defaultValue = "${project.build.directory}", required = true, readonly = true)
private File outputDirectory;
```

| 属性 | 含义 |
|------|------|
| `defaultValue` | 默认值或默认表达式，未配置时生效，支持 `${...}` |
| `required` | 为 true 时缺失会直接报错 |
| `readonly` | 只读，使用方不可在 pom 里覆盖 |
| `property` | 对应的用户属性名，可通过 `-Dkey=value` 在命令行覆盖 |
| `alias` | 参数别名，用于兼容旧版本配置 |

### 4.2 可注入的常见对象

| 表达式 | 注入对象 | 说明 |
|--------|---------|------|
| `${project}` | `MavenProject` | 当前模块的 POM 模型，坐标、属性、构建路径都在里面 |
| `${session}` | `MavenSession` | 整个构建会话，可拿到全部模块与用户属性 |
| `${settings}` | `Settings` | settings.xml 解析结果（镜像、代理、凭据等） |
| `${reactorProjects}` | `List<MavenProject>` | 多模块反应堆中的全部工程 |
| `${localRepository}` | `ArtifactRepository` | 本地仓库对象 |

表达式求值发生在 Mojo 实例化之后、`execute()` 之前。参数注入的完整路径是：pom 里的 `<configuration>` 与命令行属性先按优先级合并，再经过 `${...}` 求值写入字段，最后才轮到 `execute()` 使用这些字段。

![pom 配置经表达式求值注入 Mojo 字段的映射](assets/maven-plugin-04-parameter-injection.drawio.svg)

取值优先级从高到低是：pom `<configuration>` 里的显式配置、命令行 `-D` 属性（要求 `@Parameter` 声明了 `property` 名）、`defaultValue` 默认值。`required = true` 且三级都取不到值时，构建在注入阶段就报错，`execute()` 根本不会执行。

## 五、在项目中使用插件

### 5.1 pom 声明与执行

在使用方工程的 pom 中声明插件并绑定执行：

```xml
<build>
    <plugins>
        <plugin>
            <groupId>com.drizzlepal.maven</groupId>
            <artifactId>build-summary-maven-plugin</artifactId>
            <version>1.0.0</version>
            <executions>
                <execution>
                    <id>generate-build-summary</id>
                    <phase>package</phase>
                    <goals>
                        <goal>build-summary</goal>
                    </goals>
                    <configuration>
                        <enabled>true</enabled>
                    </configuration>
                </execution>
            </executions>
        </plugin>
    </plugins>
</build>
```

执行 `mvn package`，到 `package` 阶段就会触发 `build-summary` 目标，在 `target/` 下生成 `build-summary.txt`。这里 `<phase>` 写不写都行：Mojo 已经声明了 `defaultPhase = PACKAGE`，显式写出来只是让绑定关系在 pom 里可见。

### 5.2 命令行直接调用与发布共享

不改 pom，直接用全坐标也能调用目标：

```bash
mvn com.drizzlepal.maven:build-summary-maven-plugin:1.0.0:build-summary
```

短前缀形式 `mvn build-summary:build-summary` 用起来更省事，但 Maven 解析前缀时默认只搜 `org.apache.maven.plugins` 和 `org.codehaus.mojo` 两个 groupId，自定义 groupId 要先加进 `settings.xml` 的 `<pluginGroups>` 才能用短前缀。

想让团队共享插件，把它 `mvn deploy` 到内部 Nexus/Artifactory 仓库，使用方在自己的 pom 或 `settings.xml` 里配好仓库地址即可，坐标引用方式完全不变。

插件工程与使用方工程之间只靠坐标衔接：

![插件工程与使用方工程经仓库衔接的完整链路](assets/maven-plugin-03-dev-usage-flow.drawio.svg)

## 六、插件测试与调试

插件是构建基础设施，一个行为异常的插件会阻断整个团队的构建，测试不能省。

### 6.1 单元测试：MojoRule

引入 `maven-plugin-testing-harness`，用 JUnit 4 的 `MojoRule` 实例化 Mojo、注入参数、调用 `execute()`：

```xml
<dependency>
    <groupId>org.apache.maven.plugin-testing</groupId>
    <artifactId>maven-plugin-testing-harness</artifactId>
    <version>3.3.0</version>
    <scope>test</scope>
</dependency>
<!-- harness 3.3.0 基于旧组件模型，需要补一个 maven-compat -->
<dependency>
    <groupId>org.apache.maven</groupId>
    <artifactId>maven-compat</artifactId>
    <version>3.9.6</version>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>junit</groupId>
    <artifactId>junit</artifactId>
    <version>4.13.2</version>
    <scope>test</scope>
</dependency>
```

测试用 pom 放在 `src/test/resources` 下，声明插件并带上 `<configuration>`，然后这样测：

```java
public class BuildSummaryMojoTest {

    @Rule
    public MojoRule rule = new MojoRule();

    @Test
    public void shouldGenerateBuildSummaryFile() throws Exception {
        File pom = new File("target/test-classes/unit/pom.xml");
        MavenProject project = rule.readMavenProject(pom);
        BuildSummaryMojo mojo = (BuildSummaryMojo) rule.lookupConfiguredMojo(project, "build-summary");

        assertNotNull(mojo);
        mojo.execute();

        File summary = new File(project.getBuild().getDirectory(), "build-summary.txt");
        assertTrue(summary.isFile());
    }
}
```

除了验证「文件生成了」，别忘了测失败路径：把 `enabled` 设成 false 断言跳过、把输出目录指向只读路径断言异常传播。

### 6.2 集成测试：maven-verifier

单元测试跑不了插件与真实 Maven 容器的完整交互。`maven-verifier` 提供了另一层保障：在一个临时 Maven 示例工程里真正执行 `mvn package`，然后断言目标文件生成、构建日志包含预期信息、失败场景下构建正确中断。Apache 官方插件源码里大量使用这个套路，值得模仿。

### 6.3 远程调试与问题定位

插件运行在 Maven 自己的 JVM 里，调试要用远程模式。`mvnDebug` 脚本启动时会默认加上 `-Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=y,address=8000`，JVM 挂起等待调试器：

```bash
mvnDebug com.drizzlepal.maven:build-summary-maven-plugin:1.0.0:build-summary
```

IDE 里新建 Remote JVM Debug 配置，端口填 8000，attach 之后 JVM 继续运行，断点可以直接打在 `execute()` 里。想换端口，把 `-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005` 写进 `MAVEN_OPTS` 再用普通 `mvn` 启动。

![插件三类常见问题的定位路径](assets/maven-plugin-05-debug-troubleshooting.drawio.svg)

日常排障按症状找路径：目标没执行，先看 pom 里 execution 的 `phase`、`goal` 声明，再用 `mvn -X` 看目标实际执行顺序；参数没注入，解压插件 jar 检查 `plugin.xml` 里的参数声明；逻辑出错，上远程断点单步走。

## 七、常见坑与最佳实践

1. **依赖范围必须是 provided**：Maven API 相关依赖打进插件 jar 后，会和 Maven 内核的同名类冲突，这类冲突报出来的 NoClassDefFoundError 常常指向莫名其妙的类。
2. **线程安全标记不能乱写**：并行构建（`mvn -T`）下，未标 `threadSafe = true` 的插件会被 Maven 记警告。标记了就要守住承诺：不依赖共享静态状态，不写死公共临时路径。Mojo 的实例字段由 Maven 在每次执行前注入，一般可视为实例私有。
3. **defaultPhase 只是默认值**：使用方可以用 `<phase>` 把目标绑到别的阶段，甚至不绑阶段、命令行手动调用。插件逻辑不要假设自己一定跑在默认阶段。
4. **别在 execute() 里做重 IO 或远程调用**：插件执行占着构建线程，一次几秒的远程调用乘上模块数就是全组的等待时间；必须做时加超时和缓存。
5. **描述符靠生成，不靠手写**：`plugin.xml` 始终由 `maven-plugin-plugin` 生成，改了注解记得重新 `mvn install`，使用方才能看到新参数。
6. **版本兼容提前声明**：插件 API 在 Maven 主版本间有过破坏性变更，发布前在文档里写清支持的 Maven 版本范围，`maven-plugin-api` 按最低支持版本编译。

## 八、小结

1. Maven 自定义插件的核心单元是 Mojo：标注 `@Mojo` 的 Java 类，绑定到生命周期阶段，执行 `execute()`。
2. 插件 jar 里必须有 `maven-plugin-plugin` 生成的 `META-INF/maven/plugin.xml` 描述符，Maven 靠它解析目标与参数。
3. 所有 Maven API 依赖用 `provided` 作用域，`MavenProject` 在 `maven-core` 里，不在 `maven-project` 里。
4. 参数通过 `@Parameter` 加 `${...}` 表达式注入，取值优先级：pom 显式配置、命令行 `-D` 属性、`defaultValue`。
5. 使用方按全坐标引用插件；短前缀需要把自定义 groupId 注册进 `settings.xml` 的 `<pluginGroups>`。
6. 插件必须配测试：MojoRule 测逻辑，maven-verifier 测与真实 Maven 容器的交互；调试用 `mvnDebug` 远程断点。

把团队构建流程里的零散脚本沉淀成插件，短期看是多写了几个类，长期换来的是可版本化、可测试、一条命令可复现的构建流程。

---

## 附录：参考资料与工具箱

| 类别 | 推荐资源 |
|------|---------|
| **官方文档** | [Guide to Developing Java Plugins](https://maven.apache.org/guides/plugin/guide-java-plugin-development.html) |
| **注解与描述符** | [Maven Plugin Tools](https://maven.apache.org/plugin-tools/)（`@Mojo`、`@Parameter` Javadoc 与描述符格式） |
| **测试框架** | [Maven Plugin Testing](https://maven.apache.org/plugin-testing/)（`maven-plugin-testing-harness`、`maven-verifier`） |
| **源码示例** | Apache 官方插件仓库（`maven-compiler-plugin`、`maven-resources-plugin` 等，看真实插件的参数声明与测试写法） |
| **书籍** | 《Maven 实战》（许晓斌） |

---

*文档版本：v1.0 | 维护者：DrizzlePal 技术组*
