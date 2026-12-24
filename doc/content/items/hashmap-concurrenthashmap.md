# 从 HashMap 到 ConcurrentHashMap：底层原理、线程安全演进与 JDK 7/8 差异

> 归档自 `drizzlepal-tech-blog` | 标签：Java、集合、HashMap、ConcurrentHashMap、并发

HashMap 和 ConcurrentHashMap 是 Java 集合框架里的核心组件，也是并发知识的综合应用：数组与链表、红黑树、哈希扰动、扩容、CAS、synchronized、分段锁……这篇文章沿着一条线讲下来：HashMap 的底层结构、put/get/扩容流程，以及为什么容量必须是 2 的幂；HashMap 的 null key 怎么处理，为什么 ConcurrentHashMap 不允许 null；ConcurrentHashMap 在 JDK 7（分段锁）和 JDK 8（CAS + synchronized）里的实现与差异；使用时容易踩的坑。

系列：Java 并发（JUC）系列 · 第 5 篇

版本说明：JDK 9 之后 ConcurrentHashMap 基本沿用 JDK 8 的整体设计，只有局部优化和 bug 修复，细节以所用版本源码为准。

## 一、HashMap 的底层结构（JDK 8）

数组 + 链表 + 红黑树：

```java
transient Node<K,V>[] table;   // 桶数组，长度始终是 2 的幂
transient int size;            // 元素个数
int threshold;                 // 扩容阈值 = 容量 × 负载因子
final float loadFactor;        // 负载因子，默认 0.75
```

数组的每个位置叫一个桶（bucket），存放 Node（hash、key、value、next）。哈希冲突时先用链表存放；链表长度达到 8 且数组长度不小于 64，链表转成红黑树；树节点数降到 6 左右，扩容拆分时退化回链表。数组长度不足 64 时，链表过长优先扩容而不是树化（冲突多往往只是因为容量太小）。

| 参数 | 值 | 原因 |
|------|-----|------|
| 默认容量 | 16 | 2 的幂，折中的初始大小 |
| 负载因子 | 0.75 | 空间与时间的折中：太大冲突多，太小浪费内存 |
| 树化阈值 | 8 | 基于泊松分布，链表长度达到 8 的概率极低（约千万分之一），说明哈希已很不均匀，树化兜底 |
| 退化阈值 | 6 | 与 8 之间留出缓冲，避免在边界反复树化和退化 |
| 最小树化容量 | 64 | 数组太小时，优先扩容更合理 |

![HashMap 数组 + 链表 + 红黑树结构](assets/hm-01-structure.drawio.svg)

## 二、定位桶：扰动函数与 (n-1) & hash

```java
static final int hash(Object key) {
    int h;
    return (key == null) ? 0 : (h = key.hashCode()) ^ (h >>> 16);
}

index = (n - 1) & hash;          // n 是数组长度
```

扰动函数：把 hashCode 的高 16 位异或到低 16 位，让高位也参与下标计算。因为数组不大时，只有低位会被用到，不扰动的话高位信息白白浪费，冲突会变多。

用位运算代替取模：当 n 是 2 的幂时，`(n-1) & hash` 等价于 `hash % n`，但速度更快。

![扰动函数与 (n-1) & hash 定位桶](assets/hm-02-hash-position.drawio.svg)

### 为什么容量必须是 2 的幂

传入 `new HashMap<>(n)` 时，容量会被调整为不小于 n 的最小 2 的幂（`tableSizeFor`）：

| 传入 | 实际容量 |
|------|----------|
| 10 | 16 |
| 16 | 16 |
| 17 | 32 |
| 100 | 128 |

三个原因：

- 用位运算代替取模，更快。
- 散列均匀、充分利用数组。2 的幂时 n-1 的低位全是 1，哈希的每个低位都参与运算。如果 n = 10，n-1 = 9（二进制 1001），中间两位永远是 0，下标只可能是 0、1、8、9，其余桶永远用不到，冲突剧增。
- 扩容时重新定位很高效（见下文：新位置只有「原位置」和「原位置 + 旧容量」两种）。

