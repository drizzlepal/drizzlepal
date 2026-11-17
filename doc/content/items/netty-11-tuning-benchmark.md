# 性能调优与压测：先把口径定下来，再动线程数和分配器

> 标签：Netty、性能调优、压测

把 EventLoop 线程数从核数翻到四倍，QPS 没动，P99 反而抬了一点——如果遇到过这类结果，问题通常不在"参数还没调够"，而在两层：报告里的数字到底量的是哪件事，以及这次该动的是哪一层。

这一篇按这两层来。前半段讲口径（同一个 QPS 数字为什么不可比、分位数该怎么报），后半段按"线程 → 分配 → 写缓冲 → 内核"的顺序过一遍真正会动的参数，每个都给默认值、失效条件和判断依据。所有默认值来自 Netty 4.1.137 的源码，改版后要重新核对。

## 一、报告里的数是同一个东西吗

两种施压方式给出的不是同一类信息：

- **固定并发（闭环）**：压测客户端开 N 个线程，每个发一条、等响应、再发下一条。服务变慢时，单位时间发出的请求数自动变少——压力被服务自己的延迟"调小"了。
- **固定到达率（开环）**：按目标速率匀速发，不管上一条回没回。服务变慢时请求堆积、超时、报错，延迟真实暴露。

这就解释了为什么同一套代码，两次压测的"容量"能差出一截：闭环压测报出来的吞吐，只是那台客户端在那一刻能压出来的量，不是服务的能力上限。`wrk -R`、Gatling 的 `constantUsersPerSec`、JMeter 的 Constant Throughput Timer 都是为了让发送节奏不受响应时间影响。

闭环还有一个更隐蔽的偏差，叫 coordinated omission：一次慢请求会推迟后续请求的发出，于是那一段本该发生的慢请求根本没有被发出来，统计里只剩下"服务很快"的部分。长尾被系统性低估，而且低估得越多，报告看起来越漂亮。

![两种施压模型给出的不是同一类信息](assets/netty-11-benchmark-models.svg)

所以延迟要报分位数加直方图（HdrHistogram 或 `jdk.jfr` 的延迟分布），别报均值。一个只报均值的分布，长尾再长也能被写成一个漂亮的数字——而长尾里那批请求正是超时和重试的来源，重试又放大流量，最后雪崩的是整个下游。错误率单独列，并且区分超时、连接拒绝、业务错误：吞吐数字经常是靠"快速失败"堆出来的。

## 二、EventLoop 线程数：默认 CPU×2 在买什么

`MultithreadEventLoopGroup` 的默认线程数是 `max(1, io.netty.eventLoopThreads ?: availableProcessors() * 2)`，boss 一组通常给 1 根线程。

那个 ×2 不是"更多 CPU 处理更多连接"。EventLoop 线程大部分时间挂在 `epoll_wait` 上，多给一倍是让部分线程在处理事件时，仍有线程接住新就绪的 fd。它买的是抖动余量，不是并行度。

加线程换不来吞吐，原因有三条：

1. **一个 Channel 一生只绑一个 EventLoop。** `next()` 轮询选出来之后不再迁移，这条连接的读、解码、业务、写全在同一根线程上串行。线程数只决定"连接分摊到几根线程"，不改变单连接的顺序性。
2. **轮询分配对连接数均匀，对流量不均匀。** 几千个空闲长连接加十几个热点连接落在同一根线程上，这根线程就是瓶颈，加线程救不了。
3. **代价是线性叠加的。** 每根线程一个 Selector，`processSelectedKeys` 的批量更大；线程多了，`PoolThreadCache` 的内存、arena 的锁竞争、上下文切换跟着涨。

还有一件事容易被"线程数"这个说法带偏：业务线程往连接里写数据时，`ctx.write` 发现当前不在该 Channel 的 EventLoop 上，会把整个写操作包成一个 task 提交过去（`AbstractChannelHandlerContext.write` 里判 `executor.inEventLoop()`）。也就是说线程数增加的只是"有多少根线程可以各自独立地驱动自己那批连接"，跨线程的写最终还是要回到目标线程排队。想提高写入并行度，该动的是 pipeline 里 handler 的执行组，不是 EventLoop 的数量。

