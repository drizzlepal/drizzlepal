# 并发容器怎么选：写时复制、无锁队列与阻塞队列的边界

> 标签：JUC、并发容器、CopyOnWriteArrayList、BlockingQueue

监听器列表是这类容器最典型的用法：注册和注销一天几十次，事件触发时把几百个订阅者遍历一遍。用 `ArrayList` 加 `synchronized`，遍历时有人注册就 `ConcurrentModificationException`；换成 `CopyOnWriteArrayList` 问题没了，但如果只记住"并发就用 COW"，下一个场景就会踩坑——那东西每写一次复制整个数组。

这篇把常用的并发容器按"读多写少 / 读写均衡 / 排队等待"三类捋一遍，每个说清结构和代价，最后落到线程池上：队列有界无界，直接决定 `maximumPoolSize` 到底有没有用。

## 一、CopyOnWriteArrayList：读的免费来自写的昂贵

结构很简单，一个 `volatile` 数组加一把锁：

```java
private transient volatile Object[] array;
final transient ReentrantLock lock = new ReentrantLock();

public boolean add(E e) {
    final ReentrantLock lock = this.lock;
    lock.lock();
    try {
        Object[] elements = getArray();
        int len = elements.length;
        Object[] newElements = Arrays.copyOf(elements, len + 1);
        newElements[len] = e;
        setArray(newElements);       // 换引用，volatile 写
        return true;
    } finally {
        lock.unlock();
    }
}
```

写的路径是"复制 + 追加 + 原子换引用"，锁只用来保证同一时刻只有一个写者，读者完全不参与——`get(i)` 就是 `getArray()[i]`，一次 volatile 读加一次数组访问。

**迭代器拿的是构造那一刻的数组引用**，所以它天生免疫 `ConcurrentModificationException`，也天生看不到迭代开始之后的任何修改。这就是"弱一致"：

```text
初始 [a, b, c]，写线程在迭代途中 add 了 new-0..new-4 并 remove("b")：
迭代期间看到的: [a, b, c]
迭代结束后实际: [a, c, new-0, new-1, new-2, new-3, new-4]
```

注意 `b` 在被删掉之后迭代器还是给了它一次——快照里它还在。如果业务要求"遍历期间不能出现已删除的元素"，COW 帮不了你，它只保证不抛异常。

迭代器的 `remove()` 和 `set()` 都直接抛 `UnsupportedOperationException`。要改要删，只能回到 list 自己的方法上。

顺带一个容易误会的点：list 自己的 `set(int, E)` 同样是"复制整个数组再替换"，不是原地改。它只在元素真的变了的时候才复制（先比 `oldValue != element`），所以"读到的对象没变"的情况下是廉价的，但别指望它是 O(1) 写入。

代价是写：每次 `add` 都要复制整个数组，时间复杂度 O(n)，还要分配一块新内存。

本地单次实验（JDK 17，16 核 WSL），列表已有 10000 个元素：

| 操作 | CopyOnWriteArrayList | ArrayList |
| --- | --- | --- |
| 1000 次 `add` | 60.5 ms | 0.070 ms |
| 11000 次 `get` | 2.38 ms | 3.29 ms |

写差三个数量级，读基本同量级（COW 这次还略快一点，因为它读的是普通数组字段，`ArrayList.get` 多一层间接引用；这点差异不值得当结论，能说明的只有"读没有变慢"）。

所以它的适用面窄得很明确：**元素少、读远多于写、能接受迭代看到旧数据**。监听器、白名单、路由表、配置快照都属于这一类。用它做缓存或者在循环里 `add`，那是拿 O(n²) 换一个本来不该有的功能。

和 `Collections.synchronizedList` 的差别也值得说清：后者把每个方法都套上同一把锁，读也互斥，而且遍历仍然要调用方自己 `synchronized (list)` 包一层，否则照样抛 `ConcurrentModificationException`。COW 把这件事反过来了——遍历随便跑，写来付复制的账。选哪个不是"谁更先进"，而是"你更怕读被阻塞，还是更怕写变慢"。

写放大还有一笔账不体现在耗时上：每次 `add` 都分配一个新数组，老数组等读者全部走完才能被回收。写频率一高，年轻代里全是这种"刚分配就死"的大数组，GC 次数跟着涨；数组再大一点（几十万元素），还会直接进老年代，一次 `add` 触发一次 full GC 也不是没见过。这也是"元素要少"这条限制的真实原因——不是因为慢，是因为它会污染整个堆。

