# ConcurrentHashMap 源码：CAS、桶锁与协助扩容

> 标签：JUC、ConcurrentHashMap、源码解析

JDK 7 的 `HashMap` 在并发扩容时会成环，这不是都市传说：`transfer` 用头插法搬节点，两个线程同时搬，链表完全可能自己指回自己。撞上时的现象是 CPU 打满、`top -H` 里几根线程都停在 `HashMap.resize` 上，而且不会自己恢复。这类事故的结论很简单：凡是要在多个线程之间共享的映射，都不该用 `HashMap`。

这篇拆 JDK 8 的 `ConcurrentHashMap`：为什么它不再用分段锁、`put` 的四个分支各在什么条件下发生、扩容怎么被多个线程一起做、`size()` 为什么不是个精确值。常量与字段名以 JDK 8 源码为准，JDK 17 的实现基本没动，差异单独标。

## 一、JDK 7 的分段锁，问题在哪

JDK 7 的做法是把一个 map 切成 `Segment[]`，默认 16 段（`DEFAULT_CONCURRENCY_LEVEL = 16`），每个 `Segment` 自己是一把 `ReentrantLock`，里面再放一个 `HashEntry[]`。写操作只锁所在段，不同段可以并行。

它解决的问题很清楚：并发度从 1 变成 16。代价也很清楚：

- **并发度在创建时就定死了。** 段数不随容量或核数变化，16 段在 64 核机器上就是 16 个串行点，谁也没法调。
- **内存放大。** 空 map 也要把 16 个 `Segment` 和它们的 `HashEntry[]` 建出来。
- **同一段内还是全串行。** 两个 key 哈希到同一段，写操作互斥，哪怕它们在两个完全不同的桶里。
- **`size()` 的成本很高。** 它先无锁累加各段计数，最多试两次；两次结果不一致就锁住所有段再数，等于一次全表停顿。

JDK 8 换掉的是"锁的粒度"，不是"锁"本身。

## 二、JDK 8 的结构：一个数组，每桶一把隐形锁

```java
transient volatile Node<K,V>[] table;         // 主表，惰性初始化
private transient volatile Node<K,V>[] nextTable;   // 扩容期间的新表
private transient volatile long baseCount;    // 计数基线
private transient volatile CounterCell[] counterCells;  // 计数分片
private transient volatile int sizeCtl;       // 初始化/扩容控制 + 阈值
private transient volatile int transferIndex; // 扩容任务领取游标
```

这里有个容易被忽略的语言层细节：`table` 声明成 `volatile`，但 Java 里"数组引用是 volatile"不等于"数组元素是 volatile"。直接写 `table[i]` 读到的是普通读，可能拿到过期引用；所以整个类里对槽位的访问都走 `tabAt` / `casTabAt` / `setTabAt` 这三个静态方法，内部是 `Unsafe.getObjectVolatile` / `compareAndSwapObject` / `putObjectVolatile`。自己写类似结构时漏了这层，症状是"偶尔读到一个已经被替换的节点"，非常难查。

`Node` 就是 `hash / key / val / next` 四件套，`val` 和 `next` 都是 `volatile`。三个特殊子类靠 `hash` 字段区分：`ForwardingNode`（`MOVED = -1`）、`TreeBin`（`TREEBIN = -2`）、`ReservationNode`（`RESERVED = -3`）。正常节点的 `hash` 一定是非负数，因为 `spread` 里做了掩码：

```java
static final int spread(int h) {
    return (h ^ (h >>> 16)) & HASH_BITS;   // HASH_BITS = 0x7fffffff
}
```

高 16 位异或下来参与寻址，是这个表在容量只有 16 时不至于被低位的规律拖死的唯一手段；`& HASH_BITS` 把符号位清掉，保证正常节点 `hash >= 0`，负值全部预留给控制节点。

那几个阈值必须记准，因为后面每一步分支都靠它们：

| 常量 | 值 | 作用 |
| --- | --- | --- |
| `DEFAULT_CAPACITY` | 16 | 首次初始化容量 |
| `MAXIMUM_CAPACITY` | 1 << 30 | 上限 |
| `TREEIFY_THRESHOLD` | 8 | 桶内链表长度到 8 尝试树化 |
| `UNTREEIFY_THRESHOLD` | 6 | **仅在扩容拆分时**用来决定退化 |
| `MIN_TREEIFY_CAPACITY` | 64 | 表长不到 64 时，宁可扩容也不树化 |
| `MIN_TRANSFER_STRIDE` | 16 | 扩容时每个线程最少领 16 个桶 |
| `RESIZE_STAMP_BITS` | 16 | 高 16 位放扩容标记，低 16 位放参与线程数 |