另外容量是懒初始化：构造方法只记录目标容量，真正创建数组在第一次 put 时。已知元素个数 N 时，初始容量可设为 `N / 0.75 + 1`，避免多次扩容。

## 三、put、get 与扩容

### put 流程

1. 数组为空 → `resize()` 初始化（默认容量 16）
2. 计算下标，桶为空 → 直接放入新节点
3. 桶不为空：
   - 首节点 key 相同（hash 相等且 `==`/`equals`）→ 记录下来，稍后覆盖 value
   - 是树节点 → 按红黑树插入
   - 是链表 → 遍历：存在则覆盖，不存在则【尾插】；插入后链表长度达到 8 → 尝试树化
4. `size++`，超过 `threshold` → `resize()`

JDK 7 是头插法，JDK 8 改成尾插法。判断 key 相等的方式是：先比 hash，再比 `==` 或 `equals`，所以作为 key 的类必须同时正确重写 `hashCode()` 和 `equals()`，并且最好是不可变对象。

### get 流程

计算 hash 和下标 → 首节点匹配直接返回 → 否则树按树查找（O(log n)），链表顺序遍历（O(n)）。

### 扩容 resize

触发条件：`size > threshold`。新容量是旧容量的 2 倍。

JDK 8 的巧妙之处：容量翻倍后，每个元素的新位置只有两种可能：原位置，或原位置 + 旧容量。判断方式是看 `hash & oldCap` 这一位是 0 还是 1：

- `hash & oldCap == 0` → 位置不变（低位链）
- `hash & oldCap != 0` → 新位置 = 原下标 + `oldCap`（高位链）

不用重新计算哈希，拆分链表时还能保持原有顺序。

![扩容时新位置映射：原位置 或 原位置 + 旧容量](assets/hm-03-resize-position.drawio.svg)

## 四、HashMap 的线程安全问题

HashMap 不是线程安全的：

- JDK 7：多线程扩容时，头插法会反转链表顺序，可能形成环形链表，导致 `get` 死循环、CPU 飙升。
- JDK 8：改成尾插法后不会再成环，但依然会丢数据：两个线程同时 put 到同一个空桶，后者覆盖前者；`size++` 也不是原子的；扩容期间读写也可能读到不一致的数据。

并发场景应使用 ConcurrentHashMap，不要用 Hashtable（整个方法加锁，性能差）。

## 五、null key 与 null value

HashMap：允许

```java
Map<String, Integer> hm = new HashMap<>();
hm.put(null, 1);          // null key：hash 固定为 0，存放在下标 0 的桶里，只能有一个
hm.put("a", null);        // null value 允许，可以有多个
```

一个坑：`get(key)` 返回 null 有两种可能：key 不存在，或者 value 本身就是 null。要区分需要用 `containsKey(key)`。

| Map | null key | null value |
|-----|----------|------------|
| HashMap、LinkedHashMap | 允许（1 个） | 允许 |
| TreeMap | 自然排序下不允许（需要比较） | 允许 |
| Hashtable | 不允许 | 不允许 |
| ConcurrentHashMap、ConcurrentSkipListMap | 不允许 | 不允许 |

### 为什么 ConcurrentHashMap 禁止 null

核心原因：并发下 `get()` 返回 null 的歧义无法消除。

在 HashMap 里歧义可以用 `containsKey` 再确认一次。并发环境下：

```java
if (map.containsKey(k)) {     // ① 返回 true
    // 此时别的线程把 k 删掉了
    return map.get(k);        // ② 返回 null：是 value 本来就是 null，还是已经被删了？无法判断
}
```

两次调用之间 map 可能已被其他线程修改，结果不可信。所以直接禁止，让 null 只表示「不存在」。这也让 `ConcurrentMap` 的原子方法语义清晰：`putIfAbsent` 返回 null 表示「之前没有映射」；`computeIfAbsent`、`compute` 里映射函数返回 null 表示「没有映射或删除」。

