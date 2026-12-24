# 分布式锁实战：Redis 与 ZooKeeper 的原理、死锁与 CAP 取舍

> 归档自 `drizzlepal-tech-blog` | 标签：分布式、分布式锁、Redis、Redisson、ZooKeeper、CAP

单机并发工具只能保护同一 JVM 里的线程，多实例部署需要分布式锁。本文讲 Redis 分布式锁的最小正确实现与常见错误、Redisson 可重入和看门狗、Redis 锁丢失与 RedLock、ZooKeeper 锁实现与 CAP 取舍、死锁自愈与盲区，以及 fencing token 作为最后防线。

系列：Java 并发（JUC）系列 · 第 6 篇（从单机并发走向分布式）

说明：本文的 Redis、ZooKeeper 示例代码依赖外部服务，是参考写法，未在本文环境里运行；Redisson、Curator 的 API 与版本相关，以官方文档为准。

## 一、分布式锁要满足什么

| 要求 | 含义 |
|------|------|
| 互斥 | 任意时刻只有一个客户端持有 |
| 不死锁 | 持有者宕机，锁最终能被释放 |
| 只能释放自己的锁 | 不会误删别人的锁 |
| 原子 | 加锁、解锁的判断与动作不可分割 |
| 可重入（常需要） | 同一线程可重复获取 |
| 高可用 | 锁服务本身不能成为单点 |

## 二、Redis 基础实现

### 1. 加锁：一条命令

```text
SET lock:order:1001 <唯一标识> NX PX 30000
```

| 参数 | 作用 |
|------|------|
| NX | key 不存在才设置成功，保证互斥（Redis 命令串行执行，并发请求中只有一个成功） |
| PX 30000 | 过期时间，防止持有者宕机导致永远不释放 |
| value 用唯一标识（UUID + 线程 ID） | 标记持有者，解锁时校验 |

![Redis 基础加锁解锁流程 SET NX PX + Lua 脚本](assets/dl-01-redis-lock-flow.drawio.svg)

常见错误：先 SETNX 再 EXPIRE。两步不是原子的，中间宕机会留下一把永不过期的锁，是最典型的死锁来源。

### 2. 解锁：必须用 Lua 脚本

```lua
if redis.call('get', KEYS[1]) == ARGV[1] then
    return redis.call('del', KEYS[1])
else
    return 0
end
```

先判断 value 是不是自己的再删除，且「判断 + 删除」要原子。如果直接 DEL，会误删别人的锁：A 的锁过期后被 B 拿到，A 执行完再 DEL，就把 B 的锁删了。

### 3. Spring Data Redis 写法（参考）

```java
private static final DefaultRedisScript<Long> UNLOCK = new DefaultRedisScript<>(
    "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
    Long.class);

boolean tryLock(String key, String token, long ttlMs) {
    return Boolean.TRUE.equals(
        redisTemplate.opsForValue().setIfAbsent(key, token, ttlMs, TimeUnit.MILLISECONDS));
}

void unlock(String key, String token) {
    redisTemplate.execute(UNLOCK, List.of(key), token);
}

// 使用
String token = UUID.randomUUID().toString();
if (tryLock("lock:order:1001", token, 30_000)) {
    try {
        // 业务逻辑
    } finally {
        unlock("lock:order:1001", token);        // 一定放在 finally，且校验持有者
    }
}
```

### 4. 基础方案的问题

| 问题 | 说明 | 解决 |
|------|------|------|
| 业务超时、锁提前过期 | 业务没跑完锁就没了，别人拿到锁，互斥被破坏 | 看门狗自动续期 |
| 不可重入 | 同一线程再次加锁失败 | Hash 记录持有线程与重入次数 |
| 获取失败只能自旋 | 浪费 CPU | 发布订阅等待释放通知 |
| 主从切换丢锁 | 见第四节 | RedLock，或接受风险，或改用 ZooKeeper、etcd |
| GC 停顿、时钟漂移 | 锁已过期，客户端仍以为自己持有 | 业务侧加 fencing token 校验 |

## 三、Redisson：把这些问题封装好

```java
RLock lock = redissonClient.getLock("lock:order:1001");
// 不传 leaseTime：启用看门狗，默认 30 秒过期，每 10 秒自动续期
if (lock.tryLock(3, TimeUnit.SECONDS)) {         // 最多等 3 秒
    try {
        // 业务逻辑
    } finally {
        if (lock.isHeldByCurrentThread()) {
            lock.unlock();
        }
    }
}
```