`sizeCtl` 一个字段承担四种含义，源码注释写得很清楚：负数时表示正在初始化（`-1`）或正在扩容（`-(1 + 参与扩容的线程数)`）；表还没建时它存的是初始容量；初始化完成后它存的是下一次扩容的阈值（`n - n/4`）。

## 三、put：四条分支，只有一条加锁

```java
final V putVal(K key, V value, boolean onlyIfAbsent) {
    if (key == null || value == null) throw new NullPointerException();
    int hash = spread(key.hashCode());
    int binCount = 0;
    for (Node<K,V>[] tab = table;;) {
        Node<K,V> f; int n, i, fh;
        if (tab == null || (n = tab.length) == 0)
            tab = initTable();                                   // ① 建表
        else if ((f = tabAt(tab, i = (n - 1) & hash)) == null) {
            if (casTabAt(tab, i, null, new Node<K,V>(hash, key, value, null)))
                break;                                           // ② 空桶，一次 CAS
        }
        else if ((fh = f.hash) == MOVED)
            tab = helpTransfer(tab, f);                          // ③ 正在扩容，去帮忙
        else {
            V oldVal = null;
            synchronized (f) {                                   // ④ 锁住桶的头节点
                ...
            }
        }
    }
    ...
}
```

① **建表**：`initTable` 用 `sizeCtl` 当自旋锁，CAS 到 `-1` 的那个线程负责 `new Node[n]`，建完把 `sizeCtl` 置为 `n - (n >>> 2)`（即 0.75n）。没抢到的线程不阻塞，`Thread.yield()` 后重试——建表是微秒级的事，为它挂起线程不划算。

```java
private final Node<K,V>[] initTable() {
    Node<K,V>[] tab; int sc;
    while ((tab = table) == null || tab.length == 0) {
        if ((sc = sizeCtl) < 0)
            Thread.yield();
        else if (U.compareAndSwapInt(this, SIZECTL, sc, -1)) {
            try {
                if ((tab = table) == null || tab.length == 0) {
                    int n = (sc > 0) ? sc : DEFAULT_CAPACITY;
                    Node<K,V>[] nt = (Node<K,V>[])new Node<?,?>[n];
                    table = tab = nt;
                    sc = n - (n >>> 2);
                }
            } finally {
                sizeCtl = sc;
            }
            break;
        }
    }
    return tab;
}
```

② **空桶**：`casTabAt` 把新节点 CAS 进去，成功即完成。这是整条路径里最便宜的一条，也是"并发写不同桶完全不互斥"的落点。

③ **遇到 `ForwardingNode`**：说明这个桶已经迁走了，当前线程不写老表，转去 `helpTransfer` 参与扩容，然后回到循环开头用新表重试。

④ **桶非空**：`synchronized (f)` 锁住桶的头节点。这里的关键是"锁的是对象，不是区间"——锁粒度就是一个桶，而桶的头节点在扩容时会被替换成 `ForwardingNode`，所以老代码不会锁到一个已经失效的对象上。进锁之后再 `if (tabAt(tab, i) == f)` 复核一次，防止进锁前桶已经被替换。

`put` 和 `putIfAbsent` 共用 `putVal`，差别是第二个参数 `onlyIfAbsent`。找到相等的 key 之后：

```java
if (e.hash == hash && ((ek = e.key) == key || (ek != null && key.equals(ek)))) {
    oldVal = e.val;
    if (!onlyIfAbsent)
        e.val = value;
    break;
}
```

`e.val = value` 是一次普通写，但 `val` 是 `volatile`，所以这次替换对其他线程立即可见。这条细节说明 CHM 的写不是"纯无锁"：空桶走 CAS，非空桶走锁，值更新靠 volatile 的可见性收尾。

链表分支里 `binCount >= TREEIFY_THRESHOLD`（8）就调 `treeifyBin`。这里有个特别容易记错的地方：

