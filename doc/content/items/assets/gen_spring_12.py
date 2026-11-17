import sys
from pathlib import Path

sys.path.insert(0, "/home/songyu/.hermes/cache/scratch")
import diagram as D  # noqa: E402

# 图1：GraalVM 原生镜像构建流程与 AOT 限制
graalvm_aot = D.build_svg(
    "GraalVM 原生镜像：AOT 编译流程与运行时限制",
    [
        ("构建期", [
            D.Node("source", "Java 源码 / 字节码", sub="应用代码 + 依赖库"),
            D.Node("native-image", "native-image 编译器", sub="SubstrateVM 闭包分析 + 即时编译", tone="accent"),
            D.Node("image", "原生可执行文件", sub="ELF/PE/Mach-O，无 JVM 启动"),
        ]),
        ("AOT 限制（运行时）", [
            D.Node("reflection", "反射受限", sub="需显式注册 Reachability Metadata", tone="warn"),
            D.Node("proxy", "动态代理受限", sub="JDK Proxy / CGLIB 需提前配置", tone="warn"),
            D.Node("serialization", "序列化受限", sub="ObjectInputStream 需类在镜像中", tone="warn"),
            D.Node("dynamic-class", "动态类加载受限", sub="Class.forName / 定义类需配置", tone="warn"),
            D.Node("jni", "JNI 访问", sub="需 --allow-incomplete-classpath 或显式声明"),
        ]),
        ("Spring AOT 处理", [
            D.Node("spring-aot", "SpringAotProcessor", sub="编译期生成 Bean 定义、代理、配置类", tone="accent"),
            D.Node("hints", "RuntimeHints 注册", sub="ReflectionHintsRegistrar / JdkRuntimeHintsRegistrar", tone="accent"),
            D.Node("aot-facts", "AotDetector / GraalVMNativeConfiguration", sub="检测环境、生成 hint 文件"),
        ]),
    ],
    [
        {"from": "source", "to": "native-image"},
        {"from": "native-image", "to": "image"},
        {"from": "native-image", "to": "reflection", "dashed": True, "tone": "warn"},
        {"from": "native-image", "to": "proxy", "dashed": True, "tone": "warn"},
        {"from": "native-image", "to": "serialization", "dashed": True, "tone": "warn"},
        {"from": "native-image", "to": "dynamic-class", "dashed": True, "tone": "warn"},
        {"from": "spring-aot", "to": "hints"},
        {"from": "spring-aot", "to": "aot-facts"},
        {"from": "hints", "to": "reflection", "style": "elbow"},
        {"from": "hints", "to": "proxy", "style": "elbow"},
    ],
    subtitle="Spring AOT 在编译期完成自动配置、代理生成、反射注册，把运行时动态行为前置到构建期",
    notes=[
        "GraalVMNativeConfiguration 类在 org.springframework.aot.hint 包下，负责收集并写入 reflect-config.json 等",
        "未注册的反射/代理/序列化在原生镜像里会抛 NoClassDefFoundError 或 AccessDeniedError",
    ],
)

# 图2：虚拟线程与 Spring MVC / WebFlux 交互模型
virtual_threads = D.build_svg(
    "虚拟线程：Spring MVC / Tomcat / Reactor Netty 的执行模型变化",
    [
        ("传统平台线程（Thread-per-Request）", [
            D.Node("platform", "平台线程 1:1 内核线程", sub="栈固定 ~1MB，上下文切换昂贵", tone="warn"),
            D.Node("tomcat-pool", "Tomcat 线程池（默认 200）", sub="受限于 OS 线程数，高并发易耗尽"),
            D.Node("blocking", "阻塞 I/O 占住线程", sub="数据库、HTTP 调用、锁等待都在挂起线程"),
        ]),
        ("虚拟线程（Thread-per-Request 但廉价）", [
            D.Node("virtual", "Thread.ofVirtual()", sub="栈动态伸缩，百万级并发可行", tone="accent"),
            D.Node("carrier", "Carrier 线程（平台线程）", sub="虚拟线程跑在载体线程上，park 时让出"),
            D.Node("pinning", "Pinning 风险", sub="synchronized / native / FileSystem 在载体上阻塞", tone="warn"),
            D.Node("structured", "StructuredTaskScope", sub="并发子任务、自动取消、异常聚合", tone="accent"),
        ]),
        ("Spring 集成点", [
            D.Node("mvc", "spring.threads.virtual.enabled=true", sub="DispatcherServlet 用虚拟线程处理请求", tone="accent"),
            D.Node("tomcat-v", "Tomcat 10.1+ / Undertow", sub="Connector 用 VirtualThreadExecutor"),
            D.Node("reactor", "Reactor Netty", sub="非阻塞事件循环 + 虚拟线程混合，Scheduler.virtual()"),
            D.Node("tx", "@Transactional 在虚拟线程", sub="事务边界随虚拟线程生命周期，无需额外配置"),
        ]),
    ],
    [
        {"from": "platform", "to": "tomcat-pool"},
        {"from": "tomcat-pool", "to": "blocking"},
        {"from": "virtual", "to": "carrier"},
        {"from": "carrier", "to": "pinning", "tone": "warn"},
        {"from": "virtual", "to": "structured"},
        {"from": "mvc", "to": "virtual"},
        {"from": "tomcat-v", "to": "virtual"},
        {"from": "reactor", "to": "virtual", "style": "elbow"},
        {"from": "tx", "to": "virtual"},
    ],
    subtitle="spring.threads.virtual.enabled=true 让 Spring MVC 走虚拟线程；WebFlux 仍以事件循环为主，可用 virtual() Scheduler 处理阻塞逻辑",
    notes=[
        "Pinning 可用 -Djdk.tracePinnedThreads=full / -Djdk.tracePinnedThreads=short 检测",
        "StructuredTaskScope.open(Joiner) 在 JDK 21+ 稳定，Spring 6.1+ 提供 StructuredTaskScopeSupport",
        "数据库连接池（HikariCP）仍受平台线程限制，虚拟线程不直接解决连接池瓶颈",
    ],
)