`CopyOnWriteArraySet` 就是把 `CopyOnWriteArrayList` 包了一层，`add` 走 `addIfAbsent`——仍然复制整个数组，只是复制前先扫一遍去重。集合大时这个 O(n) 扫描加上 O(n) 复制，比 list 更贵。

![写时复制：写者复制整份数组，读者继续用旧引用](assets/juc-12-cow.svg)

## 二、ConcurrentLinkedQueue：无锁、不阻塞、size 很贵

它是 Michael-Scott 队列的 Java 实现：单向链表，`head` 和 `tail` 都是 `volatile`，且**都不指向 null，而是滞后于真实队尾**。

```java
public boolean offer(E e) {
    final Node<E> newNode = new Node<E>(e);
    for (Node<E> t = tail, p = t;;) {
        Node<E> q = p.next;
        if (q == null) {
            if (p.casNext(null, newNode)) {   // 线性化点
                if (p != t)                   // 跳两个节点才更新 tail
                    casTail(t, newNode);      // 失败也无所谓
                return true;
            }
        }
        else if (p == q)                      // 掉链了，回 head 重找
            p = (t != (t = tail)) ? t : head;
        else
            p = (p != t && t != (t = tail)) ? t : q;
    }
}
```

三个分支各对应一种并发状态：`q == null` 说明 `p` 真的是最后一个节点，CAS 它的 `next` 就是入队；`p == q` 说明自己站在一个已经被 `poll` 摘掉的节点上（`poll` 会把旧 head 的 `next` 指向自己，形成自环），只能回 `head` 重新出发；剩下一种就是"tail 落后了，往前走"。

`tail` 是故意落后一到两个节点的。每次入队都 CAS `tail` 会让所有写者抢同一个字段，滞后更新把这次 CAS 摊薄了——只有 `p != t`（跨了两个节点）才更新。代价是遍历时要顺着 `next` 多走一步。

使用上有两个坑：

- **`size()` 是 O(n) 遍历**，不是常数。它在源码里就是从头数到尾。判断空用 `isEmpty()`（只看 `first()` 是否为 null），限流用计数器，别用 `size()`。
- **`remove(Object)` 也是 O(n)**：它先把 `item` 置 null（`casItem(item, null)`），再尝试 `pred.casNext(p, next)` 摘链；摘链失败时节点还留在链上，只是成了空壳。这就是为什么 `size()` 和迭代器都要判 `p.item != null`。

它不阻塞：队列空时 `poll()` 返回 `null`。要做"有活就干、没活就等"，得用 `BlockingQueue`。

出队一侧对应的是 `poll`：

```java
public E poll() {
    restartFromHead:
    for (;;) {
        for (Node<E> h = head, p = h, q;;) {
            E item = p.item;
            if (item != null && p.casItem(item, null)) {   // 抢到"摘取权"
                if (p != h)                                 // 隔了一个节点才更新 head
                    updateHead(h, ((q = p.next) != null) ? q : p);
                return item;
            }
            else if ((q = p.next) == null) {
                updateHead(h, p);
                return null;
            }
            else if (p == q)
                continue restartFromHead;                   // 被别人摘走了，重来
        }
    }
}
```

"删除"分两步：先 `casItem(item, null)` 把值摘掉（谁 CAS 成功谁拿到元素），再让 `head` 往前挪。两步之间这个节点还在链上，只是 `item` 是 null——这就是为什么 `size()` 和迭代器都要跳过 `item == null` 的节点。`updateHead` 里会把旧 head 的 `next` 指向它自己（`h.lazySetNext(h)`），形成自环，别的线程踩到这个自环就知道"我站在一个已经失效的节点上"，回到 `head` 重新开始。

迭代器弱一致，而且它内部的 `nextNode` 也要处理"节点被摘掉之后 `next` 变成自环"的情况——`succ(p)` 里判 `p == p.next` 就回 `head` 重找。这段代码读起来绕，但它换来的是：遍历不阻塞任何写者，写者也不影响遍历（除了看到/看不到某个元素）。

