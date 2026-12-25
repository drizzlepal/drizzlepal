# select、poll、epoll 与 Java NIO：BIO/NIO 对比、内核机制与生产案例

> 归档自 `drizzlepal-tech-blog` | 标签：Java、Linux、并发

500 条空闲连接，BIO 要 534 个线程、98 MiB 内存，NIO 只要 23 个线程、47 MiB。本文从 BIO/NIO 模型讲到 select、poll、epoll 与 Java Selector，再看 Netty、Tomcat、Kafka 的案例和排查清单。

## 一、BIO：一个连接一个线程

BIO 是 Blocking I/O。`ServerSocket.accept()`、`Socket.getInputStream().read()`、`write()` 在数据没准备好时会挂起当前线程，直到连接到达或缓冲区有数据。最直接的服务器写法就是来一个连接起一个线程，线程里跑一个循环阻塞读：

```java
import java.io.InputStream;
import java.net.ServerSocket;
import java.net.Socket;

public class BioServer {
    public static void main(String[] args) throws Exception {
        ServerSocket server = new ServerSocket(18081);
        while (true) {
            Socket socket = server.accept();
            new Thread(() -> {
                try (socket; InputStream in = socket.getInputStream()) {
                    byte[] buf = new byte[1024];
                    while (in.read(buf) != -1) {
                    }
                } catch (Exception ignored) {
                }
            }).start();
        }
    }
}
```

这段代码只保留最核心的 accept 与读循环，生产环境还要补线程池、超时、连接关闭和异常日志。它的问题也很直白：线程会在 `read()` 上等待数据，哪怕连接几小时不发一个字节，这个线程也一直占着。连接数一多，线程对象、线程栈、调度切换一起上涨。

![BIO 线程模型：每个连接分配一个线程并阻塞在 read()](assets/io-01-bio-thread-per-connection.drawio.svg)

为了观察这件事，我在本机跑了一组对比。环境是 OpenJDK 17.0.16、Linux 6.18（WSL2）、16 核，`ulimit -n` 为 1,048,576，`/proc/sys/fs/epoll/max_user_watches` 为 10,978,660。客户端同时建立 500 条 TCP 连接，连上后不发任何数据，保持空闲 2 秒后统一关闭。

BIO 服务在服务端日志里每接受 100 个连接打印一次线程数，500 个连接全部接受后，Java 线程数为 506；保持这些连接期间，`/proc/<pid>/status` 里的操作系统线程数是 534，`VmRSS` 为 100,772 kB。操作系统线程数比 Java 线程数多出来的部分是 JVM 自己的 GC、编译器、信号处理等线程，两者都说明线程数已经跟着连接数线性增长。

BIO 并没有被淘汰。连接数不大、业务逻辑天然阻塞（例如 JDBC 查询）、内部工具或低并发服务，BIO 加线程池依然简单可靠。线程池只是把并发上限限制在池大小内，池里的线程处理阻塞请求时，这条连接和这个线程仍然是绑定的。

## 二、NIO：Selector 用一个线程管理大量连接

NIO 的 Channel 可以切到非阻塞模式，读写调用立刻返回：有数据就读到一些，没数据就返回 0 或返回未就绪的状态，不会把线程挂住。问题变成了：既然不挂住线程，怎么知道哪个连接有数据？答案是把「等待就绪」这件事交给内核，同时把一批 Channel 注册到同一个 `Selector` 上，由一个（或少量）事件循环线程统一等待和分发：

1. `Selector.open()` 创建一个选择器；
2. Channel 设为非阻塞，调用 `register(selector, ops, attachment)` 注册关心的事件，例如 `OP_READ`、`OP_WRITE`、`OP_ACCEPT`；
3. 事件循环调用 `selector.select()` 阻塞等待；
4. 有事件就绪时拿到 `selectedKeys()`，对每个 key 执行对应的 read/write，处理完移除；
5. 回到第 3 步继续等。

和前面的 BIO 实验用同样的 500 条空闲连接、同样的客户端方式，NIO 服务只有一个事件循环线程：