容器里还有一层：`availableProcessors()` 读的是 cgroup 配额折算值（Java 10 起支持容器感知），但可以被 `-XX:ActiveProcessorCount` 覆盖。如果 limit 是 2 核、代码里却硬编码了 32 根线程，结果不是更快，是 32 根线程抢 2 核，延迟抖动明显。

判断线程数够不够，别看总 CPU 使用率，看单根线程：`top -H -p <pid>` 或 async-profiler 的 per-thread CPU。如果所有 EventLoop 线程都贴满，那是 IO 侧真饱和；如果只有一两根满、其余闲，是分配不均，该查连接和流量的分布。`ioRatio` 默认 50，是"任务队列时间 : IO 时间"的预算比，不是 CPU 占比——任务重、IO 轻时才该往 100 调。

有个前提不能跳过：只要 handler 里有 JDBC、同步 HTTP、同步日志落盘，线程数怎么调都是在给同一个阻塞点加排队的人。那种情况要把耗时 handler 挪到 `DefaultEventExecutorGroup`（第 03 篇）。

## 三、ALLOCATOR：池化的收益与失效点

默认是 `PooledByteBufAllocator`（`-Dio.netty.allocator.type=pooled|unpooled`）。4.1 的默认几何是：page 8KB，`maxOrder` 9，chunk = `8KB << 9` = 4MB。注意这个 4MB，不是流传很广的 16MB——老版本的默认 `maxOrder` 是 11，改过。

arena 数量的默认值有一段保护逻辑：

```text
numDirectArenas = min( cpu 数 × 2,  maxDirectMemory / chunkSize / 2 / 3 )
```

后半段的含义是"每个 arena 至少三个 chunk 时，池最多吃掉一半可用内存"。所以内存小、chunk 调大的机器上，arena 数可能远小于线程数。

这直接决定锁竞争：`PoolThreadCache` 命中是无锁的，未命中才进 `PoolArena`，而 `PoolArena.allocate` 是有锁的（同 size 的 subpage 链表要互斥）。线程数远超 arena 数，缓存未命中的线程就在 arena 上排队。

几个值得知道的事实：

- **只有 FastThreadLocalThread 默认带缓存。** EventLoop 线程就是这种，所以 IO 线程的分配基本无锁；业务线程池的普通线程默认没有 `PoolThreadCache`，每次分配都落 arena。`useCacheForAllThreads=true` 才会给它们开，代价是每根线程一份缓存。
- `smallCacheSize`（256）和 `normalCacheSize`（64）是每线程的缓存条目数，不是字节数。
- 堆内池化有个 G1 的坑：chunk 4MB 落在堆上时，超过 region 一半就是 humongous，直接进老年代。堆内池化 + 小 region，是老年代"莫名其妙一直涨"的一个来源。网络路径默认用 direct，通常踩不到；只有把 `ALLOCATOR` 换成 heap 或显式 `heapBuffer()` 时才需要看这一条。

观测入口是 `PooledByteBufAllocatorMetric`：

```java
PooledByteBufAllocatorMetric m = PooledByteBufAllocator.DEFAULT.metric();
m.usedDirectMemory();
for (PoolArenaMetric arena : m.directArenas()) {
    arena.numActiveAllocations();
    arena.chunkSize();
}
```

`usedDirectMemory` 长期锯齿上升不回落，是有人在漏；`numActiveAllocations` 与 chunk 数同步增长，说明池子在扩张而不是在复用。

![从口径到内核参数：性能问题的四层账本](assets/netty-11-tuning-layers.svg)

## 四、水位线：调大高水位不是调优

`WriteBufferWaterMark` 默认低 32KB、高 64KB。`ChannelOutboundBuffer.addMessage` 里 `incrementPendingOutboundBytes` 把未发送字节累加进 `TOTAL_PENDING_SIZE`，超过高水位调 `setUnwritable`——CAS 改一次状态位，只在真正翻转时触发 `channelWritabilityChanged`，而且是 `invokeLater` 异步发的。

