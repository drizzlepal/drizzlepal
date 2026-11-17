# Bootstrap 启动流程与参数配置：option 与 childOption 放错层的代价

> 标签：Netty、Bootstrap、参数调优

`ServerBootstrap` 那一串链式调用看起来只是"启动样板"，实际上每个参数都是一个系统级决策：`SO_BACKLOG` 决定服务端能扛多少次瞬时握手，`TCP_NODELAY` 决定小包延迟是 40ms 还是 0.4ms，`WRITE_BUFFER_WATER_MARK` 决定慢消费者会不会把内存撑爆。

而最常见的错误，是把参数配到了错误的那一层：`option` 写在 `ServerBootstrap` 上，`childOption` 却写成了 `option`——**没有报错，参数就是不生效**，你以为开了 `TCP_NODELAY`，实际上只改了监听的 ServerSocket。

## 一、两套配置，两个作用域

`ServerBootstrap` 同时管理两类 `Channel`：

| | `ServerChannel`（监听） | 子 `Channel`（每连接） |
| --- | --- | --- |
| 类型 | `NioServerSocketChannel` | `SocketChannel` |
| 配置方法 | `option(...)` | `childOption(...)` |
| handler 设置 | `handler(...)` | `childHandler(...)` |
| 相关参数 | `SO_BACKLOG`、`SO_REUSEADDR`、`SO_REUSEPORT` | `TCP_NODELAY`、`SO_KEEPALIVE`、`SO_RCVBUF`、`WRITE_BUFFER_WATER_MARK`、`ALLOCATOR`、`AUTO_READ` |

一句话记住：**连接级的参数一定在 `childOption`**。`TCP_NODELAY` 配到 `option` 上不会报错，因为 `ServerSocketChannel` 也支持这个选项（继承自 `ChannelOption`），但它只对监听 socket 生效，对每条新连接毫无影响。

![option / childOption / handler / childHandler 的作用域](assets/netty-07-bootstrap-scope.svg)

## 二、启动流程（四个阶段）

```java
ServerBootstrap b = new ServerBootstrap()
        .group(bossGroup, workerGroup)                 // 1. 线程组
        .channel(NioServerSocketChannel.class)         // 2. Channel 实现（决定传输）
        .option(ChannelOption.SO_BACKLOG, 1024)        // 3. ServerChannel 参数
        .childOption(ChannelOption.TCP_NODELAY, true)  // 3'. 子 Channel 参数
        .childHandler(new ChannelInitializer<SocketChannel>() {  // 4. 子 Channel pipeline
            @Override
            protected void initChannel(SocketChannel ch) {
                ch.pipeline().addLast(new Decoder(), new BizHandler());
            }
        });

ChannelFuture f = b.bind(8080).sync();
```

`bind()` 内部是 `initAndRegister()` → `doBind0()`：

1. `initAndRegister()`：通过 `channelFactory` 反射创建 `ServerChannel`，注册到 boss 的 `EventLoop`（此时还没绑定端口）。
2. `doBind0()`：提交到 `EventLoop` 线程执行真正的 `bind` 系统调用，成功后触发 `channelActive`。
3. 端口监听后，`NioMessageUnsafe.read()` → `accept` → 新建 `SocketChannel` → 用 `childHandler` 建 pipeline → 注册到某个 worker `EventLoop`。

**这个顺序解释了一个常见现象**：`bind()` 返回成功时，worker 线程可能还没处理好第一个连接。所以"绑定成功"不等于"能服务"，就绪探针要真的发一次请求。

![bind 的四步：注册、绑定、accept、转交 worker](assets/netty-07-startup.svg)

## 三、参数逐个说清

| 参数 | 默认 | 作用与建议 |
| --- | --- | --- |
| `SO_BACKLOG` | 系统 somaxconn（常 128/4096） | 全连接队列长度。**高并发短连接必须调大**，否则三次握手完成但 accept 没跟上会丢连接或触发对端重传 |
| `SO_REUSEADDR` | Netty 默认开 | 允许 TIME_WAIT 状态下重新 bind，重启服务必备 |
| `SO_REUSEPORT` | 关 | 多进程绑定同一端口做内核级负载均衡（需 epoll transport 或 JDK 9+ 的 NIO 支持） |
| `TCP_NODELAY` | 关（JDK 默认） | 关闭 Nagle。**延迟敏感的小包场景必开**；大批量顺序写入可以关掉换吞吐 |
| `SO_KEEPALIVE` | 关 | TCP 层保活，周期以小时计，**不能替代应用层心跳**（第 09 篇） |
| `SO_RCVBUF` / `SO_SNDBUF` | 内核自动调优 | 显式设置会关掉自动调优，且内核会翻倍；除非明确要控内存，否则别设 |
| `ALLOCATOR` | `PooledByteBufAllocator` | 第 05 篇的池化分配器 |
| `WRITE_BUFFER_WATER_MARK` | 低 32KB / 高 64KB | 写缓冲水位线，决定 `isWritable()`，是背压的抓手（第 08 篇） |
| `AUTO_READ` | `true` | 设为 false 后需手动 `channel.read()`，用于精细背压 |
| `CONNECT_TIMEOUT_MILLIS` | 30s | 仅客户端：连接建立超时 |