| 指标（500 条空闲连接） | BIO | NIO |
|------------------------|-----|-----|
| 操作系统线程数（`/proc/<pid>/status`） | 534 | 23 |
| Java 线程数（`ThreadMXBean` 日志） | 506 | 7 |
| 进程 RSS（`VmRSS`） | 100,772 kB（约 98 MiB） | 48,104 kB（约 47 MiB） |
| fd 总数（`/proc/<pid>/fd`） | 505 | 507 |
| 额外 fd 与实现 | 无 | 1 个 `eventpoll` + 1 个 `eventfd` |
| 服务端 Selector 实现类 | 不涉及 | `sun.nio.ch.EPollSelectorImpl` |

![本地实测 500 条空闲连接时 BIO 与 NIO 的线程、内存和 fd 对比](assets/io-02-bio-vs-nio-lab.drawio.svg)

两个数字容易让人疑惑。第一，NIO 的 RSS 也没有低到 20 MB，因为 JVM 本身、JIT、堆和线程池都有基础开销，差距的 52 MiB 来自 BIO 那 500 个额外线程。默认线程栈大小在 64 位 Linux 上是 1 MiB，但这是虚拟地址预留，未触碰的页不会全部计入 RSS；实际差值是栈页、线程对象、socket 缓冲区等一起形成的。第二，NIO 的 fd 比 BIO 多 2 个，正是 Selector 在 Linux 上创建的 `eventpoll` 实例和 `eventfd` 唤醒通道，后面会讲它们的作用。BIO 日志里的 506 和系统线程 534 的差异，同样来自 JVM 内部线程是否计入 `ThreadMXBean` 的口径不同。

### 2.1 NIO 的适用边界

阻塞与非阻塞描述的是调用线程是否被挂起，同步与异步描述的是 I/O 完成的进度由谁通知。Java NIO 的 Selector 属于同步非阻塞多路复用，线程主动调用 `select()` 等内核通知就绪；Java 7 的 NIO.2 提供的 `AsynchronousChannel` 才是回调或 Future 风格的异步 I/O。实际项目里，高并发网络服务的主流仍是 Selector 事件循环，因为事件调度、超时、连接生命周期都可控，调试链路也清晰。

另外一个常被忽略的限制是：NIO 并非所有 Channel 都能注册到 Selector。`FileChannel` 就不是 `SelectableChannel`，调用 `register` 连编译都过不去；Linux 的 epoll 也不能监听普通文件，后面的排查部分会展开。

## 三、select、poll、epoll：把“等数据”交给内核

在 Linux 上，把「等待多个 fd 就绪」交给内核的系统调用主要有三代：select、poll、epoll。Java NIO 的 Selector 在 Linux 上最终就落到 epoll，理解这三层的差异，才能理解为什么 NIO 能在一个线程里管理大量连接，也能解释一些跨平台行为。

![select、poll、epoll 三种多路复用接口的调用路径与复杂度对比](assets/io-03-select-poll-epoll.drawio.svg)

### 3.1 select：位图与每次全量扫描

`select` 用 `fd_set` 位图表示关心的 fd 集合，调用时把读、写、异常三个集合从用户态拷贝到内核，内核扫描 `0..nfds-1` 检查状态，返回就绪的 fd 总数。用户态拿到返回值以后，还要自己遍历位图找出到底是哪些 fd 就绪，再继续下一次调用。

它的硬限制是 `FD_SETSIZE`。glibc 默认把它定义为 1024，文件描述符值大于等于 1024 时无法放进 `fd_set`，所以单次 `select` 能监听的 fd 数量有明确天花板。每次调用都要重传三个位图并线性扫描全部 fd，连接数大、活跃连接少时，大部分时间都花在扫描和拷贝上，复杂度是 O(n)。

### 3.2 poll：数组替掉位图，扫描逻辑没变

`poll` 把 `fd_set` 换成 `struct pollfd` 数组，每个元素包含 fd、关心的事件和返回的事件。它没有 `FD_SETSIZE` 的 1024 上限，只受进程 fd 上限和内存限制，事件表达也更直接。代价没有消失：每次调用仍要把整个数组拷进内核，内核逐个检查 fd 状态，返回就绪数量，用户态再遍历数组查找 `revents`。复杂度还是 O(n)，和 select 同属轮询式接口。

### 3.3 epoll：把注册和等待拆开

