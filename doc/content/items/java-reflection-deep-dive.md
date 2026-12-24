# Java 反射深度解析：Class 对象、Method.invoke 与两代实现

> 归档自 `drizzlepal-tech-blog` | 标签：Java、反射、JVM、MethodHandle

反射是在运行时通过 Class 对象读取类的元数据（字段、方法、构造器），并借助 JVM 的底层能力访问或调用它们。元数据来自类加载时 JVM 解析 class 文件得到的结构，Method.invoke 最终通过 JNI 本地调用或动态生成的字节码／MethodHandle 去执行目标方法。JDK 18 之前和之后的实现差别很大。

## 一、反射的基础：Class 对象和元数据

类加载时，JVM 解析 class 文件，在元空间里建立 InstanceKlass（C++ 结构，存字段、方法表、常量池等），并在堆里创建对应的 java.lang.Class 对象，作为 Java 层访问元数据的入口。每个类只有一个 Class 对象，由类加载器在加载时创建。

| 部分 | 位置 | 作用 |
|------|------|------|
| InstanceKlass | 元空间 | JVM 内部的类元数据，包含方法数组、字段信息、常量池、虚方法表 |
| Class 对象 | 堆 | Java 层访问元数据的入口，每个类只有一个，由类加载器加载时创建 |

![Class 对象与 InstanceKlass 镜像关系：类加载 → 元空间 InstanceKlass → 堆 Class 对象](assets/java-reflection-01-class-mirror.drawio.svg)

获取 Class 的三种方式：

java
Class<?> c1 = User.class;                    // 编译期已知，不触发初始化
Class<?> c2 = user.getClass();               // 通过实例
Class<?> c3 = Class.forName("com.xx.User");  // 按名字加载，默认触发初始化

反射能工作的前提，是运行时元数据一直保留在 JVM 里，不像 C++ 编译后类型信息基本丢失。

## 二、获取成员：getMethod 等是怎么来的

java
Method m = clazz.getDeclaredMethod("foo", String.class);

流程：

![反射获取成员流程：getDeclaredMethod → ReflectionData 缓存 → native getDeclaredMethods0 → Method 对象数组 → 查找](assets/java-reflection-02-getmember-flow.drawio.svg)

Class 内部有一个缓存结构 ReflectionData（用 SoftReference 持有），首次调用时通过 native 方法 getDeclaredMethods0 向 JVM 要这个类的所有方法，转换成 Method 对象数组缓存起来。之后按名字和参数类型在缓存里查找。

每次 getMethod 返回的是 Method 的拷贝（copy()），内部共享同一个根对象（root）和同一个 MethodAccessor，避免调用方修改 Method 的状态（如 setAccessible）影响别人。

Method 对象里保存的信息：所属类、方法名、参数类型、返回类型、异常类型、修饰符、slot（方法在 JVM 方法数组中的下标，用来在 JVM 内定位到真正的方法）、注解等。

| 方法 | 查找范围 |
|------|----------|
| getMethod | 本类和父类的 public 方法 |
| getDeclaredMethod | 本类声明的所有方法，不含继承的 |

## 三、Method.invoke 的执行流程

![Method.invoke 执行流程：权限检查 → MethodAccessor → 参数检查和拆装箱 → 调用目标方法 → 异常包装](assets/java-reflection-03-invoke-flow.drawio.svg)

JDK 8 的 Method.invoke 大致是：

java
public Object invoke(Object obj, Object... args) {
    if (!override) {
        if (!Reflection.quickCheckMemberAccess(clazz, modifiers)) {
            Class<?> caller = Reflection.getCallerClass();
            checkAccess(caller, clazz, obj, modifiers);
        }
    }
    MethodAccessor ma = methodAccessor;
    if (ma == null) ma = acquireMethodAccessor();
    return ma.invoke(obj, args);
}

步骤：权限检查 → 获取访问器 → 参数检查和拆装箱 → 调用目标方法 → 异常包装（目标方法抛出的异常会被包成 InvocationTargetException）。

## 四、两代实现

### 1. JDK 17 及之前：Native 访问器 + 动态生成字节码（膨胀机制）

![JDK 17 及之前的双轨膨胀机制：NativeMethodAccessorImpl JNI → 阈值 15 → GeneratedMethodAccessorN 字节码访问器](assets/java-reflection-04-jdk17-inflation.drawio.svg)

MethodAccessor 有两种实现，会随调用次数切换：