null key 被禁止属于同一套设计取向（并发容器统一拒绝 null，避免写出依赖 null 的容易出错的代码），加上实现里 `put`、`get` 入口会直接检查并调用 `key.hashCode()`，null 会抛 `NullPointerException`。

需要表达「空值」时，用 `Optional` 包装 value，或用哨兵对象；缓存场景可以缓存一个「查询过但不存在」的特殊空对象，顺便防缓存穿透。

## 六、JDK 7：Segment 分段锁

### 结构

```
ConcurrentHashMap
  └─ Segment[]（默认 16 个，创建后不可变）
        └─ Segment extends ReentrantLock
              └─ HashEntry[]（链表数组，相当于一个小 HashMap）
```

`concurrencyLevel`（默认 16）向上取 2 的幂作为 Segment 数量，创建后固定，不能扩容，所以并发度固定。定位要两次哈希：用哈希的高位找 Segment，再用低位找 Segment 内的桶。`HashEntry` 的 `value` 和 `next` 是 `volatile`，保证读不加锁也能看到最新值。

![ConcurrentHashMap JDK 7 Segment 分段锁结构](assets/hm-04-jdk7-segment.drawio.svg)

### put 与 get

- put：定位 Segment → `tryLock()`，失败 → 自旋重试（期间顺便预创建节点），仍失败则 `lock()` 阻塞。持锁后在桶里遍历：key 存在则覆盖，不存在则头插。元素数超过该 Segment 的阈值 → 只对这个 Segment 扩容 → `unlock`。
- get：不加锁，依靠 volatile 读到最新值（弱一致）。

### size() 的实现

1. 不加锁，累加每个 Segment 的 `count`，同时累加 `modCount`
2. 连续两次统计的 `modCount` 之和相同 → 认为期间没有修改，返回结果
3. 重试几次仍不稳定 → 给所有 Segment 加锁，再统计一次

### 局限

| 问题 | 说明 |
|------|------|
| 并发度受限 | 最大并发写线程数约等于 Segment 数，创建后无法调整 |
| 锁粒度偏粗 | 一个 Segment 里有很多桶，写同一 Segment 的不同桶也会互相阻塞 |
| 内存开销大 | 每个 Segment 是一个带 AQS 的 `ReentrantLock` 对象 |
| 查询慢 | 只有链表，长链表是 O(n) |

## 七、JDK 8：CAS + synchronized + 红黑树

### 结构

```
ConcurrentHashMap
  └─ Node<K,V>[] table（和 HashMap 一样的数组）
        ├─ 空桶
        ├─ Node → Node → ...（链表）
        └─ TreeBin → TreeNode（红黑树，TreeBin 是桶头，内部带读写锁）
```

![ConcurrentHashMap JDK 8 CAS + synchronized + 红黑树结构](assets/hm-05-jdk8-structure.drawio.svg)

特殊节点：

| 节点 | 作用 |
|------|------|
| TreeBin | 红黑树的桶头（hash 为 -2） |
| ForwardingNode | 扩容时放在旧数组桶里的「转发节点」（hash 为 -1），指向新数组 |
| ReservationNode | `computeIfAbsent`、`compute` 时的占位节点 |

hash 计算为 `spread(h) = (h ^ (h >>> 16)) & 0x7fffffff`，最高位置 0 保证 hash 非负，负数留给上面这些特殊节点做标记。

### put 流程（putVal）