epoll 把「告诉内核监听谁」和「等谁就绪」拆成两组系统调用：

- `epoll_create1()` 创建一个内核 `eventpoll` 实例，返回一个 epoll fd；
- `epoll_ctl(epfd, EPOLL_CTL_ADD/MOD/DEL, fd, event)` 注册、修改或删除要监听的 fd 和事件，注册一次后一直有效；
- `epoll_wait(epfd, events, maxevents, timeout)` 等待，内核只把就绪的 fd 填进 `events` 数组，返回就绪数量。

内核为每个被监听的 fd 维护一个 `epitem`，挂到红黑树形式的兴趣列表里；fd 对应的等待队列注册回调函数，数据到达或缓冲区可写时回调把 `epitem` 挂入就绪链表，`epoll_wait` 直接从就绪链表取事件并拷贝回用户态。等待阶段不再拷贝完整 fd 集合，也不扫描所有被监听的 fd，开销主要跟「产生了多少就绪事件」相关。注册和修改需要操作红黑树，单次是 O(log n)。epoll 没有 1024 限制，实际能监听多少 fd 取决于 `ulimit -n`、`max_user_watches`、内核内存等条件。

| 维度 | select | poll | epoll |
|------|--------|------|-------|
| 监听集合 | `fd_set` 位图 | `pollfd` 数组 | 内核 `eventpoll` 兴趣列表 |
| fd 数量上限 | 受 `FD_SETSIZE` 限制，常用 1024 | 无固定小上限，受 `ulimit -n` 等限制 | 无 1024 限制，受 `ulimit -n`、`max_user_watches` 等限制 |
| 每次调用开销 | 拷贝位图 + 线性扫描全量 | 拷贝数组 + 线性扫描全量 | 注册一次，等待只取就绪事件 |
| 复杂度 | O(n) | O(n) | 等待与就绪数量相关，注册 O(log n) |
| 就绪定位 | 返回数量，用户再扫位图 | 返回数量，用户再扫 `revents` | 内核填好就绪数组，用户直接读 |
| 平台 | 多数 POSIX 系统 | 多数 POSIX 系统 | Linux 专用；macOS/BSD 有 kqueue，Windows 有 IOCP |

epoll 在连接很多但活跃比例低的场景里优势明显，比如大部分连接处于 keep-alive 空闲状态。连接只有十几个、每个都很活跃时，select/poll 少几次系统调用未必慢，真正拉开差距的是连接规模和事件分布。Java 开发者不用直接调用这三个接口，Selector 把这层差异屏蔽了，但排查问题时要能判断自己的请求最终走的是哪条路径。

## 四、Java NIO Selector 在 Linux 上的实现

Java 的 `Selector` 是抽象类，具体实现由 `SelectorProvider` 提供。Linux 上默认 provider 会返回 `sun.nio.ch.EPollSelectorImpl`，它内部持有一个 epoll fd 和一个 `EventFD`；前面的实测输出可以直接看到这两个东西：

```java
import java.nio.channels.FileChannel;
import java.nio.channels.SelectableChannel;
import java.nio.channels.Selector;

public class SelectorCheck {
    public static void main(String[] args) throws Exception {
        try (Selector selector = Selector.open()) {
            System.out.println(selector.getClass().getName());
        }
        System.out.println(SelectableChannel.class.isAssignableFrom(FileChannel.class));
    }
}
```

本机 Java 17 输出：

```text
sun.nio.ch.EPollSelectorImpl
false
```

`false` 说明 `FileChannel` 不是 `SelectableChannel`，不能注册到 Selector。macOS 上 JDK 用 kqueue 实现，Windows 上走 Winsock 的适配实现，所以同一份 Java NIO 代码可以跨平台运行；这些平台差异由 JDK 的 `SelectorProvider` 吸收。

![Java NIO Selector 调用如何经 EPollSelectorImpl 落到 Linux epoll](assets/io-04-java-nio-selector.drawio.svg)

### 4.1 对象模型与一次 select 的路径

NIO 编程围绕四个对象转：

