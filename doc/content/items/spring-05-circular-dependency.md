# 循环依赖与三级缓存：那第三级到底在防什么

> 标签：Spring、循环依赖、三级缓存

"Spring 用三级缓存解决循环依赖"这句话人人会说，但被追问"为什么要三级，两级不够吗"，多数人答不上来。答案藏在第三级存的东西里：前两级是缓存，第三级是一个能延迟产出引用的工厂，AOP 代理靠它在正确的时刻生成。

## 一、三级缓存各存什么

```java
// DefaultSingletonBeanRegistry
private final Map<String, Object> singletonObjects = new ConcurrentHashMap<>(256);          // ① 成品
private final Map<String, Object> earlySingletonObjects = new ConcurrentHashMap<>(16);      // ② 早期引用（半成品）
private final Map<String, ObjectFactory<?>> singletonFactories = new HashMap<>(16);         // ③ 能生产早期引用的工厂
```

三个 Map 装的东西不一样。① `singletonObjects` 是走完整个生命周期的成品，含代理，`getBean` 主要从这里命中；② `earlySingletonObjects` 放的是从 ③ 取出来的早期引用，作用是让同一个引用不被反复生成；③ `singletonFactories` 存的是 `ObjectFactory`，调用 `getObject()` 才真正产出早期引用，而这一步可能返回代理。

③ 的写入位置很关键，在 `doCreateBean` 里、实例化之后、属性填充之前：

```java
// AbstractAutowireCapableBeanFactory#doCreateBean
boolean earlySingletonExposure = (mbd.isSingleton() && this.allowCircularReferences
        && isSingletonCurrentlyInCreation(beanName));
if (earlySingletonExposure) {
    addSingletonFactory(beanName, () -> getEarlyBeanReference(beanName, mbd, bean));
}
populateBean(beanName, mbd, instanceWrapper);   // 属性填充在之后
```

`getEarlyBeanReference` 会遍历所有 `SmartInstantiationAwareBeanPostProcessor`，其中 `AbstractAutoProxyCreator` 就是在这里"提前"返回代理。注意它是有条件的：工厂躺在 Map 里不产出任何东西，只有依赖方真的来取早期引用，代理才会被创建。

![三级缓存与 A→B→A 的早期引用时序](assets/spring-05-three-levels.svg)

## 二、一轮完整的循环依赖

假设 `A` 依赖 `B`，`B` 依赖 `A`，都是字段注入或 setter 注入：

1. `getBean(A)` 缓存里没有，进 `createBean(A)`；
2. 实例化 A，此时 A 是个空壳，字段全是 null；
3. 把 A 的 `ObjectFactory` 放进 ③ `singletonFactories`；
4. `populateBean(A)` 发现要注入 B，转去 `getBean(B)`；
5. 缓存里没有 B，`createBean(B)` 实例化之后，同样把 B 的工厂放进 ③；
6. `populateBean(B)` 发现要注入 A，回头 `getBean(A)`；
7. 这一步是关键：`getSingleton("a", true)`，第二个参数允许返回早期引用。① 里没有，于是从 ③ 取出 A 的工厂，调 `getObject()` 拿到早期引用，同时放进 ②；
8. B 注入到这个早期引用。如果 A 需要代理，这里拿到的就是代理。B 完成初始化，进入 ①；
9. 回到第 4 步，A 走完剩下的初始化。`addSingleton` 时如果 ② 里已有早期引用且与最终对象一致，直接用它；不一致就抛那个著名的异常，见第五节。

## 三、为什么必须是三级，两级不行

如果只有 ① 和 ②，也就是实例化完就把对象直接塞进二级缓存，会出两个问题。

第一，决定不了放原对象还是代理。对象刚实例化时 `BeanPostProcessor` 还没跑，没人知道它最终会不会被 AOP 包装。放进 ② 的如果是原对象，B 拿到的就是一个没有事务、没有异步的 A，`BeanCurrentlyInCreationException: …has been injected into other beans in its raw version…` 说的正是这件事。