```java
for (Node<K,V>[] tab = table;;) {
    if (tab == null || tab.length == 0)
        tab = initTable();                                    // ① 延迟初始化，CAS 保证只有一个线程初始化
    else if ((f = tabAt(tab, i = (n - 1) & hash)) == null) {  // ② 桶为空
        if (casTabAt(tab, i, null, new Node(hash, key, value)))
            break;                                            //    CAS 插入，成功即结束，【全程无锁】
    }
    else if ((fh = f.hash) == MOVED)
        tab = helpTransfer(tab, f);                           // ③ 正在扩容，当前线程帮忙迁移
    else {
        synchronized (f) {                                    // ④ 桶非空：锁住【桶头节点】
            if (tabAt(tab, i) == f) {                         //    双重检查桶头没变
                // 链表：遍历，存在则覆盖，不存在则尾插
                // 红黑树：按树方式插入
            }
        }
        // 链表长度达到 8 → treeifyBin（数组长度不足 64 时优先扩容）
    }
}
addCount(1L, binCount);                                       // ⑤ 更新计数，必要时触发扩容
```

要点：空桶用 CAS，不加锁；只有哈希冲突时才用 `synchronized`，且只锁一个桶的头节点。读取桶头用 `tabAt`（Unsafe 的 volatile 读），写入用 `casTabAt`、`setTabAt`。

### get 流程

完全不加锁：计算 hash，`tabAt` 读桶头，命中直接返回；桶头 hash 为负时，`ForwardingNode` 去新数组里查，`TreeBin` 走树查找；否则遍历链表。靠 volatile 的 `val` 和 `next` 保证可见性，`get` 不受扩容阻塞。

### 计数：借鉴 LongAdder

- `baseCount`（基础计数，CAS 更新）
- `CounterCell[]`（竞争激烈时，各线程累加到不同的格子，减少冲突）
- `size()` ≈ `baseCount` + 所有 `CounterCell` 的值之和

`size()` 在并发修改期间只是近似值；JDK 8 新增 `mappingCount()` 返回 `long`，大容量时更推荐。

![LongAdder 风格计数：baseCount 与 CounterCell 数组](assets/hm-07-counting.drawio.svg)

### 扩容：多线程协同迁移

1. 创建 2 倍大小的新数组 `nextTable`
2. 把旧数组按步长（`stride`，每个线程一次领一段桶，最小 16）划分，各线程 CAS 修改 `transferIndex` 领取任务，从高下标往低下标迁移
3. 迁移某个桶：`synchronized` 锁住桶头，拆成「低位链」和「高位链」，分别放进新数组的 `i` 和 `i + 旧容量`；旧位置放上 `ForwardingNode` 作为「已迁移」标记
4. 全部完成后 `table` 指向新数组，更新 `sizeCtl`

其他线程 `put` 时遇到 `ForwardingNode`，会调用 `helpTransfer` 加入迁移，这就是「多线程协同扩容」。`get` 遇到 `ForwardingNode` 去新数组查，读不受影响。

`sizeCtl` 在不同状态下含义不同：0 表示默认未初始化；正数表示下次扩容阈值（或初始容量）；-1 表示正在初始化；其他负数表示正在扩容，编码里包含参与扩容的线程数。

![JDK 8 扩容多线程协同迁移：ForwardingNode + stride 划分任务](assets/hm-06-resize-migrate.drawio.svg)

### 红黑树

链表长度 ≥ 8 且数组长度 ≥ 64 时树化；树桶用 `TreeBin` 包装，内部有读写锁：写加写锁，读在没有写者时无锁遍历。查询最坏复杂度从链表的 O(n) 降到 O(log n)，哈希冲突严重时更稳。

## 八、JDK 7 与 JDK 8 对比

| 对比项 | JDK 7 | JDK 8 |
|--------|-------|-------|
| 数据结构 | `Segment[]` + `HashEntry[]` + 链表 | `Node[]` + 链表 + 红黑树 |
| 锁机制 | `Segment`（继承 `ReentrantLock`） | CAS + `synchronized`（锁桶头节点） |
| 锁粒度 | 一个 `Segment`（含很多桶） | 一个桶 |
| 并发度 | 等于 `Segment` 数（默认 16，固定） | 等于桶数，随扩容增长 |
| 空桶写入 | 也要加锁 | CAS，无锁 |
| 链表插入 | 头插 | 尾插 |
| hash | 两次 | 一次 `spread` |
| 查询复杂度 | O(n) | 平均 O(1)，最坏 O(log n) |
| 计数 | 多次遍历，不稳定则全部加锁 | `baseCount` + `CounterCell[]` |
| 扩容 | 每个 `Segment` 独立扩容 | 多线程协同迁移 |
| `get` | 无锁 | 无锁 |
| `concurrencyLevel` | 决定 `Segment` 数量 | 只作为初始容量的参考，不再决定并发度 |
| 新增 API | 无 | `forEach`、`reduce`、`search`、`mappingCount`、`newKeySet` 等 |