- `Selector`：多路复用器，一个线程持有一个；
- `SelectableChannel`：可注册的 Channel，常见实现有 `ServerSocketChannel` 和 `SocketChannel`；
- `SelectionKey`：注册凭证，保存 Channel、关心的 ops、就绪的 readyOps 以及一个 attachment；
- `ByteBuffer`：读写缓冲区，通常通过 attachment 挂到 key 上，省掉每次分配。

`channel.register(selector, ops, attachment)` 会把 Channel 和 key 登记到 Selector 的更新队列，下一次 `select()` 进入内核前调用 `processUpdateQueue()` 提交给 epoll，对应 `epoll_ctl(EPOLL_CTL_ADD/MOD)`。`selector.select()` 调用 `epoll_wait` 等待；返回后 `EPollSelectorImpl.processEvents` 把就绪事件转换到各个 `SelectionKey` 的 readyOps 并放入 `selectedKeys()` 集合。`wakeup()` 则向 `EventFD` 写入一个值，让阻塞在 `epoll_wait` 的线程立即醒来；这也是进程 fd 表里能看到 `anon_inode:[eventpoll]` 和 `anon_inode:[eventfd]` 的原因。

`ServerSocketChannel` 只支持 `OP_ACCEPT`，`SocketChannel` 支持 `OP_CONNECT`、`OP_READ`、`OP_WRITE`。注册前必须把 Channel 设为非阻塞，否则 `register` 会抛 `IllegalBlockingModeException`。一个连接注册到 Selector 后，通常只在事件循环线程里修改它的 key 和缓冲区，减少锁竞争。

### 4.2 一个可运行的 Selector 回显服务

下面这段代码把上面的流程串起来，可以直接编译运行，用 `nc` 或 Python socket 连接 18082 端口就能看到回显：

```java
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.util.Iterator;

public class NioEchoServer {
    public static void main(String[] args) throws IOException {
        Selector selector = Selector.open();
        ServerSocketChannel server = ServerSocketChannel.open();
        server.bind(new InetSocketAddress(18082));
        server.configureBlocking(false);
        server.register(selector, SelectionKey.OP_ACCEPT);

        while (true) {
            selector.select();
            Iterator<SelectionKey> it = selector.selectedKeys().iterator();
            while (it.hasNext()) {
                SelectionKey key = it.next();
                it.remove();
                if (!key.isValid()) {
                    continue;
                }
                if (key.isAcceptable()) {
                    SocketChannel client = server.accept();
                    if (client == null) {
                        continue;
                    }
                    client.configureBlocking(false);
                    client.register(selector, SelectionKey.OP_READ, ByteBuffer.allocate(1024));
                } else if (key.isReadable()) {
                    SocketChannel client = (SocketChannel) key.channel();
                    ByteBuffer buf = (ByteBuffer) key.attachment();
                    int n = client.read(buf);
                    if (n == -1) {
                        key.cancel();
                        client.close();
                        continue;
                    }
                    buf.flip();
                    byte[] bytes = new byte[buf.remaining()];
                    buf.get(bytes);
                    buf.clear();
                    client.write(ByteBuffer.wrap(bytes));
                }
            }
        }
    }
}
```

这段回显代码只演示 Selector 的主循环，故意省略了两个生产细节。第一，非阻塞 `write` 可能只写出一部分字节，返回值小于缓冲区剩余量时要保留剩余 ByteBuffer，并注册 `OP_WRITE` 等下次可写继续写；第二，读到的数据可能只是半包，业务协议要有拆包、拼包和缓冲区上限。把这两个点补齐后，才算真正可用的 NIO 服务端；多数项目直接用 Netty 之类的框架，不需要从这段模板手写状态机。

### 4.3 为什么没有用 Thread-per-Request

Tomcat 或 Spring MVC 的 Servlet 模型里，业务方法运行在工作线程上，一个请求占一个线程直到返回，这并不矛盾。Selector 事件循环负责的是「连接是否有数据可读、可写」这段等待，真正解析请求、查数据库、序列化响应这些阻塞或耗时工作交给业务线程池。把等待 I/O 和工作线程拆开后，空闲 keep-alive 连接不再占用工作线程，线程数由并发处理中的请求决定，不再由连接总数决定。

## 五、epoll 内核结构与 LT/ET

epoll 高效的关键在内核里的 `eventpoll` 对象。它主要维护三样东西：