# 图3：Jakarta EE 9+ 命名空间迁移与兼容层
jakarta_migration = D.build_svg(
    "javax → jakarta 命名空间迁移：Spring Boot 3.x 的基线变更",
    [
        ("变更范围", [
            D.Node("packages", "包名变更", sub="javax.* → jakarta.*（Servlet、JPA、JTA、Validation、Faces 等）", tone="accent"),
            D.Node("coordinates", "Maven 坐标变更", sub="javax.servlet:javax.servlet-api → jakarta.servlet:jakarta.servlet-api"),
            D.Node("spec", "规范版本跃升", sub="Servlet 5.0 / JPA 3.0 / JTA 2.0 / Bean Validation 3.0"),
        ]),
        ("Spring Boot 3.x 的处理", [
            D.Node("baseline", "基线要求", sub="JDK 17+、Jakarta EE 9+、Tomcat 10.1+ / Jetty 11+", tone="accent"),
            D.Node("auto-config", "自动配置适配", sub="SpringBoot 3.0 所有自动配置类已迁移到 jakarta 命名空间"),
            D.Node("compat", "兼容模块", sub="spring-web 仍导出 Servlet 3.1/4.0 接口桥接，但不再内置 javax API"),
        ]),
        ("应用层迁移清单", [
            D.Node("imports", "导入替换", sub="全项目批量替换 import javax.* → import jakarta.*"),
            D.Node("persistence", "persistence.xml", sub="<provider>、<class>、<property> 均需 jakarta 命名空间"),
            D.Node("web-xml", "web.xml / Servlet 注解", sub="@WebServlet、@WebFilter、@MultipartConfig 等注解包名变更"),
            D.Node("validation", "Bean Validation", sub="javax.validation → jakarta.validation，Hibernate Validator 7+"),
            D.Node("jta", "JTA / 事务", sub="javax.transaction → jakarta.transaction，Narayana / Atomikos 适配"),
        ]),
    ],
    [
        {"from": "packages", "to": "coordinates"},
        {"from": "coordinates", "to": "spec"},
        {"from": "baseline", "to": "auto-config"},
        {"from": "auto-config", "to": "compat"},
        {"from": "imports", "to": "persistence"},
        {"from": "imports", "to": "web-xml"},
        {"from": "imports", "to": "validation"},
        {"from": "imports", "to": "jta"},
    ],
    subtitle="Spring Boot 3.0 = Jakarta EE 9+ 基线，无 javax 兼容包；升级本质是包名替换 + 规范版本跃升 + 容器最低版本要求",
    notes=[
        "Spring Framework 6.x 已全面迁移 jakarta 命名空间，Spring Boot 3.x 继承该基线",
        "第三方库若未迁移（如老版本 MyBatis、Shiro、某些内部库），需排除 javax 传递依赖或升级库版本",
        "可用 OpenRewrite 风格配置自动化迁移：rewrite-java:java.jakarta.*",
    ],
)

OUT = Path("doc/content/items/assets")
for slug, svg in (
    ("spring-12-graalvm-aot", graalvm_aot),
    ("spring-12-virtual-threads", virtual_threads),
    ("spring-12-jakarta-migration", jakarta_migration),
):
    path = OUT / f"{slug}.svg"
    path.write_text(svg, encoding="utf-8")
    print(path, len(svg))