`tail` 滞后还有一个副作用：`tail` 不保证指向最后一个节点，所以任何"从 tail 往回找"的算法都不成立——入队、出队、遍历，全都只能顺着 `next` 往前走。

**为什么没有 `ConcurrentLinkedList`？** 因为链表结构做不出 O(1) 的 `size()`——长度要数。JDK 里凡是"能在并发下拿到近似常数长度"的容器，要么像 `ConcurrentHashMap` 那样额外维护计数（`baseCount` + `Cell`），要么像 `CopyOnWriteArrayList` 那样直接读数组长度。链表容器（CLQ、CSLM）全都放弃了这件事。

## 三、ConcurrentSkipListMap：并发场景下的 TreeMap

`TreeMap` 没法并发用，红黑树的旋转会打乱并发读的路径。跳表的结构天生适合无锁读：每层都是有序链表，上层是下层的抽样索引，查找从最高层往右下走。

层高是随机的，插入时从 `ThreadLocalRandom.nextSecondarySeed()` 取数：

```java
int rnd = ThreadLocalRandom.nextSecondarySeed();
if ((rnd & 0x80000001) == 0) {       // 一半的概率建索引
    int level = 1;
    while (((rnd >>>= 1) & 1) != 0)
        ++level;
    ...
}
```

也就是：一半的节点只有第 0 层（纯链表），剩下一半里再一半有一层索引，依此类推。**层数不是预分配的，是按需一层一层长**——想加一层，先建一个新 `HeadIndex`，再 CAS 换掉 `head`。所以插入的期望成本是 O(log n)，写操作只 CAS 一两个引用，不像红黑树那样需要重排。

它补的是 `ConcurrentHashMap` 做不到的两件事：**有序遍历**和**范围查询**（`subMap`、`headMap`、`ceilingKey`、`floorEntry`）。做"按时间区间查"、"取下一个更大的 key"这类活，CHM 只能全表扫。

代价也要认：

- 每个节点平均带 2 个索引指针（几何分布期望），内存比 CHM 大不少。
- `size()` 同样是遍历计数，不是常数。
- 迭代器弱一致，而且**降序遍历（`descendingIterator`）每次 `next` 都重新 `findNear`**，比升序贵得多——升序是顺着 `next` 走，降序是每次从头找。
- 没有 `null` key，比较依赖 `Comparable` 或传入的 `Comparator`，`compareTo` 写错了整棵树就乱了。

`firstKey()` 便宜（`head` 的下一节点就是最小 key），`lastKey()` 要顺着第 0 层走到尾，是 O(n)。做"取最早一条"这种操作，方向选错了差一个数量级。

还有一点不适合写在复杂度里：跳表每次比较都要跳指针，而指针的落点是散在堆上的，缓存命中率比数组结构（`HashMap` 的桶数组）差。同样是 O(log n)，元素量大、访问随机的时候它通常比 `ConcurrentHashMap` 慢——所以别因为它"有序"就拿来替代 CHM，只有真的需要范围查询和排序遍历时才值得。

`ConcurrentSkipListSet` 是它的 keyset 包装，同理。

## 四、BlockingQueue：六个实现的差别在哪

阻塞队列的语义都是"空则等、满则等"，差别在锁的模型和容量策略：

| 实现 | 结构 | 锁 | 容量 | 典型用途 |
| --- | --- | --- | --- | --- |
| `ArrayBlockingQueue` | 环形数组 | 一把 `ReentrantLock` + `notEmpty`/`notFull` 两个条件 | 必须指定 | 有界线程池、明确背压 |
| `LinkedBlockingQueue` | 单向链表 | `takeLock`/`putLock` 两把锁 | 默认 `Integer.MAX_VALUE` | 生产者消费者；默认配置要小心 |
| `LinkedBlockingDeque` | 双向链表 | 一把锁 + 两个条件 | 默认 `Integer.MAX_VALUE` | 工作窃取、双端调度 |
| `SynchronousQueue` | 无存储 | 栈（非公平）/ 队列（公平） | 0 | `CachedThreadPool`：直接交接 |
| `LinkedTransferQueue` | 双向链表 | 无锁（CAS + 自旋） | 无界 | 需要 `tryTransfer` 精确交接 |
| `PriorityBlockingQueue` | 二叉堆数组 | 一把锁 + `allocationSpinLock` | 无界 | 按优先级取任务 |
| `DelayQueue` | `PriorityQueue` + `leader` | 一把锁 + `available` 条件 | 无界 | 定时任务、重试退避 |