- 兴趣列表：红黑树，每个被 `epoll_ctl` 注册的 fd 对应一个 `epitem`，按 fd 和文件对象索引；
- 就绪链表：`epoll_wait` 直接从这里取已经就绪的 `epitem`，避免全量扫描；
- 等待队列：没有就绪事件时，调用 `epoll_wait` 的线程挂在上面睡眠，事件到来时被唤醒。

当 socket 收到数据，协议栈把数据放入接收缓冲区，唤醒该 socket 的等待队列；epoll 之前注册在等待队列上的回调 `ep_poll_callback` 执行，把对应的 `epitem` 挂到就绪链表，并唤醒正在等待的线程。`epoll_wait` 醒来后把就绪事件拷贝到用户态的 `events` 数组，返回就绪数量；如果 `maxevents` 小于就绪数量，剩下的留在就绪链表里等下一次取。

![epoll 内核结构：兴趣列表、就绪链表与 epoll_wait 的事件返回路径](assets/io-05-epoll-kernel-ready-list.drawio.svg)

### 5.1 LT 与 ET 的区别

LT（Level-Triggered，水平触发）看的是状态：只要 fd 处于可读或可写状态，每次 `epoll_wait` 都会把它返回。应用一次只读了一部分数据也没关系，缓冲区里还有数据，下一次等待仍然会看到这个 fd，直到读空。

ET（Edge-Triggered，边缘触发）看的是状态变化：fd 从不就绪变成就绪时通知一次。通知后应用必须自己循环读写，把内核缓冲区读空、把待写数据写完，否则即使缓冲区里还有没处理完的数据，只要没有新的数据到达，`epoll_wait` 就不会再提醒这个 fd。在 C 里表现为循环 `read` 直到返回 `EAGAIN`、循环 `accept` 直到返回 `EAGAIN`；在 Java NIO 里对应读到 `read()` 返回 0（没有更多数据）或 -1（连接关闭），写到 ByteBuffer 没有剩余。

![LT 水平触发与 ET 边缘触发的通知行为对比](assets/io-06-lt-vs-et.drawio.svg)

| 模式 | 触发条件 | 应用写法 | 典型使用者 |
|------|---------|---------|-----------|
| LT 水平触发 | fd 当前处于就绪状态 | 每次处理一部分也可以，下次还会被提醒 | Linux epoll 默认、JDK NIO Selector |
| ET 边缘触发 | fd 就绪状态发生变化 | 必须循环读到 EAGAIN / accept 到空 | Netty 原生 epoll transport 默认 |

Java 标准的 `EPollSelectorImpl` 在 Linux 上跟踪的是 LT 语义，没有提供切换到 ET 的 API；它的 `selectedKeys()` 集合也是累加式，处理完 key 不调用 `iterator.remove()` 的话，已经处理过的 key 会留在集合里，下一轮循环可能反复处理或把失效 key 当成有效事件，常见表现是 CPU 空转或重复处理旧事件。Netty 的原生 epoll transport 在 Linux 上通过 JNI 直接调用 epoll，默认给 Channel 带上 `EPOLLET` 标志，也就是 ET 模式。Netty 自己负责在可读事件里把数据读到 EAGAIN、在可写事件里把待写数据写完，APP 只需要关注它上层的 pipeline；但业务 handler 如果阻塞了 EventLoop 线程，ET 下的后续事件同样会被拖住。

## 六、Java 生态里的真实案例

理解了 Channel、Selector、epoll 和 LT/ET，再看 Java 生态里常见的网络组件，会发现它们的骨架非常统一：一个或少量事件循环线程持有 Selector，网络连接注册到 Selector 上，就绪事件交给工作线程池处理。差别主要在是直接用 JDK NIO Selector，还是走 Netty 的原生 epoll 封装。

![Tomcat、Netty、Kafka、Redis 的事件循环如何落到 JDK Selector 与 Netty 原生 epoll](assets/io-07-java-ecosystem.drawio.svg)

### 6.1 Tomcat 与 Spring Boot