```java
private final void treeifyBin(Node<K,V>[] tab, int index) {
    Node<K,V> b; int n, sc;
    if (tab != null) {
        if ((n = tab.length) < MIN_TREEIFY_CAPACITY)
            tryPresize(n << 1);        // 表太小，扩容优先
        else if ((b = tabAt(tab, index)) != null && b.hash >= 0) {
            synchronized (b) { ... 真正的树化 ... }
        }
    }
}
```

桶里到 8 个不一定要树化。表长不到 64 时，扩容比树化更划算——扩容之后这些 key 大概率会散到两个桶里。

8 和 6 也不是随手定的。理想哈希下桶内节点数近似泊松分布，一个桶里挤到 8 个的概率已经低到百万分之一的量级；真到了 8，通常说明 key 的 `hashCode` 分布有问题（或者有人故意构造碰撞），这时候 O(log n) 的树比 O(n) 的链表值。退化阈值取 6 是留出滞回区间：如果也是 8，那么在 8 附近反复增删就会反复树化/退化，每次都是一次结构性重建。

我拿一个 `hashCode()` 恒返回 42 的 key 试了一下（JDK 17，反射读 `table`）：

```text
默认构造，逐条插 9 个撞桶 key:
  put 第 8 个: table.length=16,  bin=Node
  put 第 9 个: table.length=128, bin=Node     ← 触发的是扩容，不是树化
new ConcurrentHashMap<>(64)，同样插 9 个:
  put 第 9 个: table.length=128, bin=TreeBin  ← 表已够大，这才树化
```

顺带两个数：默认构造插到第 9 个时表长直接到 128，因为 `tryPresize` 里是个 `while` 循环，会一直扩到 `sizeCtl >= 目标容量` 才停，所以这一次 `put` 把表从 16 推到了 128；`new ConcurrentHashMap<>(64)` 拿到的表长也是 128，因为构造器算的是 `tableSizeFor(64 + 32 + 1)`。这两个数跟"传多少就是多少"的直觉差得有点远。

`UNTREEIFY_THRESHOLD = 6` 的用法更容易记错。它只在扩容拆分时生效：

```java
ln = (lc <= UNTREEIFY_THRESHOLD) ? untreeify(lo) : (hc != 0) ? new TreeBin<K,V>(lo) : t;
```

删除路径不看计数，看树形——`removeTreeNode` 里判的是 `root == null || root.right == null || root.left == null || root.left.left == null` 才退化。我实测同一个桶从 9 个删到 6、5、4 个时仍然是 `TreeBin`，删到 3 个才变回 `Node`。所以"降到 6 就退化成链表"这句话，只在扩容那一刻成立。

![put 的四个分支：谁 CAS、谁加锁、谁去帮忙](assets/juc-11-put-flow.svg)

## 四、get：不加锁，遇到 MOVED 就换表

```java
public V get(Object key) {
    Node<K,V>[] tab; Node<K,V> e, p; int n, eh; K ek;
    int h = spread(key.hashCode());
    if ((tab = table) != null && (n = tab.length) > 0 &&
        (e = tabAt(tab, (n - 1) & h)) != null) {
        if ((eh = e.hash) == h) {
            if ((ek = e.key) == key || (ek != null && key.equals(ek)))
                return e.val;
        }
        else if (eh < 0)
            return (p = e.find(h, key)) != null ? p.val : null;
        while ((e = e.next) != null) {
            if (e.hash == h &&
                ((ek = e.key) == key || (ek != null && key.equals(ek))))
                return e.val;
        }
    }
    return null;
}
```

整段没有锁。`tabAt` 是 `Unsafe.getObjectVolatile`，保证读到的是这个槽位最新的引用——这是整个读路径唯一的同步原语。之后是普通的链表扫描：先比 `hash`（整数比较，最便宜），再 `==` 比引用，最后才是 `equals`。

`eh < 0` 那一行是多态分派的关键：正常桶的 `hash` 一定 `>= 0`，负数意味着桶头是控制节点。`ForwardingNode.find` 会去 `nextTable` 里按新表的下标找，`TreeBin.find` 走红黑树。**所以扩容期间 `get` 不用等，最多多跳一次表。** 这也是为什么 `transfer` 要一桶一桶发 `fwd`，而不是整表切换——逐桶交权才能让读路径始终有一个合法的落点。

