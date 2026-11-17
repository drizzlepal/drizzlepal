# 编解码与粘包拆包：把字节流切成消息

> 标签：Netty、编解码、粘包

TCP 是字节流，不是消息流。这句话谁都背过，但真正把它当回事的人不多——直到某天收到一条被切成两半的 JSON，报错是 `JsonParseException: Unexpected end-of-input`，而对端信誓旦旦"我一次 write 发出去的"。

对端没错。**`write` 的边界不是对端 `read` 的边界**，中间的网卡、路由、内核缓冲区、Nagle 算法、TCP 窗口都在重新切分你的数据。拆包这件事不是"可能发生"，是"一定发生，只是频率问题"。

## 一、先理解为什么会被切

- **发送侧**：Nagle 算法会把小包攒起来合并发送（`TCP_NODELAY` 关掉它）；大包受 MSS 限制被分段。
- **传输侧**：中间设备 MTU 不同，可能触发分片。
- **接收侧**：`socket` 读缓冲区就是一个水管，`read()` 返回多少取决于当前有多少数据到了，与你发了几次无关。

于是"粘包"和"拆包"其实是同一件事的两种表现：**多条消息粘在一起一次读到，或一条消息被拆成两次读到**。解决方案只有一个方向：**在字节流里自己定义边界**。

![粘包拆包的成因与三种定界方式](assets/netty-06-framing.svg)

## 二、三种定界方式与对应的解码器

| 定界方式 | 解码器 | 适用 | 代价 |
| --- | --- | --- | --- |
| 固定长度 | `FixedLengthFrameDecoder(len)` | 定长协议、硬件指令 | 长度不匹配就无法用 |
| 分隔符 | `LineBasedFrameDecoder` / `DelimiterBasedFrameDecoder` | 文本协议、日志行 | 需要扫描分隔符；内容里不能出现分隔符 |
| 长度字段 | `LengthFieldBasedFrameDecoder` | 二进制协议主流 | 参数多，配错就出错 |

文本协议用分隔符就够，二进制协议几乎都用长度字段。下面重点说第三个——它是最常用也最容易配错的一个。

## 三、`LengthFieldBasedFrameDecoder` 的五个参数

```java
new LengthFieldBasedFrameDecoder(
        1024 * 1024,   // maxFrameLength   一个包最大多少字节，超了抛 TooLongFrameException
        0,             // lengthFieldOffset 长度字段在第几个字节开始
        4,             // lengthFieldLength 长度字段本身占几个字节
        0,             // lengthAdjustment  长度字段的值 + 这个数 = 剩余包体长度
        4              // initialBytesToStrip 交给下游前丢掉开头几个字节（通常就是长度字段本身）
);
```

参数之所以难，是因为协议设计有四种常见摆法，`lengthAdjustment` 的取值各不相同：

```text
① 只有长度 + 包体：[len(4)][body]                adjustment=0,   strip=4
② 长度 + 版本 + 包体：  [len(4)][ver(1)][body]      adjustment=-1,  strip=4
③ 魔数 + 长度 + 包体：  [magic(2)][len(4)][body]    adjustment=-2,  strip=6
④ 长度含自身：          [len(4)][body]  len=4+body  adjustment=-4,  strip=4
```

记一个式子是够用的：**`body 长度 = lengthFieldValue + lengthAdjustment`**，其中 `lengthFieldValue` 是长度字段里读到的数，原文里"剩余字节数"到底含不含长度字段自身、含不含前置的魔数/版本，全靠 `adjustment` 修正。`negative` 的 adjustment 不是玄学，就是在减去长度字段之后多余读到的头部字节。

![四种常见头部摆法与参数取值](assets/netty-06-lengthfield.svg)

调试技巧：先拿一个真实报文，`xxd` 看出头部结构，再对着上表选 `offset` / `adjustment` / `strip`。**不要凭猜**——配错的典型表现是"第一条正常，第二条开始错位"。

## 四、`ByteToMessageDecoder` 的工作方式

自定义解码器都继承它，核心是两个方法：`decode(ctx, in, out)` 和内部的 cumulation（累积缓冲区）。

