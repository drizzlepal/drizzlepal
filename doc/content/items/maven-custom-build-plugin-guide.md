# Maven 自定义构建插件全解：从 Mojo 编写到打包、测试与落地

> 归档自 `drizzlepal-tech-blog` | 标签：Maven、构建工具、Mojo、自定义插件、构建插件、插件开发

---

Maven 是 Java 工程事实上的构建标准，内置的 compile、test、package、install、deploy 等插件能覆盖大多数通用场景。但企业级构建流程往往超出这些边界：打包前需要自动生成版本资源文件、构建后要校验依赖许可证、多模块工程需要统一执行自定义检查、构建产物还要附加元数据推送到内部仓库。把这些零散的 shell 脚本或 Jenkins 步骤封装成自定义 Maven 构建插件，既能让构建逻辑随代码版本管理，也能让开发者用一条 `mvn` 命令就完成全部构建步骤。

本文从 Maven 插件架构与 Mojo 基础讲起，手写一个可运行的自定义插件，再依次讲解参数绑定、打包安装、在项目中引用、测试调试以及常见坑与最佳实践，帮助读者从“只会使用插件”过渡到“能编写和维护插件”。

文章包含五张配图，分别对应生命周期与目标绑定、Mojo 执行流程、插件开发与使用流程、参数绑定与注入、插件调试定位。

## 一、为什么需要自定义 Maven 插件

Maven 内置插件围绕标准生命周期（clean、default、site）设计，每个阶段关联一组默认目标，例如 `compile` 阶段对应 `maven-compiler-plugin:compile`。这些插件的行为是固定的，配置项也有限，无法满足以下常见场景：

| 场景 | 内置插件的局限 | 自定义插件能做什么 |
|------|-------------|----------------|
| 打包前生成版本资源文件 | 资源复制只能照搬文件，无法在构建时注入 Git 提交号、构建时间 | 在 `process-resources` 阶段动态写入 `version.properties` |
| 构建后校验依赖许可证 | 没有内置的许可证扫描目标 | 在 `verify` 阶段遍历依赖树，拒绝禁止的许可证 |
| 多模块工程统一自定义检查 | 各模块 pom 重复写相同脚本，难以统一维护 | 把检查逻辑封装为插件，所有模块引用同一坐标 |
| 构建产物附加元数据推送内部仓库 | `deploy` 只上传 jar/pom，不支持附加自定义文件 | 在 `deploy` 阶段上传构建摘要、扫描报告等附件 |

自定义 Maven 插件的核心就是**Mojo**（Maven plain Old Java Object），一个标注了 `@Mojo` 注解的 Java 类，绑定到生命周期的某个阶段执行。Maven 在构建时实例化 Mojo、注入参数，再调用其 `execute()` 方法。

## 二、Maven 插件架构与 Mojo 基础

### 2.1 插件的组成

一个 Maven 插件工程的打包方式是 `maven-plugin`，编译打包后生成的 jar 里包含：

- **Mojo 类**：继承 `AbstractMojo`（或实现 `Mojo` 接口），标注 `@Mojo`，定义目标名与默认绑定阶段。
- **描述符（plugin.xml）**：由 `maven-plugin-plugin` 扫描 `@Mojo` / `@Parameter` 注解自动生成，记录每个目标的名称、参数、默认值、描述等。Maven 读取它来了解插件能做什么、参数怎么传。
- **坐标**：`groupId:artifactId:version`，同普通 Maven 工件；使用方在 pom 中按坐标引用。

### 2.2 生命周期与目标绑定

Maven 三套生命周期中，最常用的是 `default`（构建）生命周期，关键阶段依次是：

`validate` → `initialize` → `generate-sources` → `process-sources` → `generate-resources` → `process-resources` → `compile` → `process-classes` → `generate-test-sources` → `process-test-resources` → `test-compile` → `test` → `package` → `verify` → `install` → `deploy`

`@Mojo` 的 `defaultPhase` 属性决定该目标默认绑定到哪个阶段；使用方也可在 pom 中通过 `<phase>` 显式覆盖。同一个插件可以包含多个 Mojo，分别绑定到不同阶段，形成一套构建步骤。

### 2.3 常用注解

| 注解 | 作用 | 典型用法 |
|------|------|---------|
| `@Mojo` | 标记 Mojo 类，声明目标名与默认阶段 | `name = "build-summary", defaultPhase = LifecyclePhase.PACKAGE` |
| `@Parameter` | 声明可从 pom 注入的字段 | `defaultValue = "${project.build.directory}"` |
| `@Component` | 注入 Maven 容器组件 | 注入 `PluginManager`, `MavenSession` 等 |
| `@RequiresDependencyResolution` | 声明执行前需解析依赖 | 保证依赖树已构建完毕 |
| `@Execute` | 声明执行方式与生命周期 | `phase = LifecyclePhase.PACKAGE` |

Maven 中几乎所有可注入的对象都可以通过 `@Parameter(defaultValue = "${...}")` 以表达式形式传入，下一节会详细说明。

## 三、手写第一个自定义 Mojo