`remove` 走的是 `replaceNode(key, null, null)`，结构上和 `putVal` 的第四分支一样：锁住桶头，找到节点，链表就改 `pred.next`，树节点走 `removeTreeNode`。删完如果树太浅会退化成链表（见第三节的实测）。

## 五、transfer：扩容是大家一起做的

扩容是整个类里最绕的一段，但它要解决的问题很朴素：把 n 个桶的 rehash 摊给多个线程，且不能停写。

入口 `transfer(tab, nextTab)` 先算步长：

```java
if ((stride = (NCPU > 1) ? (n >>> 3) / NCPU : n) < MIN_TRANSFER_STRIDE)
    stride = MIN_TRANSFER_STRIDE;
```

表长的八分之一按核数均分，最少 16 个桶一组。然后每个线程靠 CAS `transferIndex` 领一段区间（`nextIndex - stride` 到 `nextIndex - 1`），领完就干，干完再领，直到 `transferIndex <= 0`。

为什么容量是翻倍，不是 1.5 倍？因为下标算的是 `(n - 1) & hash`，容量翻倍之后每个节点的新下标只有两种可能：留在 `i`，或者去 `i + n`。判断依据就是 hash 里多出来的那一位（`(ph & n) == 0`），不用重算 hash，也不用比较 key。1.5 倍做不到这一点，得把整个表重新散列一遍，那就不可能拆成"每人领一段"了。

迁移一个桶时按桶内结构分三种处理：

- **空桶**：直接 `casTabAt(tab, i, null, fwd)`，连复制都不需要，一个 `ForwardingNode` 就够。
- **链表**：用 `(ph & n) == 0` 判断留低位还是去高位（新表下标 `i` 或 `i + n`），并且有一段 `lastRun` 优化——先扫一遍找出最后一段"去向一致"的连续节点，那段直接复用引用挂到新链表上，不逐个 `new`。省的是对象分配，不是逻辑。
- **`TreeBin`**：拆成 lo/hi 两条链，各自按 `lc/hc <= UNTREEIFY_THRESHOLD` 决定要不要重新树化。

迁移时往老表写 `fwd` 用的是 `setTabAt`（普通 volatile 写），不是 `casTabAt`。理由是这一段在 `synchronized (f)` 里，桶头已经被当前线程独占，别人改不了这个槽位；用 CAS 只是多一次可能失败的重试。反过来说，空桶那条路径必须用 `casTabAt`——那里没有锁，只能靠 CAS 抢。

迁移完把老表的这个位置设成 `fwd`。此后所有读到这个桶的线程——`get`、`put`、`remove`——看到 `hash == MOVED` 就去 `nextTable` 找，不需要等扩容结束。**这就是"扩容期间仍可读写"的全部秘密：一个桶一个桶地交权，而不是整表切换。**

收尾靠 `sizeCtl` 的计数。每个线程干完活 `CAS(sizeCtl, sc, sc - 1)`，如果减完发现 `sc - 2` 就等于标记位本身（说明自己是最后一个），就把 `finishing` 置 true，回头把 n 个桶再扫一遍确认都是 `fwd`，然后：

```java
nextTable = null;
table = nextTab;
sizeCtl = (n << 1) - (n >>> 1);      // 1.5n = 0.75 × 新容量
```

`helpTransfer` 里有两个拒绝条件值得知道：`sc == rs + MAX_RESIZERS`（参与线程到上限 65535）和 `sc == rs + 1`（只剩发起者在收尾），以及 `transferIndex <= 0`（没活可领）。三个条件任意一个成立就退出，不去抢 CAS。

对写者来说，扩容期的代价是可见的：`put` 命中 `MOVED` 就先 `helpTransfer`，干完一段迁移再回头写——写入延迟会在这个窗口里抬起来，而不是平滑过渡。这也是为什么"预分配容量"比"让它自己扩"更稳：一次扩容的开销被摊给了当时正在写的所有线程。

![transfer：领区间、发 fwd、最后一个线程提交](assets/juc-11-transfer.svg)

## 六、size()：baseCount 加一堆 Cell

JDK 8 的计数抄的是 `LongAdder` 那套（`Striped64` 的简化版，自己实现，没继承）：