Tomcat 从 8.5 起移除了 BIO connector，默认 connector 使用 NIO，Spring Boot 内嵌 Tomcat 默认的协议类就是 `Http11NioProtocol`。作业流程是这样：Acceptor 线程负责 `accept` 新连接，把 SocketChannel 注册到 Poller 线程持有的 Selector；Poller 线程等就绪事件，把可读的请求分发给 Executor 线程池里的工作线程；工作线程执行 Servlet、Filter 和业务代码。

这个模型解释了为什么 Tomcat 能撑很多空闲 keep-alive 连接，但并不能让 Servlet 里的 JDBC 调用变成异步。工作线程池大小（`maxThreads`）才决定并发处理中的阻塞请求数量，Poller 只负责网络事件。如果业务请求里调用了慢 SQL，工作线程会被占满，Selector 仍然健康，表现是请求排队、超时，而不是 CPU 飙升。

### 6.2 Netty

Netty 把事件循环抽象成 `EventLoop`，一个 `EventLoop` 绑定一个线程和一个 Selector，一个 `EventLoopGroup` 包含多个 `EventLoop`。新建的 Channel 注册到其中一个 `EventLoop`，这个 Channel 生命周期内的 I/O 事件默认都在同一个线程上处理，业务 handler 不需要为 Channel 内部状态加锁。Netty 同时提供两套传输：

- `NioEventLoopGroup` 基于 JDK NIO Selector，跨平台，Linux 上底层同样是 `EPollSelectorImpl`；
- `EpollEventLoopGroup` 基于 Netty 原生 epoll transport，依赖带 native classifier 的 `netty-transport-native-epoll` 依赖，Linux 专用，直接调用 epoll 并默认使用 ET。

Dubbo、gRPC、RocketMQ、Spring WebFlux 的 Reactor Netty、Elasticsearch 的 HTTP/Transport 层都在不同程度上复用了这层模型。很多项目没有直接写 Netty，但用的 Spring Boot WebFlux、Dubbo 或 gRPC 底层还是这一套。旧版 JDK 曾出现过 epoll 空轮询导致 CPU 100% 的问题（JDK-6670302），Netty 的 `NioEventLoop` 里因此加入了 `selectCnt` 计数和重建 Selector 的绕过逻辑，这也是阅读 Netty 源码时会遇到的一段特殊代码。

### 6.3 Kafka 与 Redis

Kafka Broker 的网络层同样没有为每个连接开线程。`SocketServer` 里的 Acceptor 负责建立连接，Processor 线程各自持有 `Selector`（Kafka 自己封装了 `java.nio.channels.Selector`），负责轮询就绪连接、读写请求和响应，再把请求交给后面的请求处理线程池。客户端连接数增加时，Broker 的网络线程数由 `num.network.threads` 控制，不会跟着连接数线性增长。

Redis 是 C 实现的对照案例。主线程运行 `aeEventLoop` 事件循环，在 Linux 上使用 epoll，在 macOS/BSD 上用 kqueue，在更小的平台回退到 select；单个主线程处理所有客户端连接，命令串行执行。Redis 6 引入了可选的多线程 I/O，把 socket 数据读写分给 I/O 线程，命令执行仍然留在主线程。它的高吞吐来自内存数据结构、单线程无锁执行和 epoll 事件循环的组合，也说明这套模型在 Java 之外同样成立。

## 七、常见坑与排查

NIO 代码写起来比 BIO 复杂，问题也集中在几个固定位置。下面这张清单配合前面的实测与原理看，能覆盖大部分线上排障场景。

![BIO、JDK NIO、Netty epoll 与文件 I/O 的选型与事件循环排查清单](assets/io-08-selection-guide.drawio.svg)

**忘了从 selectedKeys 里移除**。Selector 不会自动清空 `selectedKeys()`，每轮迭代处理过的 key 必须调用 `iterator.remove()`。漏掉这一步会让已关闭或已处理的 key 一直留在集合里，循环反复处理同一个 key，表现为 CPU 空转或重复读。

**把非阻塞 write 当成一次写完**。`SocketChannel.write()` 在发送缓冲区满时可能只写一部分甚至返回 0，正确做法是保留尚未写完的 ByteBuffer，注册 `OP_WRITE`，在下一次可写事件里继续写，直到缓冲区没有剩余再取消对 `OP_WRITE` 的关注。读方向也一样，TCP 是字节流，不能假设一次 `read` 就是一条完整业务消息。