三种常见误用：

1. **把高水位调到 8MB，指望少几次 `isWritable=false`。** 代价是每个慢连接最多积压 8MB 堆外内存。这不是调优，是把 OOM 推后。
2. **把 `isWritable()` 当限流器。** 它是布尔信号，不是速率控制；真要限流得按字节或 QPS 计。
3. **只看 `isWritable`，不看积压字节数。** Micrometer 的 Netty 集成里有 `PendingWriteBytes`，自己打点也行。

写侧真正有效的优化是减少系统调用次数：一个 `channelRead` 里多条响应合成一次 write、用 `FlushConsolidationHandler` 合并一轮事件循环里的多次 flush、以及 `NioSocketChannel.doWrite` 本来就在做的 gathering write（最多 1024 个 `ByteBuffer` 一次 `writev`，`maxBytesPerGatheringWrite` 按实际写入量动态上调或减半）。

## 五、Recycler：默认值与它的边界

`io.netty.recycler.maxCapacityPerThread` 默认 4096（每线程最多缓存多少个对象），`io.netty.recycler.ratio` 默认 8（每 8 次回收才真正入池一次，避免冷对象长期占坑），`io.netty.recycler.chunkSize` 默认 32（跨线程回收队列的块大小），三者都能用 `-D` 覆盖；`maxCapacityPerThread=0` 直接关掉。

它服务的是"短命、字段多、创建频繁"的内部对象，最典型的是 `ChannelOutboundBuffer.Entry`：`Entry.newInstance` 走 `ObjectPool.get`，也就是 Recycler。

两个边界必须记住：

- **跨线程回收是延迟的。** 对象在 A 线程创建、B 线程释放时，进入 B 线程的 `WeakOrderQueue`，A 下次分配才可能拿到。所以"对象池一定减少分配"在跨线程场景要打折。
- **复用对象必须自己清字段。** Recycler 只负责把实例还回来，不负责重置。漏清一个字段就是脏数据，而且表现为偶发——命中与否取决于运行时序。

线上不建议手调这两个值。更值得做的是确认热点路径没有每请求 new 一堆东西：匿名类、装箱、`String.format`、以及日志里提前拼接的字符串。这些 Recycler 管不到。

判断要不要动它，看 `-e alloc` 的采样结果里谁占大头：如果分配热点的头部是 `Recycler$DefaultHandle`、`ObjectPool` 这类池内对象，说明池子在自我维持，调参收益很小；如果头部是自己业务里的 `byte[]`、`String`、DTO，那 Recycler 根本没参与，调它等于没调。把 `maxCapacityPerThread` 设成 0 只在一种场景有意义：线程数极多、每线程都在缓存一批用不上的对象，并且已经量到这部分内存可观。

## 六、减少 GC：先找分配点，再谈收集器

Netty 服务上"GC 频繁"多数不是收集器选错，是分配率太高。按出现频率排：解码出的消息对象、`byte[]` 与 `String`、装箱（`Map<Integer, ...>`、计数器）、lambda 捕获、日志参数。

手段按性价比排：换数据结构（原始类型集合）→ 复用消息对象（池化 + 引用计数）→ 少一次拷贝（直接传 `ByteBuf`，不转 `byte[]`）→ 最后才是 GC 参数。

"分配率高"要用数字确认，不要用 GC 次数倒推。`jdk.ObjectAllocationSample` 给的是按类聚合的分配速率（MB/s 量级），比"YGC 每秒几次"更能说明问题：一次 YGC 可能只是 Eden 小，而分配速率可能是别人的十倍。反过来，分配速率正常但暂停时间长，那才是收集器参数和对象年龄分布的问题——两种情况的处置完全不同，混在一起调只会来回打转。