几个容易忽略的实现细节：

- `ArrayBlockingQueue` 只有一把锁，读写互斥。这是它比 `LinkedBlockingQueue` 慢的原因，也是它简单可靠的原因——`LinkedBlockingQueue` 的两把锁让生产和消费可以真正并行，但 `count` 得用 `AtomicInteger`，还要处理"级联唤醒"（`notEmpty.signal()` 只在队列从空变非空时发一次）。
- `SynchronousQueue` 没有容量，`put` 必须等到有人 `take`。默认非公平，用 `TransferStack`（LIFO）；传 `fair = true` 才换成 `TransferQueue`（FIFO）。LIFO 在吞吐上更好，但会让先到的生产者饿着。
- `PriorityBlockingQueue` 是**无界**的，`put` 永远不会阻塞，所以它没有"满"的概念。扩容时它先 `lock.unlock()`，用 `allocationSpinLock` 自旋抢分配权，`System.arraycopy` 完再 `lock.lock()` 回来——为了不在扩数组的时候持着主锁。容量小于 64 时按 `2n + 2` 涨，之后按 1.5 倍涨。
- `DelayQueue` 只让一个 `leader` 线程在 `available.awaitNanos(delay)` 上等最近的到期时间，其它消费者无限期等；`leader` 在 `finally` 里清掉，取走元素后再 `signal` 叫下一个顶上。这是为了避免所有等待者同时醒来抢同一把锁（惊群）。

`LinkedTransferQueue` 值得单独说一句：它把"数据节点"和"请求节点"放在同一个队列里，`transfer` 是"必须有人接才返回"，`tryTransfer` 是"有人在等就交接，没人等立刻返回 false"，`offer` 是"扔进去就走"。`SynchronousQueue` 只能做前两种语义里的"必须配对"，`LinkedTransferQueue` 三种都能做。代价是实现极难读，源码里的自旋常量（`FRONT_SPINS = 1 << 7`、`SWEEP_THRESHOLD = 32`）都是调出来的经验值。

`ArrayBlockingQueue` 和 `SynchronousQueue` 都带公平参数（`new ArrayBlockingQueue<>(n, true)`、`new SynchronousQueue<>(true)`），含义不一样：前者是公平锁，让等待最久的线程先拿到元素，代价是每次唤醒都要维护顺序、吞吐掉一截，非公平锁则允许插队、可能饿着某个消费者；后者是把默认的 LIFO 栈换成 FIFO 队列。`ArrayBlockingQueue` 也是唯一"容量固定、绝不扩容"的实现——数组定长，这正是"有界"的定义。`LinkedBlockingQueue` 反过来，链表可以一直长，所以它的"有界"完全靠构造时传的那个 `capacity`。

批量取用 `drainTo(collection, maxElements)`，它一次把队列里现有的元素搬走，只加一次锁（对 `ArrayBlockingQueue` 是那把唯一的锁，对 `LinkedBlockingQueue` 是 `takeLock`）。循环 `poll()` 的写法在元素多时会反复进出锁，差得很明显。消费者是"攒批处理"的场景（批量写库、批量发消息），优先用 `drainTo`。

![并发容器的三条路：快照、无锁、阻塞](assets/juc-12-queues.svg)

## 五、队列有界无界，决定线程池的行为

`ThreadPoolExecutor` 的调度顺序是固定的：**核心线程 → 队列 → 非核心线程 → 拒绝策略**。注意队列排在"扩线程"前面，所以队列的容量直接决定 `maximumPoolSize` 有没有机会生效。

为什么不让它"先扩线程、再排队"？因为创建线程要分配栈（默认 1MB 虚拟内存）、要进内核登记，代价远高于把任务塞进队列；而且请求量抖动时，"先扩线程"会让线程数跟着抖，抖上去的线程还要等 `keepAlive` 才回收。JDK 的选择是"宁可排队，也不轻易加线程"，代价就是无界队列下 `maximumPoolSize` 形同虚设。

`Executors` 的几个工厂方法正好踩在这个点上：