| 阶段 | 实现 | 特点 |
|------|------|------|
| 前几次调用 | NativeMethodAccessorImpl | 通过 JNI 调用 native 的 invoke0，由 JVM 内部（JVM_InvokeMethod 一路到 JavaCalls::call）去执行。不需要生成类，启动快，但每次都要跨 Java 和 native 边界，单次调用慢 |
| 超过阈值后 | GeneratedMethodAccessorN | 运行时用 MethodAccessorGenerator 动态生成一个字节码类，里面直接写死 ((Target) obj).foo((String) args[0])。生成有成本，但之后是纯 Java 调用，可被 JIT 优化，单次调用快得多 |

切换的触发点叫膨胀（inflation）：

java
// NativeMethodAccessorImpl.invoke 内部（简化）
if (++numInvocations > ReflectionFactory.inflationThreshold()) {   // 默认阈值 15
    MethodAccessorImpl acc = generate bytecode accessor;
    parent.setDelegate(acc);
}
return invoke0(method, obj, args);

结构上是委托模式：DelegatingMethodAccessorImpl 外层包着真正的访问器，膨胀时只需替换委托对象。相关系统属性：

| 参数 | 作用 |
|------|------|
| -Dsun.reflect.inflationThreshold=N | 调整膨胀阈值 |
| -Dsun.reflect.noInflation=true | 第一次就生成字节码访问器 |

生成的类由专门的 DelegatingClassLoader 加载，这也是反射大量使用时元空间里会出现很多 GeneratedMethodAccessorN 类的原因。

### 2. JDK 18 起（JEP 416）：基于 MethodHandle 重新实现

![JDK 18 起基于 MethodHandle 的统一实现：Method.invoke → DirectMethodHandleAccessor → MethodHandle → JIT 内联](assets/java-reflection-05-jdk18-methodhandle.drawio.svg)

核心反射被重写成基于 java.lang.invoke 的方法句柄：

| 变化 | 说明 |
|------|------|
| 不再有 JNI 访问器加动态生成字节码的双轨机制 | Method.invoke 内部改成通过 MethodHandle 调用（如 DirectMethodHandleAccessor） |
| 好处 | 实现统一、更易维护；MethodHandle 在被 JIT 常量折叠、内联时性能好 |
| 特例 | JVM 启动早期（java.lang.invoke 还没初始化好时）仍用 native 访问器 |
| 适用范围 | Method、Constructor、Field 的访问都改了 |

在 JDK 18 到 21 之间可以用 -Djdk.reflect.useDirectMethodHandle=false 切回旧实现，更新的版本里旧实现已被移除，这块的具体版本边界请以所用 JDK 的发布说明为准。

## 五、字段访问和对象创建

### Field.get / set

旧实现：UnsafeFieldAccessorImpl 系列，利用 Unsafe 按字段偏移量直接读写内存，并区分 int、long、Object 等类型的访问器，避免装箱。

JDK 18 起：同样改成基于方法句柄（也是 VarHandle 那一套的内部实现）。

static final 字段、final 字段修改有额外限制：final 实例字段在 setAccessible(true) 后通常能改，但不保证对已被 JIT 常量折叠的代码可见；record 和隐藏类的 final 字段不允许修改；JDK 12 起禁止通过反射修改 static final 字段。

### Constructor.newInstance

同样由 ConstructorAccessor 实现：旧版本有 native 版本和生成字节码版本（GeneratedConstructorAccessorN），新版本改为方法句柄。Class.newInstance() 已废弃（会绕过编译期对受检异常的检查），推荐 getDeclaredConstructor().newInstance()。

## 六、访问控制与 setAccessible

java
Method m = clazz.getDeclaredMethod("secret");
m.setAccessible(true);
m.invoke(obj);

setAccessible(true) 只是把 AccessibleObject.override 置为 true，之后 invoke 跳过 checkAccess，所以既能访问私有成员，也略微更快。

JDK 9 模块系统之后：setAccessible 受模块封装约束，默认不能对其他模块里未开放（opens）的包做深度反射。JDK 9 到 15：非法反射默认只警告（--illegal-access=permit）；JDK 16 起默认拒绝，JDK 17 起该选项被移除，只能用 --add-opens 显式放开：

java
--add-opens java.base/java.lang=ALL-UNNAMED

这就是升级 JDK 后很多老框架报 InaccessibleObjectException 的原因。