### 为什么 JDK 8 用 synchronized 而不是 ReentrantLock

| 原因 | 说明 |
|------|------|
| 锁粒度已经很细 | 只锁一个桶头节点，竞争概率低，不需要 `ReentrantLock` 的高级功能 |
| synchronized 已被充分优化 | JDK 6 起有轻量级锁和自旋，低竞争下开销很小（见本系列第 3 篇） |
| 节省内存 | 若每个桶用一个 `ReentrantLock`，每个桶都要一个 AQS 对象；`synchronized` 直接复用对象头，没有额外对象 |
| 大部分路径是 CAS | 空桶、计数、初始化都用 CAS，真正用锁的路径很少 |

## 九、使用时的坑

| 坑 | 说明 | 对策 |
|----|------|------|
| 复合操作不是原子的 | `if (!map.containsKey(k)) map.put(k, v)` 有竞态 | 用 `putIfAbsent`、`computeIfAbsent`、`merge` |
| computeIfAbsent 里递归修改同一个 map | JDK 8 里可能死循环或死锁；JDK 9 起会检测并抛 `IllegalStateException`（Recursive update） | 映射函数里不要再操作同一个 map，也不要做耗时操作（会长时间锁住这个桶） |
| size() 不精确 | 并发修改期间是近似值 | 不要用它做精确的业务判断，大容量用 `mappingCount()` |
| 迭代器是弱一致的 | 不抛 `ConcurrentModificationException`，不保证看到最新修改 | 需要快照语义要自己拷贝 |
| 并发计数写法 | `get` 再 `put` 会丢更新 | `map.merge(key, 1, Integer::sum)` |
| key 的 hashCode、equals | 与 HashMap 同样要求 | 使用不可变对象作为 key |
| null | key 和 value 都不能为 null | `Optional` 或哨兵对象 |

### 并发计数的正确写法

（已在 JDK 21 下验证：8 线程各累加 10000 次，结果恰好 80000）

```java
ConcurrentHashMap<String, Integer> m = new ConcurrentHashMap<>();
// 多线程中：
m.merge("k", 1, Integer::sum);       // 原子的"不存在则放入 1，存在则累加"
```

高并发统计场景，如果只是累加计数，`ConcurrentHashMap<K, LongAdder>` 配合 `computeIfAbsent(k, x -> new LongAdder()).increment()` 往往更合适。

## 小结

- HashMap：数组 + 链表 + 红黑树；`(n-1) & hash` 定位，扰动函数让高位参与；容量是 2 的幂，既为位运算，也为散列均匀和扩容时「原位置或原位置加旧容量」；JDK 8 起尾插，不再成环，但依然线程不安全。
- HashMap 允许一个 null key（hash 为 0）和多个 null value；ConcurrentHashMap 全部禁止，因为并发下 `get` 返回 null 的歧义无法用 `containsKey` 消除。
- JDK 7 用 `Segment` 分段锁，并发度固定、锁粒度偏粗；JDK 8 用 CAS（空桶）+ `synchronized`（桶头节点）+ 红黑树，锁粒度缩小到单个桶，计数借鉴 `LongAdder`，扩容改为多线程协同迁移，读始终无锁。
- 使用时用 `putIfAbsent`、`computeIfAbsent`、`merge` 代替「先查后写」，`size()` 只是近似值，`computeIfAbsent` 的映射函数里不要再动这个 map。