### 1. 可重入：Hash 结构

加锁用 Lua 脚本，锁 key 是一个 Hash：

- key 不存在 → 创建 Hash：field = 「客户端 ID:线程 ID」，value = 重入次数 1，并设置过期时间
- key 存在且是自己 → 重入次数 + 1，刷新过期时间
- 否则 → 返回锁的剩余 TTL（说明被别人持有）

解锁时计数减 1，减到 0 才真正删除 key。

### 2. 看门狗（Watchdog）

只有不指定 leaseTime 时才启动，锁默认过期时间 30 秒（lockWatchdogTimeout），加锁成功后每约 10 秒（1/3 过期时间）自动续期到 30 秒。持有者进程宕机，续期停止，锁最多再存活 30 秒就过期，既不死锁，又避免了「业务没执行完锁就丢」。指定了 leaseTime 就不续期，到点直接释放。

![Redisson 看门狗机制 每 10 秒自动续期](assets/dl-02-redisson-watchdog.drawio.svg)

### 3. 等待机制：发布订阅

加锁失败时返回锁的剩余 TTL，客户端订阅这把锁对应的频道，持有者解锁时 PUBLISH 通知，等待者被唤醒后再次尝试；如果等待超过 TTL 仍没收到通知，也会自行重试。比无休止自旋省资源得多。

### 4. 读写锁与信号量（共享锁）

Redis 本身没有内置的「锁」类型，但 Redisson 在其之上提供了共享锁能力：

| 工具 | 说明 |
|------|------|
| RReadWriteLock | 读锁共享、写锁独占，读读不互斥，读写、写写互斥 |
| RSemaphore | 分布式信号量，限制跨实例的全局并发数 |
| RPermitExpirableSemaphore | 许可带租约，持有者宕机后许可自动归还 |
| RCountDownLatch | 分布式计数门闩 |

自己实现共享锁时，计数型（INCR 加 Lua）有「持有者宕机后许可泄漏」的问题；用 ZSet 存持有者（score 为到期时间），加锁前先清理已过期的持有者，更可靠。

读写锁适合「多实例共享同一份数据、读远多于写、写入时不能让读者看到半成品」的场景（缓存重建、规则热更新、多 key 联合更新）；但很多场景用「TTL + 版本号 + 整体替换」更简单可靠：写入完整的新版本数据，再原子切换一个指针，读者完全无锁。

## 四、Redis 锁为什么不是 CP

CP 的要求是：发生分区或故障时，宁可拒绝服务，也不能让两个客户端同时认为自己持有锁。Redis 不是这样设计的：

- 主从复制是异步的：主节点写入锁就返回成功，不等从节点确认。
- 故障转移优先保证可用：主节点宕机后，哨兵或 Cluster 尽快把从节点提升为主，还没同步过去的锁就丢了。
- 网络分区时旧主可能继续接受写入：被隔离的旧主在被判定下线前仍会接受加锁请求。

客户端 A 在主节点加锁成功 → 还没同步给从节点 → 主节点宕机 → 从节点升主（没有这把锁）→ 客户端 B 加锁成功 → A、B 同时持锁。

![Redis 主从切换丢锁 异步复制 故障转移](assets/dl-04-redis-failover-lose-lock.drawio.svg)

这是用一致性换来的高性能与高可用，不是实现上的 bug。

| 补救手段 | 作用 | 为什么仍不是 CP |
|----------|------|-----------------|
| WAIT numreplicas timeout | 等待指定数量的从节点确认再返回 | 只降低丢失概率，官方文档说明它不保证强一致，故障转移时仍可能选出没收到该写入的从节点 |
| RedLock | 向多个独立节点加锁，多数成功（≥ N/2+1）且耗时小于锁有效期才算成功 | 依赖时钟和超时假设，GC 停顿、时钟跳变、网络延迟下仍可能出问题，部署运维成本也高 |
| Redis Cluster | 分片加副本 | 同样是异步复制，官方文档说明不保证强一致 |
| 单节点 Redis | 没有复制就没有丢锁问题 | 没有高可用，节点挂了锁服务整个不可用 |

另外还有一类与 CAP 无关的问题：即使 Redis 没有任何故障，锁也可能提前失效。持有者因 GC 停顿、网络卡顿超过锁的过期时间，锁被别人拿走，原持有者恢复后并不知情。这是租约式锁的通病，ZooKeeper 的会话超时也一样。