**ET 模式没有读空**。这是用原生 epoll 或 Netty 原生 transport 时最容易踩的坑。ET 只通知一次，必须以 `EAGAIN`（Java 里读返回 0）为循环终止条件；`accept` 也要循环到返回空或 `EAGAIN`。没读干净就意味着那次通知之后，数据可能一直留在缓冲区里，直到有新数据带来下一次状态变化。

**在事件循环线程里做阻塞调用**。JDBC、同步 HTTP 请求、`Thread.sleep`、大文件读写、同步日志刷盘都会卡住整个 EventLoop 或 Poller 线程。一个 EventLoop 通常管理很多连接，阻塞一个操作就拖住它名下的所有连接。解决办法是把阻塞逻辑交给业务线程池，Netty 可以用 `DefaultEventExecutorGroup` 或独立 Executor，WebFlux 用 `Schedulers.boundedElastic()`，Tomcat 则把工作放在 Servlet 线程池里。

**普通文件不能注册 Selector**。`FileChannel` 不是 `SelectableChannel`，Linux 的 epoll 也不支持普通文件 fd，调用 `epoll_ctl` 会返回 `EPERM`。文件读写走阻塞 `FileChannel` 加线程池，或者 NIO.2 异步文件通道；Selector 只适合 socket、pipe、eventfd 这类可 poll 的 fd。

**fd 泄漏与限额**。连接关闭后要 `key.cancel()` 并关闭 Channel，取消的 key 会在下一次 `select` 时清理。排查时可以直接看进程 fd：`ls -l /proc/<pid>/fd | wc -l` 看总数，`ls -l /proc/<pid>/fd | grep -E 'eventpoll|eventfd'` 找 Selector 相关 fd，`grep -E 'Threads|VmRSS' /proc/<pid>/status` 看线程和内存，`jstack <pid>` 看线程栈。限额方面要同时检查 `ulimit -n`、`/proc/sys/fs/epoll/max_user_watches` 和容器里的文件描述符限制。

**一个事件循环被单核打满**。增加连接数不会直接增加事件循环线程数，但请求量、日志、序列化、TLS 加解密会消耗 CPU。单线程 Selector 的瓶颈在 CPU 时，可以按业务拆成多个 EventLoop（Netty 的 `EventLoopGroup` 线程数、Tomcat 的多个 Poller、Kafka 增加 `num.network.threads`），再配合压测调整，不要盲目把线程数拉得很大。

## 八、常见问题与场景化问答

### 8.1 BIO 加线程池是不是就等于 NIO

场景：接口调用方说「我已经用了 `ThreadPoolExecutor`，为什么连接数一多还是顶不住」。分析：线程池把并发处理数限制在池大小，但池里的线程处理阻塞读时仍然绑定在单个连接上，连接空闲或慢速发送时线程在 `read()` 上挂起，池很快被占满。解决思路：如果业务里的每个请求都必须同步阻塞执行，线程池只能控制队列和上限，无法降低等待成本；大量长连接或空闲连接场景改造成 NIO 事件循环加业务线程池，把网络等待从工作线程里拿出去。

### 8.2 epoll 一定比 select/poll 快吗

场景：服务只有几十个活跃连接，有人建议把所有 select 换 epoll。分析：epoll 的优势是连接规模大、活跃比例低时避免每次全量拷贝和扫描，同时其注册和就绪队列维护也有成本。连接少且每个连接都很活跃时，select/poll 的系统调用次数和复杂度都不高，性能差距可能不明显。解决思路：按连接规模和事件密度选择，Java 侧直接使用成熟框架的默认事件循环，先用压测数据确认瓶颈在系统调用再调整。

### 8.3 Java 的 Selector 能切 ET 吗，为什么 Netty 要自己做原生 epoll