下面实现一个最小可运行的插件：在 `package` 阶段，读取当前项目坐标与构建时间，生成一份 `build-summary.txt` 写入 `target` 目录。这个例子足以串通“编写 Mojo → 打包 → 安装 → 引用 → 执行”的完整链路。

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
        <maven.plugin.api.version>3.9.6</maven.plugin.api.version>
        <maven.plugin.annotations.version>3.9.0</maven.plugin.annotations.version>
        <maven.plugin.plugin.version>3.9.0</maven.plugin.plugin.version>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <dependencies>
        <!-- Maven 插件核心 API，编译期使用，运行期由 Maven 容器提供 -->
        <dependency>
            <groupId>org.apache.maven</groupId>
            <artifactId>maven-plugin-api</artifactId>
            <version>${maven.plugin.api.version}</version>
            <scope>provided</scope>
        </dependency>
        <!-- Mojo 与参数注解 -->
        <dependency>
            <groupId>org.apache.maven.plugin-tools</groupId>
            <artifactId>maven-plugin-annotations</artifactId>
            <version>${maven.plugin.annotations.version}</version>
            <scope>provided</scope>
        </dependency>
        <!-- 注入 MavenProject 需要 -->
        <dependency>
            <groupId>org.apache.maven</groupId>
            <artifactId>maven-project</artifactId>
            <version>${maven.plugin.api.version}</version>
            <scope>provided</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <!-- 扫描 @Mojo / @Parameter，生成 META-INF/maven/plugin.xml 描述符 -->
            <plugin>
                <groupId>org.apache.maven.plugin-tools</groupId>
                <artifactId>maven-plugin-plugin</artifactId>
                <version>${maven.plugin.plugin.version}</version>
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

关键点：所有 Maven API 依赖的 `<scope>` 均设为 `provided`。插件运行时由 Maven 容器提供这些类，若设成 `compile`，会把插件 API 污染到使用方的类路径，引发版本冲突。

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

要点：
- 类继承 `AbstractMojo`，可直接使用 `getLog()` 记录构建日志。
- `@Mojo` 的 `name` 即目标名，使用方在 pom 中写 `<goal>build-summary</goal>` 就能调用。
- `execute()` 抛出 `MojoExecutionException` 会让构建失败并中断，适合用于校验类插件。

执行 `mvn install` 后，插件会安装到本地仓库 `~/.m2/repository/com/drizzlepal/maven/build-summary-maven-plugin/1.0.0/`，生成的 jar 内包含 `META-INF/maven/plugin.xml` 描述符。

## 四、参数绑定与注入

自定义插件的灵活性很大程度上来自参数绑定：使用方在 pom 的 `<configuration>` 里改值，Maven 通过表达式求值注入到 Mojo 字段，无需修改插件代码。

### 4.1 @Parameter 常用属性

```java
@Parameter(defaultValue = "${project.build.directory}", required = true, readonly = true)
private File outputDirectory;
```

| 属性 | 含义 |
|------|------|
| `defaultValue` | 默认表达式，未配置时使用；支持 `${...}` Maven 属性 |
| `required` | 为 true 时缺失会报错 |
| `readonly` | 只读，使用方不可覆盖 |
| `property` | 对应的用户属性名，可通过 `-Dkey=value` 在命令行覆盖 |
| `alias` | 描述符中的别名，兼容老版本配置 |

### 4.2 可注入的常见对象

通过表达式可以注入 Maven 构建上下文中的核心对象：

| 表达式 | 注入对象 | 说明 |
|--------|---------|------|
| `${project}` | `org.apache.maven.project.MavenProject` | 当前模型，包含坐标、依赖、资源路径等 |
| `${session}` | `org.apache.maven.execution.MavenSession` | 整个构建会话，含所有模块、请求、执行结果 |
| `${reactorProjects}` | `java.util.List<MavenProject>` | 反应堆中所有模块，多模块构建时可遍历 |
| `${plugin}` | `org.apache.maven.plugin.MavenPlugin` | 当前插件实例本身 |
| `${log}` | `org.apache.maven.plugin.logging.Log` | 构建日志对象（通常直接用 `getLog()`） |

表达式求值发生在 Mojo 实例化之后、`execute()` 之前。如果字段依赖尚未解析的对象，可加 `@RequiresDependencyResolution` 让 Maven 先完成依赖树构造。

## 五、打包、安装与项目引用

### 5.1 打包与安装

在插件工程目录执行：

```bash
mvn clean install
```

构建成功后，本地仓库会多出插件 jar 与 `maven-metadata-local.xml`。使用方无需知道本地路径，直接按坐标引用即可；若需共享给团队，可将插件发布到内部 Nexus/Artifactory 仓库。

### 5.2 在项目中引用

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

执行 `mvn package`，`package` 阶段会触发 `build-summary` 目标，在 `target/` 下生成 `build-summary.txt`。

若想直接在命令行调用而不改 pom，可用插件前缀或全坐标：

```bash
# 用全坐标调用（稳定，推荐）
mvn com.drizzlepal.maven:build-summary-maven-plugin:1.0.0:build-summary

# 若插件已注册前缀，可用前缀（需 maven-metadata 支持前缀映射）
mvn build-summary:build-summary
```

