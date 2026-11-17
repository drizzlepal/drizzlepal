# NIO 与 epoll 底层：Netty 的传输层

> 标签：Netty、epoll、NIO

线上有一类很诡异的故障：连接数不多、流量不高，某个 EventLoop 线程的 CPU 却稳稳顶在 100%，`jstack` 一看，线程卡在 `sun.nio.ch.EPollArrayWrapper.epollWait` 附近反复进出——不是在处理业务，是在空转。

这条线索往下挖，就挖到了 Netty 传输层最不该被当成黑盒的地方：**它跑在 `Selector` 上，而 `Selector` 在 Linux 上并不总是可靠**。这篇文章从 `Selector` 的对象关系讲到 epoll 的系统调用语义，再讲 Netty 为什么要自己写一段"发现空轮询就重建 Selector"的兜底代码，最后说清什么时候该把 `NioEventLoopGroup` 换成 `EpollEventLoopGroup`。

## 一、四个对象的关系先摆清

- **Channel**：一个打开的 fd 的抽象。`SocketChannel` 对应客户端连接，`ServerSocketChannel` 对应监听口。
- **Selector**：fd 的集合 + 就绪查询。Linux 上它最终落到 `epoll_create` + `epoll_ctl` + `epoll_wait`。
- **SelectionKey**：Channel 与 Selector 的注册关系的句柄，同时存着"我关心哪些事件"（`OP_READ` / `OP_WRITE` / `OP_ACCEPT`）和"哪些已经就绪"。
- **Buffer**：数据存放处。NIO 的 `ByteBuffer` 只有单指针，Netty 用 `ByteBuf` 拆成读指针和写指针，这个在第 05 篇展开。

关系是：Channel 注册到 Selector 得到一个 Key，Selector 被唤醒后返回就绪的 Key 集合，你从这个 Key 上取回 Channel 再读写。**NIO 的编程复杂度几乎全部来自这三个对象之间的状态同步**——Key 的兴趣集要改、Channel 要注销、半关闭要处理。Netty 把这些状态收进了 `AbstractNioChannel` 和 `NioEventLoop`，你只看到 handler。

![Selector、Channel、SelectionKey 与 Buffer 的注册关系](assets/netty-02-selector-model.svg)

## 二、select / poll / epoll 的差别不是"快慢"，是数据结构

| 机制 | 内核怎么知道"哪些 fd 就绪" | 每次调用的代价 | 上限 |
| --- | --- | --- | --- |
| `select` | 传一个 fd 位图，内核逐位扫描 | O(n) 扫描 + 每次拷贝位图 | `FD_SETSIZE`（默认 1024） |
| `poll` | 传 `pollfd` 数组 | O(n) 扫描 + 每次拷贝数组 | 无固定上限，但仍是 O(n) |
| `epoll` | 内核维护红黑树（关注集）+ 就绪链表 | `epoll_ctl` 增删 O(log n)，`epoll_wait` 只取就绪链表 | 受 fd 上限约束 |

**关键差别在"谁来记住关注集"**：select / poll 每次调用都要把整个集合从用户态拷进内核再扫一遍；epoll 把关注集存在内核里，`epoll_wait` 只返回真正就绪的那几个。连接数从 100 涨到 10 万，前两者的成本线性上升，epoll 基本不变。

还有一层常被忽略：`epoll_wait` 返回的 `events` 里带着就绪事件类型，你不用像 NIO 那样回头再 `readyOps()` 判断一轮。Netty 的 native epoll 传输就是靠这一点少掉一次系统调用的。

## 三、LT 与 ET：语义差别，不是性能开关

- **水平触发（LT，默认）**：只要 fd 还有数据没读完，`epoll_wait` 就会反复返回它。忘读一次，下一次还会提醒你。
- **边缘触发（ET）**：只在状态**变化**时通知一次。这次没读完，可能永远不再通知——必须循环读到 `EAGAIN` 为止。

ET 少了一部分重复通知，但把"必须读到空"的责任交给了调用方。写错的表现很隐蔽：偶尔丢一条消息，或者连接卡住直到对端再发数据。

JDK NIO 的 `Selector` 只暴露 LT 语义，你写 `while (channel.read(buf) > 0)` 是习惯而不是强制。Netty 的 `NioEventLoop` 顺着 NIO 也走 LT；而 native epoll 传输在注册时带了 `EPOLLET`，读循环会一直读到 `-1 / EAGAIN` 才停。**两者代码看着一样，语义不一样**，这也是切换传输后偶尔出现"读不完"类问题的根源。

## 四、JDK 的 epoll 空轮询，和 Netty 的兜底