## 五、ZooKeeper 实现分布式锁

### 1. 用到的三个特性

| 特性 | 作用 |
|------|------|
| 临时节点（Ephemeral） | 客户端会话断开或超时，节点自动删除，防止死锁 |
| 顺序节点（Sequential） | 创建节点时自动追加递增序号，用来排队 |
| Watcher 监听 | 节点变化时通知客户端，避免空转轮询 |

### 2. 加锁流程

1. 在锁目录下创建临时顺序节点：`/locks/order_1001/lock-0000000003`
2. 获取目录下所有子节点，按序号排序
3. 自己是序号最小的吗？
   - 是 → 获取锁成功
   - 否 → 只监听比自己小的「前一个节点」
4. 前一个节点被删除（释放锁或宕机）→ 收到通知 → 重新执行 2、3
5. 释放锁：删除自己创建的节点（会话断开也会自动删除）

![ZooKeeper 加锁流程 临时顺序节点 监听前一个节点](assets/dl-03-zookeeper-lock.drawio.svg)

只监听前一个节点，而不是所有节点：如果大家都监听最小节点，它释放时所有等待者都被唤醒，只有一个能拿到锁，其余白白竞争（惊群效应）。只监听前一个节点，每次释放只唤醒一个，形成一条公平的等待链。

### 3. Curator 写法（参考）

```java
CuratorFramework client = CuratorFrameworkFactory.newClient(
        "zk1:2181,zk2:2181,zk3:2181", new ExponentialBackoffRetry(1000, 3));
client.start();

InterProcessMutex lock = new InterProcessMutex(client, "/locks/order_1001");
if (lock.acquire(3, TimeUnit.SECONDS)) {       // 最多等 3 秒
    try {
        // 业务逻辑
    } finally {
        lock.release();
    }
}
```

`InterProcessMutex` 是可重入锁，用线程维度的计数记录重入次数。还提供读写锁、多锁、信号量等。锁天然公平（按序号排队，先来先得）。不需要自己设置过期时间：持有者宕机后会话超时，临时节点被删除，锁自动释放。续期靠心跳：客户端和 ZooKeeper 之间一直保持心跳，只要客户端活着，会话就不会过期。

## 六、CAP：为什么 ZooKeeper 偏 CP，Redis 偏 AP

分区（P）无法避免，实际是在一致性（C）和可用性（A）之间取舍。

| 对比项 | ZooKeeper | Redis |
|--------|-----------|-------|
| 数据复制 | ZAB 协议，多数派确认后才算提交 | 主从异步复制 |
| 主节点故障 | 重新选举，选举期间不对外提供写服务；已提交的锁不丢 | 快速切换，可能丢锁 |
| 网络分区 | 少数派一侧无法选出 Leader，拒绝写入 | 旧主可能仍接受写入 |
| 取向 | 偏 CP | 偏 AP |
| 性能 | 较低（写需多数派确认，加解锁要创建删除节点） | 高（内存、单命令） |

![CAP 取舍 ZooKeeper 偏 CP Redis 偏 AP](assets/dl-05-cap-comparison.drawio.svg)

需要说明：CAP 是粗略的分类，ZooKeeper 和 Redis 都不是严格意义上的纯 CP 或纯 AP，这里说的是设计取向；「Redisson 偏 AP」也不严谨，Redisson 只是客户端封装，一致性特性由底层 Redis 决定。

另外，ZooKeeper 的读默认不是线性一致的（Follower 可能返回稍旧的数据，需要 sync()），但锁的核心依赖的是写和监听通知，这部分是强一致的。

## 七、死锁：两者怎么自愈，还剩哪些盲区

### 1. 持有者宕机：都能自愈

| | ZooKeeper | Redisson |
|--|-----------|----------|
| 机制 | 会话超时 → 临时节点自动删除 → 下一个节点被唤醒 | 看门狗停止续期 → key 到期（默认 ≤ 30 秒）→ 其他客户端可加锁 |
| 自愈时间 | ≤ sessionTimeout | ≤ 看门狗超时（默认 30 秒）或 leaseTime |
| 是否需要业务设置过期时间 | 不需要 | 不指定则用看门狗，也可指定 leaseTime |

### 2. 共同的盲区：进程活着，但业务卡死