## 六、插件测试与调试

插件是构建基础设施，一个行为异常的插件会阻断整个团队的构建，测试不可省略。

### 6.1 单元测试：MojoRule

引入 `maven-plugin-testing-harness`，用 JUnit 4 的 `MojoRule` 实例化 Mojo、注入参数、调用 `execute()`，断言输出：

```java
// 需依赖 org.apache.maven.plugin-testing:maven-plugin-testing-harness
@RunWith(MojoRule.class)
public class BuildSummaryMojoTest {

    @MojoRule
    public MavenRule mojoRule = new MavenRule();

    @Test
    public void shouldGenerateBuildSummaryFile() throws Exception {
        File pom = new File(getBasedir(), "target/test-classes/unit/pom.xml");
        BuildSummaryMojo mojo = (BuildSummaryMojo) mojoRule.executeMojo(pom, "build-summary");
        File summary = new File(new File(pom.getParentFile(), "target"), "build-summary.txt");
        assertTrue(summary.exists());
        assertTrue(Files.readString(summary.toPath()).contains("com.drizzlepal.maven"));
    }
}
```

### 6.2 集成测试：maven-verifier

单元测试无法覆盖插件与真实 Maven 容器的交互，建议补充 `maven-verifier` 集成测试：在一个临时 Maven 项目中执行 `mvn package`，断言目标文件生成、构建日志包含预期信息、失败场景下构建正确中断。

### 6.3 调试

插件运行在 Maven 自己的 JVM 中，调试时需让 Maven 以调试模式启动并挂载到插件类加载器：

```bash
mvnDebug org.apache.maven.plugins:maven-install-plugin:3.x:install
# 或在 MAVEN_OPTS 中加 -agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005
```

IDE 端口 5005 远程调试即可断点进入 `execute()`。描述符生成是否正确，可解压已安装的插件 jar，查看 `META-INF/maven/plugin.xml`，确保目标名与参数表如预期。

## 七、常见坑与最佳实践

1. **依赖范围必须是 provided**：`maven-plugin-api`、`maven-plugin-annotations` 等设成 `compile` 会污染使用方类路径，导致与使用方 Maven 版本不兼容。
2. **线程安全要谨慎**：`@Mojo(threadSafe = true)` 表示多线程构建时 Mojo 可被并发调用，此时类不能持可变成员状态，所有数据应局部于 `execute()` 方法。
3. **默认阶段与显式绑定**：`defaultPhase` 只是默认值，使用方在 pom 中可覆盖 `<phase>`；编写插件时不要假设一定跑在默认阶段。
4. **不要在 execute 做重 IO 或阻塞操作**：插件执行占据构建线程，耗时操作会直接拖慢整个构建；必要时异步处理并做超时控制。
5. **版本管理与兼容性**：插件 API 在 Maven 主版本间可能有破坏性变更，发布前明确支持的 Maven 版本范围，并在 pom 中声明 `maven-plugin-api` 最低版本。
6. **描述符要随代码生成**：不要手写 `plugin.xml`，始终由 `maven-plugin-plugin` 在 `process-classes` 阶段生成，保证与 `@Mojo` / `@Parameter` 保持一致。

## 八、小结

1. Maven 自定义插件的核心是 Mojo：标注 `@Mojo` 的 Java 类，绑定到生命周期阶段，执行 `execute()`。
2. 插件 jar 需包含由 `maven-plugin-plugin` 生成的 `META-INF/maven/plugin.xml` 描述符，Maven 依据它解析目标与参数。
3. 所有 Maven API 依赖用 `provided` 作用域，避免污染使用方类路径。
4. 参数通过 `@Parameter` + `${...}` 表达式注入，支持默认值、命令行覆盖、只读字段。
5. 使用方按全坐标或前缀在 pom 的 `<build><plugins>` 中声明，绑定 `<phase>`、`<goal>` 与 `<configuration>`。
6. 插件属于构建基础设施，必须配合单元测试（MojoRule）与集成测试（maven-verifier），并在真实项目中验证失败场景。

掌握以上内容后，即可将团队构建流程中的零散脚本逐步沉淀为可复用、可版本化、可测试的 Maven 自定义插件。

---

## 附录：参考资料与工具箱

| 类别 | 推荐资源 |
|------|---------|
| **官方文档** | [Maven Plugin Development Guide](https://maven.apache.org/guides/plugin/guide-java-plugin-development.html) |
| **插件 API 参考** | `maven-plugin-api`、`maven-plugin-annotations` Javadoc |
| **描述符生成** | `maven-plugin-plugin`（`descriptor` 目标，生成 `plugin.xml`） |
| **测试框架** | `maven-plugin-testing-harness`（MojoRule 单元测试）、`maven-verifier`（集成测试） |
| **源码示例** | Apache Maven 插件源码（`maven-compiler-plugin`、`maven-resources-plugin` 等） |
| **仓库发布** | Nexus / Artifactory 仓库配置，`mvn deploy` 发布自定义插件 |

---

*文档版本：v1.0 | 维护者：DrizzlePal 技术组*