第二，代理会被提前生成。为了绕开上一条，在实例化后立刻建代理，那所有 Bean 都要走一次代理判断，包括根本不需要代理的绝大多数，而切点匹配本身是有成本的。

第三级用一个工厂把"生成早期引用"延后到真有人要的那一刻：没人要就不生成，有人要时 `getEarlyBeanReference` 做的正好是"需要代理就返回代理"。两级缓存补不上这个位置，因为缓存只能存一个已经存在的对象，存不下"可能还要再加工一次"这个状态。

## 四、为什么构造器注入无解

循环依赖能被化解的前提是先有一个空壳对象可以暴露出去。构造器注入要求在实例化阶段就拿到对方：

```text
new A(B) → 需要 B → new B(A) → 需要 A → A 还没实例化完 → 死锁
```

此时 `singletonFactories` 里根本没有 A，因为 `addSingletonFactory` 在 `createBeanInstance` 之后才执行。所以构造器注入的循环依赖无解，只能重构或者用 `@Lazy`；prototype 的循环依赖同样无解，`isSingletonCurrentlyInCreation` 与 `allowCircularReferences` 两个条件都不满足。

Spring 团队一直推荐构造器注入，理由也在这里：它把循环依赖从"能跑但可能拿到半成品"变成"启动就报错"。

![为什么第三级不可省，以及构造器与 prototype 为什么无解](assets/spring-05-why-third.svg)

## 五、两个相关开关

```yaml
spring:
  main:
    allow-circular-references: false   # Boot 2.6 起默认 false，即禁止
```

Boot 2.6 起 `allow-circular-references` 默认是 false，也就是禁止。手动打开会退回"能跑"的旧行为，代价是拿到未完整初始化对象的风险一起回来。

`allowRawInjectionDespiteWrapping`（默认 false）管的是另一件事：早期引用是原对象、最终对象却是代理时，允不允许把原对象注入给别人。默认禁止，因为那意味着 B 拿到的是没有切面能力的 A，事务、异步、鉴权全部静默失效，比启动失败危险得多。

那个异常长这样，值得记住全文：

```text
BeanCurrentlyInCreationException: Error creating bean with name 'a':
Bean with name 'a' has been injected into other beans [b] in its raw version
as part of a circular reference, but has eventually been wrapped.
This means that said other beans do not use the final version of the bean.
```

## 六、遇到循环依赖，正确的处理顺序

1. **先判断这是不是设计问题**。A ↔ B 互相依赖，通常意味着中间缺一个职责（C），或者其中一个在做两件事。
2. **能拆就拆**：把共用部分提到第三个 Bean，让依赖变成 A → C ← B。
3. **能解耦就解耦**：用 `ApplicationEventPublisher` 发事件，让 B 监听 A 的变化，把"调用"变成"通知"。
4. **不得已才用 `@Lazy`**：它在注入点放一个代理，打破创建期的强依赖。代价是：`getClass()`/`instanceof` 失真、真正的初始化失败推迟到首次调用、以及团队里每个人都要知道这里有代理。
5. **绝不要打开 `allow-circular-references`** 来"先让它跑起来"。它把编译期能发现的结构问题变成了运行期的半初始化对象。

## 七、一个容易漏掉的变体：`@Async` 自调用

`@Async` 与 `@Transactional` 一样依赖代理。下面这段代码不会异步执行，也不会报任何错：

```java
@Service
public class ReportService {
    public void handle() {
        this.generateAsync();      // 自调用，绕过代理 → 同步执行
    }

    @Async
    public void generateAsync() { ... }
}
```

`this.generateAsync()` 是字节码层面的直接调用，`intercept` 一次都没进。它跟循环依赖没有关系，根因却是同一个：代理只在从容器取出的引用上有效，`this` 永远指向原对象。把 `generateAsync` 抽到另一个 Bean 里，或者 `@Lazy` 注入自身，才是有效修法。

下一篇讲代理本身：JDK 与 CGLIB 怎么选、代理在哪一步生成，以及为什么"自调用失效"是代理模型的必然结果而非 bug。