ZooKeeper 的心跳和 Redisson 的续期，都与业务线程无关：业务线程死循环或一直阻塞，心跳、续期照常进行，锁永远不会释放。

应对：

- 业务逻辑设置超时与中断（调用外部服务设超时，`Future.get(timeout)`）。
- Redisson 可显式指定 `leaseTime`，用有限租期兜底，代价是业务超时后锁会提前释放，需要配合 fencing token 或数据库乐观锁。
- 监控锁持有时长，超过阈值告警、人工介入（ZooKeeper 可删节点，Redis 可 DEL key）。
- 持锁期间不要做慢操作（远程调用、大批量处理、等待用户输入）。

### 3. 反例（真实的死锁来源）

- 自己写 SETNX 再 EXPIRE，不原子，留下永不过期的锁。
- 解锁没放在 `finally`，业务抛异常时没释放（看门狗存在时，进程还活着就会一直续期，锁永远不释放）。
- 多把锁加锁顺序不一致，互相等待；用不带超时的 `lock()` 无限等待。应使用 `tryLock(waitTime, ...)`、固定加锁顺序。
- 把任务丢给线程池，在另一个线程里再加同一把锁：锁按线程判断持有者，会被当成别人而阻塞。

## 八、fencing token：真正的最后防线

即使 ZooKeeper 也有「会话超时后原客户端不知情」的问题（GC 停顿、网络抖动超过 `sessionTimeout`）。更稳妥的做法是 fencing token：

1. 每次获取锁时，同时得到一个单调递增的令牌（ZooKeeper 可用节点序号或 zxid）
2. 写资源时带上令牌
3. 资源方拒绝比「已处理过的令牌」更小的请求

→ 即使旧持有者因 GC 停顿，锁已过期还在继续操作，也会被资源方拦下。

落地时可以直接用数据库的乐观锁版本号、唯一键达到同样的效果：

```sql
UPDATE stock SET num = num - 1, version = version + 1
WHERE sku = ? AND version = ? AND num > 0;     -- 影响行数为 0 说明被别人改过，放弃
```

![fencing token 机制 单调递增令牌 资源方校验](assets/dl-06-fencing-token.drawio.svg)

结论：分布式锁不能保证绝对安全，关键数据的最后一道防线要放在资源本身（唯一约束、版本号、条件更新），并让业务操作幂等。

## 九、怎么选

| 场景 | 选择 |
|------|------|
| 高并发、对性能敏感，可容忍极端情况下偶发丢锁，业务有幂等或数据库兜底 | Redis（Redisson） |
| 互斥性要求极高，如选主、关键资源独占，不能容忍同时持锁 | ZooKeeper（或 etcd） |
| 锁竞争不激烈，系统已经在用 ZooKeeper | ZooKeeper |
| 不想额外维护 ZooKeeper | Redis + 数据库唯一键或乐观锁兜底 |

## 十、最佳实践清单

- 锁粒度要小：key 带上业务标识（如订单号），不要用全局大锁。
- 加锁用 `tryLock` 并设置等待上限，不要无限等待。
- 解锁放在 `finally`，并校验持有者。
- 评估业务最长耗时：用看门狗时业务要有自己的超时控制；指定 `leaseTime` 时留够余量。
- 业务幂等 + 数据库兜底，不要只依赖锁。
- ZooKeeper 监听连接状态，收到 `SUSPENDED`、`LOST` 时业务应立刻中止对共享资源的操作。
- 监控锁的持有时间与等待时间。
- 能不用锁就不用：很多场景用条件更新（`UPDATE ... WHERE num > 0`）、唯一键、消息队列串行化就够了。

## 小结

- Redis 锁的最小正确实现：`SET key token NX PX ttl` 加锁，Lua 脚本校验 token 后删除解锁；Redisson 在此基础上用 Hash 实现可重入、看门狗续期（仅在不指定 `leaseTime` 时）、发布订阅等待。
- Redis 主从异步复制，故障转移可能丢锁，偏 AP；WAIT 和 RedLock 只能降低风险，不能提供 CP 级别的保证。
- ZooKeeper 用临时顺序节点 + 监听前一个节点，会话断开节点自动删除；写入走 ZAB 多数派确认，偏 CP，代价是性能较低、选举期间不可写。
- 持有者宕机两者都能自愈；进程存活但业务卡死两者都救不了，要靠业务超时、持有时长监控。
- 关键数据的最后一道防线在资源本身：fencing token、版本号、唯一键、幂等。