```java
public final class MyDecoder extends ByteToMessageDecoder {
    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) {
        if (in.readableBytes() < 4) {
            return;                    // 不够一个头，等下次数据到再解
        }
        in.markReaderIndex();
        int len = in.readInt();
        if (in.readableBytes() < len) {
            in.resetReaderIndex();     // 包体不全，回退，等下次
            return;
        }
        ByteBuf body = in.readSlice(len);
        out.add(parse(body));
    }
}
```

四个必须知道的机制：

1. **`decode` 会被循环调用**，直到 `in` 不可读或你不再消费。所以一次只解一个包是正确写法，不必自己 `while`。
2. **读够才消费**。`readableBytes()` 不够就 `return`（不要碰 readerIndex），或用 `markReaderIndex` / `resetReaderIndex` 回退。忘记回退的后果是包体被吞掉一段，后续全部错位。
3. **cumulation 是自动的**。半个包留在累积缓冲区里，等下一批字节到达自动拼起来。这也意味着**一次半包会在内存里驻留**，`maxFrameLength` 就是防这个的闸门，不要设成 512MB。
4. **`out` 里放的是对象**，`in` 的释放由框架负责——你自己 `release` 会 double free。

`ReplayingDecoder` 是 `ByteToMessageDecoder` 的语法糖：它用异常来回放 `decode`，让你写 `in.readInt()` 时不用担心字节不够。代价是慢（每次回放要重跑前面的读操作），只在协议复杂、自己算长度很痛苦时才值得。

## 五、编码器与顺序

```java
pipeline.addLast(new LengthFieldPrepender(4));       // 给包体补长度头（出站）
pipeline.addLast(new LengthFieldBasedFrameDecoder(...)); // 入站解帧
```

`MessageToByteEncoder<I>` 用泛型做类型匹配：只有 `msg instanceof I` 才处理，其余的 `ctx.write` 原样往后传。所以两个编码器叠在一起时，靠类型区分，不靠顺序猜测——但仍要注意：**编码器越靠近 `addLast` 尾部，写出时越先执行**（第 04 篇讲过链表方向）。

## 六、序列化选型

| 方案 | 体积 | 速度 | 跨语言 | 适合 |
| --- | --- | --- | --- | --- |
| Protobuf | 小 | 快 | 好 | 服务间 RPC、移动端 |
| JSON | 大 | 中 | 极好 | 调试友好、对外 API |
| Hessian | 中 | 中 | Java 生态 | 老 Dubbo 体系 |
| Kryo | 小 | 很快 | 差（Java） | 内部缓存、单语言 |
| 自定义二进制 | 最小 | 最快 | 无 | 协议固定、追求极致 |

选型真正的影响不是"快多少"，而是**向后兼容策略**：Protobuf 加字段安全，JSON 加字段安全，而 Java 原生序列化改个字段就可能 `serialVersionUID` 不匹配。**跨版本演进能力比吞吐更重要**，这是很多团队踩过之后才改的结论。

## 七、线上几类典型故障

- **「第一条正常，之后全乱」**：`lengthAdjustment` 或 `initialBytesToStrip` 配错，第一次读的长度刚好蒙对，后续累积错位。
- **「偶发 `TooLongFrameException`」**：`maxFrameLength` 小于真实最大包（例如文件上传场景忘了调大），或协议被中间设备改写。
- **「内存缓慢上涨」**：半包长期驻留 + `maxFrameLength` 设得过大，攻击者发个 900MB 的头部声明就能让你先分配再拒绝。
- **「JSON 解析时不时失败」**：用了 `DelimiterBasedFrameDecoder` 但消息体里含分隔符，被提前切断。

排查顺序：`xxd` 看原始字节 → 确认定界方式 → 核对四个参数 → 在 `decode` 入口打一行 `readableBytes()` 日志。基本前三步就能定位。

下一篇讲启动装配。解码器、线程池、缓冲区参数最终都要在 `ServerBootstrap` 那一串链式调用里落位，而 `option` 与 `childOption` 放错层是新手最常见的静默失败。