```java
private final void addCount(long x, int check) {
    CounterCell[] as; long b, s;
    if ((as = counterCells) != null ||
        !U.compareAndSwapLong(this, BASECOUNT, b = baseCount, s = b + x)) {
        CounterCell a; long v; int m;
        boolean uncontended = true;
        if (as == null || (m = as.length - 1) < 0 ||
            (a = as[ThreadLocalRandom.getProbe() & m]) == null ||
            !(uncontended = U.compareAndSwapLong(a, CELLVALUE, v = a.value, v + x))) {
            fullAddCount(x, uncontended);
            return;
        }
        ...
    }
}
```

先 CAS `baseCount`，失败就落到 `counterCells` 的一个格子里，再失败进 `fullAddCount` 扩容。`CounterCell` 自己也带 `@sun.misc.Contended`（JDK 9+ 是 `jdk.internal.vm.annotation.Contended`），理由和 `LongAdder` 一样：几个格子落在同一缓存行上，分片就白做了。读取是 `sumCount()` 遍历累加：

```java
final long sumCount() {
    CounterCell[] as = counterCells; CounterCell a;
    long sum = baseCount;
    if (as != null)
        for (int i = 0; i < as.length; ++i)
            if ((a = as[i]) != null) sum += a.value;
    return sum;
}
```

所以 `size()` 是个估计值：遍历期间有线程在写，那个线程的增量就可能没被算进去。文档里那句"近似值"不是免责声明，是实情。要在监控上报数就用 `mappingCount()`（返回 `long`，不会在超过 `Integer.MAX_VALUE` 时截断成负数）；要判断空，`isEmpty()` 比 `size() == 0` 少一次类型转换，但同样是估计值——真要严格，只能靠外部同步。

## 七、为什么 key 和 value 都不能是 null

`putVal` 第一行就是 `if (key == null || value == null) throw new NullPointerException();`，`get` 里则直接 `key.hashCode()`。三个理由，从浅到深：

1. **`get` 的返回值会有二义性。** 如果允许存 `null`，`get(k)` 返回 `null` 到底是"没有这个 key"还是"这个 key 的值是 null"？`HashMap` 用 `containsKey` 补这一刀，但那个组合在并发下本来就不可靠——两步之间别人可能已经插进去了。
2. **`computeIfAbsent` 的语义会崩。** 它的返回值 `null` 表示"计算没产出值，不插入"，如果 `null` 本身是合法值，这条规则就说不通了。
3. **扩容和树化的比较全靠 `hash` 和 `equals`。** 少一层 null 判断，热路径上就少一次分支。

`ConcurrentSkipListMap`、`ConcurrentLinkedQueue`、`CopyOnWriteArrayList` 都是同一套规矩：`checkNotNull` 或第一行的显式判空，在入口处就把 `null` 拦掉。这不是洁癖，是并发容器统一放弃了"null 作为一种值"。

## 八、computeIfAbsent 的递归：JDK 8 会转死，JDK 9 起会抛

`computeIfAbsent` 在空桶上不是直接 `new Node`，而是先塞一个 `ReservationNode` 占位，再在它上面同步执行 mapping function：

```java
Node<K,V> r = new ReservationNode<K,V>();
synchronized (r) {
    if (casTabAt(tab, i, null, r)) {
        binCount = 1;
        Node<K,V> node = null;
        try {
            if ((val = mappingFunction.apply(key)) != null)
                node = new Node<K,V>(h, key, val, null);
        } finally {
            setTabAt(tab, i, node);
        }
    }
}
```

如果 mapping function 里又对**同一个桶**调了一次 `computeIfAbsent`（最简单的触发方式就是同一个 key），内层调用会看到 `ReservationNode`：`hash == RESERVED`（`-3`），既不 `>= 0` 也不是 `TreeBin`，于是 `binCount` 保持 0，内层调用自己的 `for` 循环重来一次，又看到同一个 `ReservationNode`，再重来。`synchronized` 是可重入的，所以不会卡在锁上——它是在这个 `for` 里**空转**，永不返回。

我在 8u462 上跑了一下，3 秒后抓栈：

```text
"main" prio=5 ... RUNNABLE
    at java.util.concurrent.ConcurrentHashMap.computeIfAbsent(ConcurrentHashMap.java:1718)
    at ChmRecursion.lambda$main$2(ChmRecursion.java:22)
    at java.util.concurrent.ConcurrentHashMap.computeIfAbsent(ConcurrentHashMap.java:1660)
    at ChmRecursion.main(ChmRecursion.java:22)
```

同一段代码在 17.0.16 和 21.0.9 上是：