```java
newFixedThreadPool(n)   → core = max = n, new LinkedBlockingQueue<>()      // 无界
newSingleThreadExecutor → core = max = 1, new LinkedBlockingQueue<>()      // 无界
newCachedThreadPool()   → core = 0, max = MAX_VALUE, new SynchronousQueue<>()
newScheduledThreadPool  → DelayedWorkQueue（无界）
```

`newFixedThreadPool` 里 `core == max`，本来也用不上扩容；但配上无界队列，任务堆积只会变成内存增长，直到 OOM。`newCachedThreadPool` 的 `max` 是 `Integer.MAX_VALUE`，任务一多线程数就跟着涨，没有上限。`newScheduledThreadPool` 用的是 `DelayedWorkQueue`（无界，内部是堆，初始 16，按 1.5 倍涨），所以定时任务堆到几百万个也是同样的结局；另外 `scheduleAtFixedRate` 的任务如果抛了异常，后续周期执行会被静默取消——这个坑和队列无关，但经常一起出现。

跑了个小实验（核心 1、最大 4、队列容量不同，提交 10 个各睡 300ms 的任务）：

```text
LinkedBlockingQueue()默认      提交=10 拒绝=0 池内线程=1 队列积压=9
LinkedBlockingQueue(2)        提交=6  拒绝=4 池内线程=4 队列积压=2
ArrayBlockingQueue(2)         提交=6  拒绝=4 池内线程=4 队列积压=2
SynchronousQueue              提交=4  拒绝=6 池内线程=4 队列积压=0
```

第一行是重点：**`maximumPoolSize = 4` 完全没生效，线程数一直是 1**。因为队列永远不满，`execute` 永远走不到"创建非核心线程"那一步。这也是为什么生产上应该自己 `new ThreadPoolExecutor` 而不是用工厂方法——队列要显式给容量，拒绝策略要显式选（`CallerRunsPolicy` 至少能把压力反弹回去，让调用方变慢）。

拒绝策略也不是随便挑一个。同样核心 1、最大 2、`ArrayBlockingQueue(4)`，提交 20 个各睡 100ms 的任务：

| 策略 | 提交阶段耗时 | 拒绝数 |
| --- | --- | --- |
| `AbortPolicy` | 18 ms | 14 |
| `CallerRunsPolicy` | 501 ms | 0 |
| `DiscardPolicy` | 0 ms | 0 |

`AbortPolicy` 抛 `RejectedExecutionException`，提交方立刻知道；`CallerRunsPolicy` 把任务拿回提交线程执行，于是提交阶段被拖到 501ms——这就是背压，代价是会占住调用方（如果调用方是 HTTP 工作线程，等于把一个请求线程钉在这上面）。`DiscardPolicy` 最危险：提交方毫无察觉，监控上一切正常，只是任务消失了。要在 `Discard` 语义下工作，至少自己实现一个带计数的策略，让"丢了多少"变成指标。

有界队列也不是越界越安全。容量给 10000、消费者慢一半，队列会稳定在 10000 附近，延迟从"拒绝"变成"等十分钟"。判断依据是排队时间的分位数，不是队列长度本身：队列长度 100 而消费速率 10/s，那是 10 秒的等待，跟拒绝哪个更好，取决于这个任务能不能重试、上游超时是多少。

## 收束

选型可以压缩成三句话：

- **读多写极少、元素少、能忍旧数据** → `CopyOnWriteArrayList` / `CopyOnWriteArraySet`。
- **读写都多、不需要阻塞、不需要有序** → `ConcurrentHashMap` / `ConcurrentLinkedQueue`；需要有序或范围查询才上 `ConcurrentSkipListMap`。
- **需要"空则等、满则等"** → `BlockingQueue`，并且先想清楚容量和拒绝策略，再去挑具体实现。

三个容易忽略的点：COW 的迭代器看到的是快照，删掉的元素还会出现一次；`ConcurrentLinkedQueue.size()` 是 O(n)，不能当计数器用；线程池里队列排在扩容前面，无界队列会让 `maximumPoolSize` 静默失效。

还有一句不太好听的话：这些容器没有一个能同时做到读快、写快、长度精确、遍历强一致。每个都在某一条上做了让步，选型就是挑自己最能接受的那条。

---

_JUC 系列 12｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