另外，@CallerSensitive 注解标记的方法（如 Class.forName、Method.invoke）会通过 Reflection.getCallerClass() 获取调用者，用来做权限和类加载器判断，所以反射调用的栈信息很重要。

## 七、为什么反射比直接调用慢

![反射调用开销来源：查找成本、权限检查、参数装箱、JIT 难以内联、异常包装、GC 压力](assets/java-reflection-06-overhead.drawio.svg)

| 开销来源 | 说明 |
|----------|------|
| 查找成本 | getMethod 要在方法数组中按名字和参数类型匹配、做拷贝 |
| 权限检查 | 每次 invoke 都可能检查访问权限（setAccessible(true) 可免） |
| 参数装箱和数组分配 | invoke(Object, Object...) 要把参数装进 Object[]，基本类型要装箱，返回值也要拆箱 |
| 参数校验和类型转换 | 检查参数个数和类型是否匹配 |
| JIT 难以优化 | 目标方法在运行时才确定，旧实现中的 native 访问器完全无法内联；字节码访问器和方法句柄在特定条件下（调用点稳定）才能内联 |
| 异常包装 | 目标方法抛异常被包成 InvocationTargetException |
| 逃逸和 GC 压力 | 每次调用产生的临时数组、装箱对象增加分配 |

实际数量级差异取决于 JDK 版本、JIT 状态和调用方式，要用 JMH 实测，不要凭经验断言。

## 八、优化方式

缓存 Method、Field、Constructor 对象：避免每次查找，这是收益最大的一步（Spring、MyBatis 等框架都有缓存）。

setAccessible(true)：跳过权限检查。

用 MethodHandle：MethodHandles.lookup().findVirtual(...)，把句柄保存在 static final 字段里，JIT 能常量折叠和内联，性能接近直接调用；invokeExact 要求类型严格匹配。

LambdaMetafactory：生成一个函数式接口的实现，把反射调用变成普通的接口调用，很多框架（如部分 BeanUtils、对象映射库）用它做加速。

字节码生成：运行时用 ASM、ByteBuddy、Javassist 生成专门的访问类（CGLIB、Spring 的部分实现是这类思路）。

编译期代码生成：用注解处理器（MapStruct、Lombok 等）在编译期生成代码，运行时完全没有反射开销，也对 GraalVM native image 更友好。

对热点路径，考虑避免反射，用接口、策略模式、switch 等直接调用。

## 九、反射的典型应用

| 场景 | 说明 |
|------|------|
| Spring IoC / AOP | 按类名创建 Bean、注入字段、调用 @Bean 方法，JDK 动态代理内部也依赖反射 |
| ORM（MyBatis、Hibernate） | 结果集映射到实体字段 |
| 序列化（Jackson、Gson） | 读取对象字段转成 JSON，或反向构造对象 |
| 注解处理 | 运行时读取注解并据此处理，如 @Transactional、@RequestMapping |
| 动态代理 | Proxy.newProxyInstance 生成代理类，转发到 InvocationHandler.invoke |
| 插件和 SPI | 按配置的类名加载实现类 |
| 测试框架 | JUnit 通过反射发现和调用测试方法，Mockito 构造 mock |

## 十、反射的缺点

性能开销，尤其在热点路径上。破坏封装，绕过 private 约束，容易引入隐蔽依赖。丧失编译期检查：方法名、参数类型写错只能在运行时发现。安全限制：模块系统、安全管理器会限制反射。与 AOT 编译不友好：GraalVM native image 需要在配置里提前声明会被反射使用的类和成员，否则会找不到；Android 混淆（ProGuard、R8）会改名，也要保留相关类。可读性、可维护性差。

## 十一、一句话总结

反射靠的是类加载后 JVM 保留的运行时元数据：每个类对应元空间里的 InstanceKlass 和堆里的 Class 对象，getMethod 等通过 native 方法取得元数据并缓存成 Method 对象（返回拷贝，共享同一个访问器）；Method.invoke 经过权限检查后委托给 MethodAccessor 执行，JDK 17 及之前先用 JNI 的 native 访问器，调用约 15 次后“膨胀”为动态生成的字节码访问器，JDK 18 起（JEP 416）统一改为基于 MethodHandle 的实现；反射比直接调用慢，主要因为查找、权限检查、参数装箱、JIT 难以内联，优化手段是缓存反射对象、setAccessible(true)、MethodHandle 或 LambdaMetafactory、字节码生成和编译期代码生成；JDK 9 之后受模块系统约束，跨模块深度反射需要 --add-opens。