```text
java.lang.IllegalStateException: Recursive update
```

JDK 9 之后加了 `ReservationNode` 检查，检测到递归直接抛。但要注意抛完之后 map 里什么都没有——`finally` 里的 `setTabAt(tab, i, node)` 把占位抹掉了，这次调用等于没发生。捕获这个异常然后重试，会一直失败。

还有一个不报错但更常见的问题：mapping function 里做了一件慢事（查库、走一次远程调用）。在链表桶里它是被 `synchronized (f)` 罩着的，同桶的所有写者一起排队；在空桶里是 `ReservationNode` 占位，同桶的写者拿不到锁，只能自旋重试。所以 `computeIfAbsent` 里的函数必须是纯内存、快返回的。要加载慢数据，用 `get` 判空 + 自己控制加载和回填，别把这个责任塞给 map。

## 九、实践：容量、遍历和本地缓存

**容量估算。** 构造器不是"传多少就是多少"：

```java
public ConcurrentHashMap(int initialCapacity) {
    if (initialCapacity < 0) throw new IllegalArgumentException();
    int cap = ((initialCapacity >= (MAXIMUM_CAPACITY >>> 1)) ?
               MAXIMUM_CAPACITY : tableSizeFor(initialCapacity + (initialCapacity >>> 1) + 1));
    this.sizeCtl = cap;
}
```

先按 1.5 倍放大，再向上取到 2 的幂。所以 `new ConcurrentHashMap<>(64)` 拿到 128 个桶，`new ConcurrentHashMap<>(100)` 拿到 256。要装 n 个元素且希望一次都不扩容，按 `n / 0.75` 给初值就够（因为阈值是 `0.75 × 表长`），不必再自己乘 1.5——乘过头只是多占内存。

**遍历是弱一致的。** `forEach`、`reduce`、`keySet().iterator()` 都走 `Traverser`，逐个桶往后扫。跨桶之间没有一致性快照：你扫到第 5 个桶时，第 20 个桶可能已经被别人改过。好处是遍历不会阻塞写、写也不会让遍历抛异常；代价是"遍历时看到的元素个数"和 `size()` 不是一回事，两者都不该当成精确值用。

**拿它做本地缓存有三个坑。** 一是没有淘汰策略——它只是个 map，塞进去的 key 会一直在，要做 LRU/LFU 得自己包一层或者直接上 Caffeine；二是 `computeIfAbsent` 里不能做慢加载（上一节说过，慢函数会把整个桶锁住）；三是不允许 `null` value，缓存"确认不存在"这件事得用哨兵对象，而哨兵对象又会让 `get` 的判空逻辑变复杂。监控上报数用 `mappingCount()`，它返回 `long`，不会在超过 `Integer.MAX_VALUE` 时截断成负数。

**`putIfAbsent` 和 `computeIfAbsent` 不是一回事。** 前者要求调用方先把 value 造出来再传进去，哪怕最后没插成功，那个对象也已经分配了；后者是"确认要插才调用函数"，在 value 构造代价高（比如要 new 一个 `LongAdder` 或者一个连接池对象）时差别很明显。`ConcurrentHashMap` 的类注释里举的例子就是这个：

```java
freqs.computeIfAbsent(k -> new LongAdder()).increment();
```

## 收束

JDK 8 的 `ConcurrentHashMap` 没有发明新算法，它做的是把锁的范围从"一段"缩到"一个桶的头节点"，再把扩容拆成可以多人认领的任务块，最后用一次性 CAS 处理空桶——三条路径各管一段，共同保证了"不同桶的写不互斥"。

三处值得单独确认的地方：`TREEIFY_THRESHOLD` 到 8 只是"尝试"，表长不到 64 时走的是扩容；`UNTREEIFY_THRESHOLD = 6` 只在扩容拆分时用，删除时按树形判断；`size()` 是估计值，要精确语义的地方别用它。

版本上，JDK 17 / 21 的实现结构和常量与 8 基本一致（`sizeCtl` 的四种含义、`MOVED`/`TREEBIN`/`RESERVED` 的编码都没动），主要差异在 `computeIfAbsent` 的递归检查，以及 `@Contended` 从 `sun.misc` 搬到了 `jdk.internal.vm.annotation`。真要读源码，8 和 17 可以对照着看，改动很小。

---

_JUC 系列 11｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