场景：读完本篇文章后想知道 `Selector` 有没有 `edgeTriggered` 之类的开关。分析：JDK 在 Linux 上的 `EPollSelectorImpl` 面向通用跨平台编程模型，使用 LT 语义，`SelectionKey` 的 `selectedKeys()` 也是累加集合，API 没有提供 ET 开关。Netty 为了压榨 Linux 上的系统调用和唤醒次数，自己用 JNI 封装 epoll，默认对 Channel 使用 `EPOLLET`，并承担 ET 要求的读空、写完、事件队列管理等复杂度。解决思路：业务代码跑在 Netty 上时，按它的 Channel 生命周期和线程模型写 handler，不要手动操作 native fd；需要切换时通过 `EpollEventLoopGroup`/`EpollServerSocketChannel` 和依赖 classifier 选择原生传输，并在 Linux 环境压测验证。

### 8.4 为什么 NIO 处理文件还是阻塞的

场景：把文件读写 Channel 注册到 Selector 时发现 `FileChannel` 根本不是 `SelectableChannel`，或者 Linux 上对文件调用 `epoll_ctl` 返回 `EPERM`。分析：普通文件位于页缓存和磁盘，读写时数据通常已经在内存页缓存里，不存在「等网络数据到达」那种可注册的就绪状态，select/poll/epoll 的模型本来就不覆盖普通文件。解决思路：文件 I/O 使用阻塞 `FileChannel` 配线程池，或 NIO.2 异步文件通道；Selector 专心处理 socket、pipe 等可 poll 的 fd。

### 8.5 一个 Selector 线程能扛多少连接

场景：准备把现有 BIO 服务迁移到 NIO，需要评估单机连接容量。分析：连接数上限受 `ulimit -n`、可用内存、内核参数和服务端协议栈限制；事件循环 CPU 消耗取决于每秒就绪事件数、包大小和每个 handler 的处理成本。空闲连接本身很便宜，每个连接仍需 socket 缓冲区、Channel 对象和 fd；如果事件频繁或 handler 里做重活，单个 Selector 线程会先被单核 CPU 打满。解决思路：先在目标环境压测单事件循环的吞吐和延迟，再通过多个 EventLoop（`EventLoopGroup` 线程数）分摊连接，Channel 注册到哪个 EventLoop 由其生命周期管理；同时给连接数、fd 数、EventLoop 队列长度设监控指标。

### 8.6 用了 Netty 原生 epoll 能带来多少提升

场景：线上服务已经跑在 Netty NIO transport 上，考虑切换到 epoll native。分析：原生 epoll 省掉了 JDK 层的部分封装与数据转换，并且默认 ET 模式减少了重复通知，在 Linux 高并发、小包或长连接场景可能降低 CPU 和延迟；代价是依赖平台相关的 native 库、ET 语义要求更高、排查工具链不同，跨平台或容器镜像不匹配时还会加载失败。解决思路：先在相同机器、相同流量模型下做 A/B 压测，对比 CPU、P99 延迟和 GC 分配率；确认收益明显并锁定 Linux 部署后再切换，保留回退到 NIO transport 的开关。

## 九、小结

- BIO 是一连接一线程的阻塞模型，实测 500 条空闲连接带来 534 个系统线程和约 98 MiB RSS，胜在简单，适合低并发或天然阻塞的业务。
- NIO 用 Selector 把等待就绪集中到一个事件循环，同样的 500 条空闲连接只需 23 个线程和约 47 MiB RSS；`FileChannel` 不是 `SelectableChannel`，Selector 不是所有 I/O 都适用。
- select/poll 每次调用都要拷贝集合并线性扫描 fd，epoll 用兴趣列表加就绪链表拆开注册与等待，等待开销跟就绪事件相关；Java 17 在 Linux 上默认把 Selector 映射到 `sun.nio.ch.EPollSelectorImpl`。
- JDK Selector 在 Linux 上是 LT 语义；Netty 原生 epoll transport 默认 ET（`EPOLLET`），ET 要求循环读写到 EAGAIN 或读到 0，否则事件可能卡住。
- Tomcat、Netty、Kafka、Redis 的网络层都是事件循环加工作线程池的组合；线上排障优先看 EventLoop 是否被阻塞、selectedKeys 是否清理、ET 是否读空、fd 是否泄漏。

想复现第一、二节的对比，可以把 BIO 和 NIO 两个示例分别启动，用 Python 或 `nc` 建 500 条连接后再读取 `/proc/<pid>/status` 和 `/proc/<pid>/fd`，线程数和 RSS 的差距会很直观地出现。