`TCP_NODELAY` 值得单独算一笔账：Nagle 算法会等"上一个未被 ACK 的小包"，配合对端的延迟 ACK（默认 40ms），最小的交互延迟就是 40ms 量级。对一个 RPC 调用链，这在十几次跳之后会变成肉眼可见的卡顿。**代价是包数量变多、带宽略升**——绝大多数服务端应用都应该开。

## 四、客户端 Bootstrap 的差别

```java
Bootstrap b = new Bootstrap()
        .group(workerGroup)              // 只有一个 group
        .channel(NioSocketChannel.class)
        .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 3000)   // 这里没有 childOption！
        .handler(new ChannelInitializer<SocketChannel>() {
            @Override
            protected void initChannel(SocketChannel ch) {
                ch.pipeline().addLast(new Decoder(), new ClientHandler());
            }
        });
Channel ch = b.connect("host", 8080).sync().channel();
```

客户端只有一套配置：`option` 直接作用于那条连接，`handler` 就是它的 pipeline。从服务端的视角看，容易把 `childOption` 的习惯带过来，结果参数写进了不存在的 `childOption` 方法——`Bootstrap` 压根没有这个方法，编译期就拦住了。

## 五、优雅关闭：quietPeriod 不是"等多久"

```java
boss.shutdownGracefully(0, 5, TimeUnit.SECONDS);
worker.shutdownGracefully(2, 15, TimeUnit.SECONDS).sync();
```

- **`quietPeriod`**：连续这么久**没有新任务提交**，才开始真正关闭。它不是"倒计时 2 秒就关"，而是"空转 2 秒才关"——持续有流量时它会一直被推迟，直到 `timeout` 兜底。
- **`timeout`**：上限，到了强杀。
- 返回的 `Future` 必须 `sync()`，否则主线程先结束，JVM 退出，等于没关。

真正的"优雅"只体现在一件事上：**在途的消息尽量发完、已建立的连接不被硬切**。它不负责处理业务侧的事务回滚。

## 六、和 Reactor Netty / WebFlux 的映射

如果用的是 Spring WebFlux，这些参数仍然存在，只是换了落点：

```java
@Bean
public NettyServerCustomizer nettyCustomizer() {
    return server -> server
            .option(ChannelOption.SO_BACKLOG, 1024)
            .childOption(ChannelOption.TCP_NODELAY, true)
            .doOnChannelInit((observer, channel, address) ->
                    channel.pipeline().addFirst(new MyHandler()));
}
```

`option` / `childOption` 的名字和语义完全一致，`doOnChannelInit` 等价于 `childHandler` 里往 pipeline 加 handler。**唯一要注意的是：别在 `doOnChannelInit` 里加会阻塞的 handler**，WebFlux 的整个响应式栈都建立在 EventLoop 不阻塞的前提上（专题篇会展开）。

## 七、验收清单

1. `TCP_NODELAY` 在 `childOption`，不在 `option`；
2. `SO_BACKLOG` 与压测并发量匹配，且系统 `somaxconn` 也已调大（`net.core.somaxconn`）；
3. `SO_REUSEADDR` 开启（Netty 默认已开），重启不会 `Address already in use`；
4. `WRITE_BUFFER_WATER_MARK` 有明确取值，不是默认值碰运气；
5. `shutdownGracefully(...).sync()` 真的调了，容器停机不会丢在途请求；
6. 就绪探针发真实请求，而不是看端口是否监听。

下一篇是写入侧：`write` 只是把数据放进 `ChannelOutboundBuffer`，真正的发送在 `flush`；而水位线和 `isWritable` 决定了慢消费者会不会把你的堆外内存吃光。