要调 GC 也得知道在调什么：G1 下 `-XX:MaxGCPauseMillis` 是目标不是承诺，region 大小（`-XX:G1HeapRegionSize`）决定哪些对象算 humongous；`-XX:+AlwaysPreTouch` 用启动时间换运行期稳定；低延迟场景换 ZGC 的代价通常在吞吐和内存占用上。这些都要在压测里量，不能靠"听说"。

## 七、内核层：Netty 之外的四个数

1. **`net.core.somaxconn`**：全连接队列上限，`SO_BACKLOG` 超过它没用（内核取较小值）。老内核默认 128，5.4 之后常见 4096。`ss -lnt` 里监听 socket 的 `Recv-Q` 是当前排队未 accept 的连接数，`Send-Q` 是它的上限；前者持续贴着后者，说明 accept 跟不上。
2. **`net.ipv4.tcp_max_syn_backlog`**：半连接队列，默认值各发行版不同。握手洪峰时看 `netstat -s` 里的 listen overflow 计数。
3. **文件句柄**：`ulimit -n`、`/proc/sys/fs/file-max`、systemd 的 `LimitNOFILE`。一条连接一个 fd，短连接还要算上 TIME_WAIT 的残留。主动建连时 `too many open files` 抛在 `initAndRegister` 的 `newChannel`；作为服务端时，accept 也会因 fd 用尽失败——`doReadMessages` 打完一条 warn，那个已经握完手的连接就被丢掉了。
4. **网卡多队列**：`ethtool -l eth0` 看队列数，`/proc/interrupts` 看中断是否集中在一个 CPU。单队列 + 软中断打满时，EventLoop 加多少都没用；RPS/RFS 是单队列网卡的补丁，不是免费的。

TCP 参数里最容易被乱改的是 `tcp_rmem` / `tcp_wmem`：内核自动调优在多数场景比手写固定值好，显式写死等于关掉调优。只有长肥管道（高 RTT × 高带宽）才需要按 BDP 算出来的值去放大。

## 八、观测：两个工具各自回答什么

- **async-profiler**：`-e cpu` 回答"CPU 花在哪"，`-e alloc` 回答"谁在分配"，`-e lock` 回答"谁在等锁"，`-e wall` 回答"线程的时间去哪了"。EventLoop 线程用 `wall` 最有价值——CPU 火焰图上根本看不到 `epoll_wait` 和阻塞调用。输出加 `--collapsed` 再接火焰图。
- **JFR**：开销低，可以常开。`jdk.SocketRead` / `jdk.SocketWrite` 带毫秒级阈值，默认只记录慢的那部分，所以"慢在哪个系统调用"能直接看出来；`jdk.JavaMonitorEnter` 看锁竞争，`jdk.ObjectAllocationSample` 看分配热点，`jdk.ExecutionSample` 是采样栈。

两者都要在"有问题的那一轮"里采。事后复现，往往复现不出来。

## 九、一轮压测该记什么

比参数表更重要的是记录：

1. 施压模型：闭环还是开环，并发数或目标速率，压测端几台机器、是否绑核、连接是否复用；
2. 延迟：P50 / P90 / P99 / P999 加直方图，不是均值；
3. 错误率与错误类型，超时和拒绝分开；
4. 服务端：代码版本、JVM 参数、全部 `-D` 开头的 Netty 参数、`sysctl` 相关项、机器规格；
5. 预热：前若干秒丢弃（JIT、连接建立、池预热都在这一段）；
6. 每轮只改一个变量。两个一起改，事后永远说不清是哪个起了作用，或者两个互相抵消。

## 十、收束

参数表是查得到的，判断"现在该动哪个"才是能力。一个粗糙但好用的顺序：口径对不对 → 单线程是否饱和（是不是分配不均）→ 分配率与池命中 → 写缓冲与系统调用次数 → 内核参数。越往后越便宜，也越少是真正的瓶颈。

调优真正的产出不是某组参数值，而是"知道这套配置在什么条件下会失效"。下一篇把一次请求从 `bind` 到 `doWrite` 的每一跳摊开，这些参数到底作用在哪一行代码上，在那里能看清。

---

_Netty 系列 11｜基于 Netty 4.1.x_
