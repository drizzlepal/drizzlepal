# Java 对象头内部结构：Mark Word、Klass Pointer 与对齐填充

> 归档自 `drizzlepal-tech-blog` | 标签：Java、JVM、对象头、Mark Word

核心结论：HotSpot 里一个 Java 对象由三部分组成：对象头（Header）、实例数据（Instance Data）、对齐填充（Padding）。对象头又包含两部分（数组对象还多一个）：Mark Word 和 Klass Pointer（类型指针），数组对象额外有数组长度。

以下以 64 位 HotSpot 为例，具体大小和布局随 JDK 版本、是否开启压缩指针而不同，我在相应位置会标注。

## 一、对象的整体结构

对象的整体结构：

对象头 Header
├─ Mark Word：8 字节
├─ Klass Pointer：4 字节（开启压缩）/ 8 字节（关闭）
└─ 数组长度（仅数组对象）：4 字节
实例数据 Instance Data：各字段的值（含父类字段）
对齐填充 Padding：补齐到 8 字节的整数倍

为什么要对齐：HotSpot 要求对象大小是 8 字节的整数倍，CPU 按字对齐访问更高效，也是压缩指针能寻址 32GB 堆的基础。

![对象整体结构：Header + 实例数据 + 对齐填充](assets/jvm-obj-hdr-01-struct.drawio.svg)

## 二、Mark Word：存运行时状态

这是对象头里最核心、最"多变"的部分，它的内容会随对象状态变化而复用同一块空间。

64 位、JDK 8 经典布局（含偏向锁）：

锁状态 | 25 位 | 31 位 | 1 位 | 4 位分代年龄 | 1 位偏向标志 | 2 位锁标志
--- | --- | --- | --- | --- | --- | ---
无锁 | unused | 对象 hashCode | cms_free | 分代年龄 | 0 | 01
偏向锁 | 线程 ID（54 位）+ epoch（2 位） | | 分代年龄 | 1 | 01
轻量级锁 | 指向栈中锁记录（Lock Record）的指针（62 位） | | | | 00
重量级锁 | 指向 Monitor（ObjectMonitor）的指针（62 位） | | | | 10
GC 标记 | 空，用于 GC 标记（转发地址等） | | | | 11

用一句话概括：低 2 位是锁标志，用来区分当前处于哪种状态，其余位的含义随之变化。

Mark Word 里可能存放的信息：

| 信息 | 说明 |
|------|------|
| 哈希码（hashCode） | 调用 hashCode() 或 System.identityHashCode() 后才写入，延迟计算；重写了 hashCode() 的对象不会用到这里 |
| GC 分代年龄 | 4 位，所以最大是 15，这就是晋升阈值上限 15 的来源 |
| 锁状态信息 | 无锁、偏向锁（线程 ID）、轻量级锁（锁记录指针）、重量级锁（Monitor 指针） |
| GC 标记 | GC 过程中用于标记，或存放对象被复制后的转发指针 |

![Mark Word 锁状态布局：无锁 / 偏向锁 / 轻量级锁 / 重量级锁 / GC 标记](assets/jvm-obj-hdr-02-markword.drawio.svg)

两个值得注意的细节：

哈希码与偏向锁互斥：已经计算过 identity hashCode 的对象，Mark Word 里没位置再放线程 ID，所以不再能被偏向；已偏向的对象如果被调用 identity hashCode，会撤销偏向锁并膨胀。

偏向锁变化：偏向锁在 JDK 15 起默认关闭并废弃，较新的 JDK 里这部分布局和锁升级路径有差异，请以所用 JDK 的 OpenJDK 源码和 JOL 实测输出为准。

## 三、Klass Pointer（类型指针）

指向对象所属的类的元数据（元空间里的 Klass 结构），JVM 靠它知道"这个对象是什么类的实例"。

用途：instanceof、反射、方法分派（虚方法表）、GC 遍历对象字段等。

大小：
开启压缩类指针（-XX:+UseCompressedClassPointers，默认开启）：4 字节。
关闭：8 字节。

注意：不是所有 JVM 的对象访问都要经过它，具体取决于对象访问方式（句柄或直接指针），HotSpot 使用的是直接指针访问。

## 四、数组长度（仅数组对象）

数组对象的对象头里多 4 字节记录数组长度，因为 JVM 无法从类元数据里知道某个具体数组实例有多长。

普通对象没有这一项，因为大小可以从类元数据推算出来。

## 五、实例数据与对齐填充（对象头之外，一并说明）

实例数据：对象真正存储的字段内容，包括从父类继承的字段。字段的排列顺序受 JVM 的字段重排策略影响（默认策略大致是按"long/double → int → short/char → byte/boolean → 引用"排列，并让父类字段在前），目的是节省内存。

对齐填充：补足到 8 字节的整数倍，没有实际含义，只起占位作用。

## 六、对象大小怎么算

以 64 位 JVM、开启压缩指针为例：

| 对象 | 计算 | 大小 |
|------|------|------|
| new Object() | 8（Mark Word）+ 4（Klass）= 12，补齐到 16 | 16 字节 |
| 一个只有 int a 的对象 | 12 + 4 = 16 | 16 字节 |
| 有 long b 和 int a 的对象 | 12 + 4（int）+ 4（对齐后）+ 8（long）= 28，补齐到 32 | 约 24 或 32 字节（取决于字段排列的具体填充） |
| new int[0] | 12 + 4（长度）= 16 | 16 字节 |
| new int[3] | 16 + 12 = 28，补齐到 32 | 32 字节 |

![对象大小计算示例：Object 和 int 数组](assets/jvm-obj-hdr-03-size-calc.drawio.svg)

关闭压缩指针后，Klass 变成 8 字节，普通对象头为 16 字节，数组对象头为 20 字节，且引用字段也从 4 字节变成 8 字节，内存占用明显增大。

## 七、如何亲自查看

用 OpenJDK 的 JOL（Java Object Layout）工具：

xml
<dependency>
    <groupId>org.openjdk.jol</groupId>
    <artifactId>jol-core</artifactId>
    <version>0.17</version>   <!-- 版本请自行确认 -->
</dependency>

java
Object o = new Object();
System.out.println(ClassLayout.parseInstance(o).toPrintable());

输出会显示每个字段的偏移、大小、类型，以及 Mark Word 当前的值，对照上面的表格就能看出锁状态变化。比如对对象加 synchronized 前后，分别打印 Mark Word，能看到锁标志位从 01 变成 00 或 10。

## 八、Java 的新进展（了解即可）

Compact Object Headers（紧凑对象头）：OpenJDK 在持续推进把对象头从 12 字节压缩到 8 字节（把 Klass 指针合并进 Mark Word），以降低内存占用，相关实验特性在较新的 JDK 版本中出现，是否正式、默认情况如何，以你使用的 JDK 版本文档为准。

Project Valhalla（值类型）：目标是让某些类型没有对象头，像基本类型一样紧凑存储，目前仍在演进中。

## 九、一句话总结

HotSpot 的对象头包含 Mark Word（64 位下 8 字节，存哈希码、GC 分代年龄、锁状态等随运行时变化的信息，用低 2 位锁标志区分状态并复用其他位）和 Klass Pointer（指向类元数据，压缩后 4 字节），数组对象还多 4 字节的数组长度；加上后面的实例数据和 8 字节对齐填充，就是完整的对象布局，所以空的 new Object() 在默认配置下占 16 字节，具体布局可以用 JOL 查看，不同 JDK 版本（尤其是偏向锁相关）会有差异。