JDK 上有一个长期存在的缺陷（JDK-6670302 及其后继）：`Selector.select()` 声称阻塞等待，却可能**立即返回 0**，也就是没有任何 fd 就绪但调用没阻塞。现象就是 `epollWait` → 返回 → 再 `epollWait` 的忙循环，CPU 打满、业务全停。

成因是内核返回的事件与 JDK 内部状态不同步（典型触发包括 fd 被意外关闭、`epoll` 的 `EPOLLHUP` 处理边界），JDK 至今没有稳定修掉。Netty 的做法很直接：**数空轮询次数，超过阈值就重建一个 `Selector`**。

```java
// NioEventLoop.select()：简化后的判定
long currentTimeNanos = System.nanoTime();
for (;;) {
    int selectedKeys = selector.select(timeoutMillis);
    selectCnt++;
    if (selectedKeys != 0 || oldWakenUp || wakenUp.get() || hasTasks() || hasScheduledTasks()) {
        break;                      // 有事件或有任务，正常退出
    }
    if (System.nanoTime() - currentTimeNanos >= timeoutMillis * 1_000_000L) {
        selectCnt = 1;              // 确实睡满了超时，不算空轮询
    }
    if (selectCnt >= SELECTOR_AUTO_REBUILD_THRESHOLD) {   // 默认 512 次
        rebuildSelector();          // 新建 Selector，迁移 Channel，关旧的
        break;
    }
}
```

三个细节值得记住：

1. 阈值默认 512 次，可用 `-Dio.netty.selectorAutoRebuildThreshold=0` 关掉（0 表示不重建）。**不要关**，这是唯一的兜底。
2. `rebuildSelector()` 不是重连，是把所有 `Channel` 从旧 Selector 注销、在新 Selector 上重新注册，并把 `SelectionKey` 的 attachment（就是 Netty 的 `NioChannel`）搬过去。迁移期间该 EventLoop 上的连接短暂不接收事件，但连接本身不断。
3. 重建只能救命，不能治病。如果日志里频繁看到 `Selector.select() returned prematurely ... times in a row`，先查有没有 fd 被在别处关闭——通常是业务代码里对 `Channel` 做了非预期的 close。

![空轮询判定与 Selector 重建路径](assets/netty-02-empty-poll.svg)

## 五、Native Transport：为什么值得开

切换很简单，加依赖、判断可用性、换 Group：

```xml
<dependency>
  <groupId>io.netty</groupId>
  <artifactId>netty-transport-native-epoll</artifactId>
  <classifier>linux-x86_64</classifier>
</dependency>
```

```java
EventLoopGroup group = Epoll.isAvailable()
        ? new EpollEventLoopGroup(workerThreads)
        : new NioEventLoopGroup(workerThreads);
```

换来的收益：

- **真正的 ET + 批量 IO**：一次系统调用处理多个就绪 fd，`EpollEventLoop` 内部按批次读，少了 NIO 那种"每个 key 调一次"的开销。
- **可用的 socket 选项更多**：`TCP_FASTOPEN`、`TCP_CORK`、`SO_REUSEPORT`、`TCP_USER_TIMEOUT` 这些 NIO 上拿不到。
- **避免 JDK 的一些实现限制**：比如 NIO 对 `SO_REUSEPORT` 支持的版本依赖。

代价与坑：

- 只支持 Linux（KQueue 对应 macOS/BSD，Windows 没有），容器里 `Epoll.isAvailable()` 可能因为 seccomp 或镜像基线而返回 false，所以要留回退分支。
- 它带 native 库，`classifier` 必须和架构匹配（`linux-aarch64` / `linux-x86_64`），打 fat jar 时容易漏。
- `io_uring` 传输还在 incubator（`netty-incubator-transport-native-io_uring`），高 IOPS 场景值得试，但生产上要接受它还不够稳定、文档少。

**判断标准**：连接数上千、或者对延迟分位数敏感，就值得开 epoll；单机几百连接的应用，开不开没有可感知差别，多一个 native 依赖只会多一处部署风险。

## 六、排查这一类问题的三个动作

1. `jstack <pid> | grep -A3 epollWait`：连续几次抓，如果同一 EventLoop 线程始终在 `epollWait` 且 CPU 高，怀疑空轮询。
2. 打开 Netty 的告警日志：`logging.level.io.netty=warn`，重建动作会打 `Selector.select() returned prematurely` 与 `Rebuilt Selector`。
3. 用 `Epoll.isAvailable()` 与 `-Dio.netty.transport.noNative=true` 做对照实验，确认问题是传输层还是业务层。

下一篇往上一层：`EventLoop` 到底在这根线程里跑了什么——`select` 与任务队列怎么轮转、`ioRatio` 是什么量纲、为什么"不要阻塞 EventLoop"不是一句口号而是一条架构约束。

---

_Netty 系列 02｜基于 Netty 4.1.x_
