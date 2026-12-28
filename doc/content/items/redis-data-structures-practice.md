# Redis 实战：九种数据结构的业务场景与使用技巧

> 归档自 `drizzlepal-tech-blog` | 标签：Redis、缓存、数据结构、实战

缓存、排行榜、签到、附近门店和轻量消息队列都能用 Redis 实现，难点在于选对数据结构并把边界处理清楚。本文按九种核心结构拆解典型场景、命令与避坑，文中的命令以 Redis 7.x 通用语法为准，落地前可用 `COMMAND INFO` 确认云托管版本是否支持。

## 一、先看全貌：九种结构各管什么

Redis 的“数据结构”并不只是保存数据的容器，它还决定了命令复杂度、内存占用和并发语义。一个签到功能用 String 拼接日期也能做，但一个月 31 天的状态用 31 个 bit 表示，内存和统计方式完全不同；一个排行榜用数据库 `ORDER BY` 也能查，但 Redis Sorted Set 直接把排序和范围读取做成了 O(log N) 的操作。

![Redis 九种核心数据结构与典型业务场景总览](assets/rds-01-structure-map.drawio.svg)

| 结构 | 数据模型 | 典型场景 | 主要边界 |
|------|---------|---------|---------|
| String | 字符串、整数或二进制值 | 对象缓存、计数器、分布式锁、限流 | 大 value 占用带宽；计数器受 64 位有符号整数范围限制 |
| Hash | 字段到值的映射 | 用户属性、购物车、聚合计数 | 大 Hash 的全量读取代价高；字段级 TTL 依赖较新版本 |
| List | 有序、可重复的双向列表 | 简单队列、时间线、最新 N 条列表 | 中间元素访问是 O(N)；没有消费组和 ACK |
| Set | 无序、不重复的集合 | 去重、标签关系、抽奖 | 大集合的交并差会阻塞；内存随成员数线性增长 |
| Sorted Set | 带 score 的有序集合 | 排行榜、延时队列、滑动窗口限流、范围查询 | score 是 double；同分时按 member 字典序排序 |
| Bitmap | 按 bit 偏移读写的位数组 | 签到、布尔状态、活跃留存统计 | 最大 offset 决定内存占用；全量统计命令是 O(N) |
| HyperLogLog | 基数估算结构 | UV、独立设备数、独立关键词数 | 只给近似值，不能判断成员是否存在，也不能删单个元素 |
| GEO | 基于 Sorted Set 的地理索引 | 附近门店、可用司机、范围搜索 | 只负责范围候选查询，不直接产生电子围栏事件 |
| Stream | 追加日志加消费组 | 轻量消息队列、事件分发、消费组重试 | 至少一次投递，业务侧必须幂等；缺少完整死信和延迟重试能力 |

选型时先看数据形状：单值、字段映射、列表、去重集合、带权排序、位状态、基数估算、地理位置还是事件流。再看操作是单条读写、范围查询、交并差还是批量估算，最后确认一致性和规模边界。九种结构可以组合使用，但不要期待一种结构同时解决存储、排序、去重和可靠投递。

在进入具体场景之前，有三条通用习惯值得先定下来：

- key 使用稳定的命名空间，例如 `业务:对象:ID`，如 `user:1001:profile`、`rank:2026-12-28`、`cart:1001`。同一业务的多 key 操作如果在 Cluster 中执行，用 `{user:1001}` 这样的 hash tag 保证落在同一个槽。
- 缓存类 key 必须设置 TTL，并在过期时间上加入随机抖动；不要用 `KEYS *` 遍历线上实例，改用 `SCAN cursor MATCH pattern COUNT 100`，删除大 key 用 `UNLINK` 交给后台线程。
- 需要“读后写”原子性的逻辑，用短小的 Lua 脚本、`SET ... NX` 或合适的数据结构命令完成，不要在应用层拆成多条命令再假设它们原子。Lua 脚本会阻塞主线程，逻辑要短，批量数量要有上限。

## 二、String：缓存、计数器、分布式锁与限流

String 是最简单的结构，也是使用面最广的结构。它保存字节串，也能被当作整数执行 `INCR`、`DECR`，还能承载序列化后的 JSON、protobuf 或压缩数据。简单带来了灵活，也带来了“什么数据都往一个 key 里塞”的问题。

### 2.1 对象缓存与 Cache Aside

对象缓存通常采用 Cache Aside 模式：应用先读 Redis，命中就返回；未命中再查数据库，把结果回填缓存并设置 TTL；更新数据时先写数据库，再删除缓存。

```bash
# 读缓存
GET user:1001:profile

# 未命中：查询数据库后回填，过期时间加随机抖动
SET user:1001:profile '{"name":"Li Lei","level":3}' EX 318

# 更新：先提交数据库，再删除缓存
DEL user:1001:profile
```

![String 缓存的 Cache Aside 读写路径与一致性边界](assets/rds-02-cache-aside.drawio.svg)

TTL 不要统一设成 300 秒。大批热点 key 同时写入、同时过期，流量会整批打到数据库，形成缓存雪崩。常见做法是基础 TTL 加一个随机偏移，例如 `300 + random(0, 60)` 秒。更新数据库后删除缓存失败时，TTL 是最后一道兜底；对一致性要求更高的数据，可以订阅 binlog/CDC 做缓存失效，或者在缓存值里带版本号，读取时校验版本，不要只依赖“延迟双删”这一种技巧。

缓存穿透指查询不存在的数据，缓存和数据库都没有结果，请求每次都落到数据库。可以在缓存中写入一个短 TTL 的空值标记，或者在入口加参数校验和布隆过滤器。缓存击穿指单个热点 key 过期瞬间被大量并发回源，常用互斥重建（只让一个请求回源，其余等待或返回旧值）或逻辑过期来缓解。这些问题在第十一节还会展开。

### 2.2 计数器、库存与幂等标记

`INCR` 返回自增后的值，单条命令原子执行，适合文章阅读量、接口调用次数、点赞数等允许最终一致的统计。

```bash
INCR article:1001:views
INCRBY article:1001:likes 1
DECRBY stock:sku:200012 2
```

库存扣减不能只靠先 `GET` 再 `DECRBY`，两个请求可能同时读到库存为 1，然后都执行扣减，造成超卖。把校验和扣减放进一个 Lua 脚本：

```lua
-- KEYS[1] = stock:sku:200012，ARGV[1] = 扣减数量
local left = tonumber(redis.call('GET', KEYS[1]) or '0')
local qty = tonumber(ARGV[1])
if left < qty then
  return -1
end
redis.call('DECRBY', KEYS[1], qty)
return left - qty
```

这段脚本保证 Redis 内部不会超卖，但库存的最终事实仍然应该落到数据库或订单系统里。Redis 重启、主从切换丢写或业务回滚都需要补偿，比较稳妥的做法是 Redis 抗热点流量、数据库做最终扣减与对账，或者使用带事务消息的下单链路。

幂等标记也可以放在 String 上。用 `SET key value NX EX` 一条命令同时完成“不存在才写入”和设置过期，避免 `SETNX` 后再 `EXPIRE` 之间进程崩溃留下永久 key：

```bash
SET idem:order:1001 1 NX EX 600
```

返回 `OK` 表示第一次处理，返回 `nil` 表示请求重复。注意幂等 key 的 TTL 要覆盖业务重试窗口，处理失败时是否删除 key 取决于业务语义，盲目删除会让重复请求重新穿透。

### 2.3 分布式锁

Redis 分布式锁常见写法是 `SET key token NX PX ttl`。`token` 必须唯一标识持有者，解锁时先比较 token 再删除，避免锁过期后误删其他客户端新加的锁。

```bash
SET lock:order:1001 token-uuid NX PX 30000
```

解锁用 Lua 把比较和删除合成一次原子操作：

```lua
-- KEYS[1] = 锁的 key，ARGV[1] = 客户端持有的 token
if redis.call('GET', KEYS[1]) == ARGV[1] then
  return redis.call('DEL', KEYS[1])
end
return 0
```

这里有几个经常被忽略的边界。业务执行时间可能超过 30 秒，锁提前过期后另一个客户端进入临界区，需要续期机制（watchdog）或者把临界区拆短；续期逻辑要处理网络抖动和客户端暂停。Redis 主从复制是异步的，主节点故障切换到副本时，刚写入的锁可能丢失，因此核心交易不能只把“拿到锁”当成安全正确性的唯一证明，最好再叠加数据库唯一约束、状态机或 fencing token 等幂等校验。

### 2.4 固定窗口限流

用 String 做固定窗口限流很直接：以用户和时间窗口拼出 key，第一次请求时自增并设置过期，后续请求继续自增，超过阈值就拒绝。

```lua
-- KEYS[1] = rate:login:1001:202612281430，ARGV[1] = 窗口秒数
local n = redis.call('INCR', KEYS[1])
if n == 1 then
  redis.call('EXPIRE', KEYS[1], ARGV[1])
end
return n
```

`INCR` 和 `EXPIRE` 必须放在同一个 Lua 脚本里。分成两条命令执行时，若第一次自增后进程异常或网络超时，key 可能一直没有过期时间。固定窗口的另一个问题是边界突刺：窗口按自然分钟切分时，用户在 10:00:59 和 10:01:01 各发一批请求，两批都能通过，但实际 2 秒内通过了接近 2 倍阈值。对平滑限流有要求的场景，可以用 Sorted Set 做滑动窗口，或者使用令牌桶算法。

### 2.5 String 使用技巧

- 缓存 value 控制在合理大小，常见建议是几十 KB 以内，避免大 JSON 占用网络、序列化和慢查询时间；大对象拆分字段或改存 Hash。
- 需要原子语义时优先使用原生命令，例如 `SET ... NX PX`、`INCRBY`、`SETRANGE`；多个操作组合时使用短 Lua 脚本。
- `INCR` 的值是有符号 64 位整数，超出范围会报错；把 Redis 自增 ID 当数据库主键前，要评估持久化配置和主从切换丢号、重号的风险。
- 热点 key 可以加本地缓存、把计数按时间片拆分再用离线任务汇总，不要把所有写压到一个 String 上。

## 三、Hash：对象字段、购物车与聚合计数

Hash 把多个字段放在同一个 key 下，适合“读多字段、改少字段”或“按字段独立计数”的对象。相比于把整个对象序列化成 String，Hash 的 `HSET`、`HGET`、`HINCRBY` 可以只操作需要的字段，不必每次读写整个 JSON。

### 3.1 用户属性与局部更新

用户资料、配置项、商品扩展属性都适合使用 Hash。元素少且值较小时，Redis 会使用 listpack 这类紧凑编码，比给每个字段单独建一个 String key 更省内存；具体何时从紧凑编码转成哈希表，取决于 `hash-max-listpack-entries` 和 `hash-max-listpack-value` 配置，旧版本中对应配置名是 `hash-max-ziplist-*`。

```bash
HSET user:1001:profile name "Li Lei" level 3 city "Shanghai"
HGET user:1001:profile level
HMGET user:1001:profile name city
HSET user:1001:profile level 4
HDEL user:1001:profile city
HINCRBY user:1001:stats login_days 1
```

一个字段一个字段地 `HGET` 仍然会产生多次网络往返，能合并时用 `HMGET`，批量写入用 `HSET key field value [field value ...]`，或者用 pipeline 打包。读取整个对象可以用 `HGETALL`，但它要求先把所有字段拉回客户端，Hash 变大后网络和主线程开销都会上升，线上大 Hash 应改用 `HSCAN key cursor MATCH pattern COUNT 100` 分批读取。

过期时间需要特别留意。常见版本（如 7.0、7.2）的 `EXPIRE` 只作用于整个 Hash key，不能单独给某个字段设置过期时间；Redis 7.4 起提供了 `HEXPIRE`、`HTTL`、`HPERSIST` 等字段级过期命令，但云托管环境未必已经支持。低版本要做字段级过期，可以在字段值里编码过期时间，读取时判断，或者把需要不同生命周期的字段拆成不同 key。

### 3.2 购物车

购物车天然是“用户 ID → SKU → 数量”的映射，Hash 的字段名存 SKU，字段值存数量，增减数量用 `HINCRBY` 一步完成。

```bash
HINCRBY cart:1001 200012 1
HINCRBY cart:1001 200012 -1
HGETALL cart:1001
HDEL cart:1001 200012
EXPIRE cart:1001 2592000
```

![Hash 购物车：按 SKU 字段增减数量，整 key 设置过期时间](assets/rds-03-hash-cart.drawio.svg)

减到 0 时是否保留字段要看业务约定。保留数量为 0 的字段会让 Hash 慢慢变大，通常的做法是用 Lua 在减到 0 后执行 `HDEL`，或者读取时过滤 0 值并在后续写入中清理。更关键的是购物车只记录用户意向，结算时必须重新校验价格、库存、限购和优惠，不能把 Redis 里的数量当成已锁定的库存。

### 3.3 聚合计数与分桶

Hash 也经常用来做按维度聚合的计数器，例如一个页面下按来源渠道统计点击次数，字段名是渠道，字段值是次数。字段多时按日期或业务 ID 分桶，避免一个 Hash 长到几万个字段。

```bash
HINCRBY stats:page:home:20261228 pv:direct 1
HINCRBY stats:page:home:20261228 pv:search 1
HSCAN stats:page:home:20261228 0 MATCH pv:* COUNT 100
```

`HINCRBY` 只保证单个字段的增减原子，多个字段之间的“先检查再更新”仍然需要 Lua 或事务脚本。和 String 一样，Hash 的字段和 value 也受紧凑编码阈值影响，字段名过长、value 过大都会让内存上升。

### 3.4 Hash 使用技巧

- 字段少、需要部分更新的对象用 Hash；需要整体 TTL、整对象读取或复杂嵌套结构时，JSON String 可能更直接。
- 避免对线上大 Hash 执行 `HGETALL`、`HKEYS`、`HVALS`，用 `HSCAN` 或只取需要的 `HMGET`。
- 不同生命周期的字段不要硬塞进同一个 Hash；低版本没有字段级 TTL，要么在值里带过期时间，要么拆 key。
- 大 Hash 会变成 big key，删除时用 `UNLINK`，并监控字段数量和总内存。

## 四、List：轻量队列与最新列表

List 是有序、可重复的双向列表，支持 `LPUSH`、`RPUSH`、`LPOP`、`RPOP`、`LRANGE`、`LTRIM` 等操作。它既可以当栈，也可以当队列，还可以保留最近 N 条记录。

### 4.1 用 ready / processing 两个列表做简单队列

列表当队列时，生产者从一端写入，消费者从另一端阻塞读取，保证先入先出。只用一个 `LPUSH` + `BRPOP` 虽然简单，但消费者弹出任务后进程崩溃，任务就永久丢失。为了让消息在消费期间不丢，实践中常用两个列表：`ready` 存待消费任务，`processing` 存正在处理的任务。

```bash
# 生产者投递任务
LPUSH q:mail:ready '{"id":"m-1","to":"a@example.com"}'

# 消费者从 ready 取出，同时原子放入 processing
BLMOVE q:mail:ready q:mail:processing RIGHT LEFT 5

# 业务处理成功后，从 processing 移除
LREM q:mail:processing 1 '{"id":"m-1","to":"a@example.com"}'
```

![List 轻量队列：BLMOVE 移入 processing 列表，成功后 LREM 确认](assets/rds-04-list-queue.drawio.svg)

`BLMOVE` 是 Redis 6.2 引入的命令，旧版可以使用已弃用的 `BRPOPLPUSH`。`BLMOVE` 的最后一个参数是阻塞超时秒数，超时返回 `nil`，适合让消费线程在没有任务时挂起而不空转。`LREM` 按元素值删除，如果多个任务内容相同会误删，因此生产环境通常存任务 ID 而不是完整 payload，任务详情放 Hash 中按 ID 取，或者改成 Lua 按唯一 ID 删除。

这套方案解决了“弹出即丢”的一部分问题，但还没有解决自动重试和消费确认：进程崩溃后任务会留在 `processing`，需要额外的巡检任务扫描超时记录并把它们移回 `ready`；业务处理还可能重复执行，必须保证幂等。需要消费组、pending 列表、超时认领、多消费者负载均衡时，直接用 Stream 或 Kafka、RocketMQ，不要自己在一个 List 上重造完整的 MQ 语义。

### 4.2 时间线与最新 N 条

List 很适合保存“最新 N 条”的列表，例如用户动态流、文章评论预览、直播间消息历史。写入时 `LPUSH` 并把列表裁剪到固定长度，读取时 `LRANGE` 取前几条。

```bash
LPUSH feed:user:1001 post:9001
LTRIM feed:user:1001 0 199
LRANGE feed:user:1001 0 19
```

`LTRIM` 让列表最多保留 200 条，避免时间线无限增长。对阅读量很大的用户，每次写扩散可能产生大量 `LPUSH`，可以只对活跃用户做写扩散，普通用户读时再合并；否则又要回到大 key 和热点 key 的问题。List 不负责去重，同一篇文章重复推送会重复出现，需要去重时用 Set 或 Sorted Set 维护已推送集合。

### 4.3 List 使用技巧

- List 按下标访问和修改中间元素是 O(N)，不要把它当随机访问数组；需要按分数排序和范围查询用 Sorted Set。
- 队列长度要设置上限或及时裁剪，避免无限增长；`LTRIM` 只保留固定范围，配合业务归档。
- 阻塞弹出命令会占用连接，消费者要使用独立连接或连接池，并设置合理的阻塞超时，避免连接泄漏。
- 不要把需要 ACK、重试、死信和消费组的核心任务交给 List；轻量、可丢、可重算的任务才适合。

## 五、Set：去重、关系运算与抽奖

Set 是无序、不重复的字符串集合，核心操作是 `SADD`、`SISMEMBER`、`SCARD`、`SREM` 以及交并差。需要唯一性判断、标签关系或者随机抽取时，Set 往往比 List 和 String 更自然。

### 5.1 唯一性判断与去重

Set 最常见的用途是去重：活动参与用户、已读消息 ID、IP 白名单、文章标签。`SISMEMBER` 判断成员是否存在，时间复杂度是 O(1)，`SCARD` 返回去重后的数量。

```bash
SADD uv:article:1001 user:42 user:18 user:77
SISMEMBER uv:article:1001 user:42
SCARD uv:article:1001
SREM uv:article:1001 user:18
```

Set 会为每个成员保存完整的字符串，内存随成员数线性增长。统计大规模 UV 时，如果用 Set 保存上千万用户 ID，内存会迅速成为瓶颈，此时应该使用 HyperLogLog 做近似基数统计；如果业务确实需要判断某个用户是否访问过，才保留 Set 或改用 Bitmap 做稠密编号映射。

### 5.2 标签、共同好友与筛选

把每个用户的标签放进一个 Set，求两个用户的共同标签就是 `SINTER`，求并集是 `SUNION`，求差集是 `SDIFF`。电商场景里，也可以把商品标签、用户兴趣标签做交集，或者用多个属性集合做组合筛选。

```bash
SADD user:1001:tags java redis mysql kafka
SADD user:1002:tags redis mysql kafka go

SINTER user:1001:tags user:1002:tags
SINTERCARD 2 user:1001:tags user:1002:tags LIMIT 100
SUNION user:1001:tags user:1002:tags
SDIFF user:1001:tags user:1002:tags
```

![Set 标签交并：SINTER 返回成员，SINTERCARD 只取交集数量](assets/rds-05-set-tags.drawio.svg)

`SINTER` 会返回全部交集成员，`SINTERCARD`（Redis 7.0+）只返回数量，并且可以带 `LIMIT` 提前终止扫描，适合“只想知道大概有没有交集”的场景。大集合的交并差仍然是 O(N) 级别的操作，`SMEMBERS`、`SINTER`、`SUNION` 在成员很多时会长时间占用主线程，线上应先用 `SINTERCARD ... LIMIT` 估算规模，或者把重计算放到离线任务和从库。

### 5.3 抽奖与随机取样

Set 的随机读取要区分 `SRANDMEMBER` 和 `SPOP`：`SRANDMEMBER` 只返回随机成员，不移除；正数 count 返回不重复的成员，负数 count 允许重复。`SPOP` 会弹出并移除成员，适合不放回抽奖。

```bash
# 抽 3 个但保留在集合里
SRANDMEMBER lottery:1001 3

# 抽出 3 个并移除，适合不放回抽奖
SPOP lottery:1001 3
```

`SPOP` 弹出后如果应用崩溃、还没把中奖记录写入数据库，这个中奖名额就丢了；把 `SPOP` 和中奖记录写入另一个集合或列表的动作放进 Lua，可以保证“弹出”和“记录”原子完成，但跨到数据库时仍然需要事务和补偿。抽奖公平性依赖成员去重、随机命令和业务规则，不要把 `SPOP` 当成带审计的完整抽奖系统。

### 5.4 Set 使用技巧

- 只需要去重或成员判断时用 Set；只需要估算数量且允许约 1% 误差时用 HyperLogLog。
- 大集合不要执行 `SMEMBERS`；删除大 Set 用 `UNLINK`，遍历用 `SSCAN`。
- 交并差的结果集可能很大，优先用 `SINTERCARD` 或把计算拆成小批次。
- 在 Cluster 中做多 key 的 `SINTER`、`SUNION`、`SDIFF`，多个 key 必须落在同一个 hash slot。

## 六、Sorted Set：排行榜、延时队列与滑动窗口

Sorted Set 给每个 member 绑定一个 double 类型的 score，按 score 排序，score 相同再按 member 字典序排序。它同时具备“按成员查分数”“按排名取区间”“按分数范围查成员”三类操作，是 Redis 里最常用的复杂结构之一。

### 6.1 排行榜

排行榜是 Sorted Set 最典型的场景：用户 ID 作为 member，分数作为 score。加分用 `ZINCRBY`，批量写入用 `ZADD`，取前 N 名用 `ZREVRANGE`，查某人名次用 `ZREVRANK`。

```bash
ZADD rank:2026-12-28 980 user:42
ZINCRBY rank:2026-12-28 10 user:42
ZREVRANGE rank:2026-12-28 0 9 WITHSCORES
ZREVRANK rank:2026-12-28 user:42
ZSCORE rank:2026-12-28 user:42
```

![Sorted Set 排行榜：score 排序，ZREVRANGE 取前 N，ZREVRANK 查名次](assets/rds-06-zset-leaderboard.drawio.svg)

`ZREVRANGE key 0 9` 的时间复杂度是 O(log N + M)，其中 M 是返回的成员数，不需要把整个榜单读出来再排序。`ZREVRANK` 返回从 0 开始的名次，玩家展示时记得加 1。

排行榜有两个细节。第一，同分时按 member 字典序排列，`ZRANGE` 是升序、`ZREVRANGE` 是降序，先达到该分数的人不会天然排在前面；如果业务要求“同分先到先得”，要把时间戳或递增序号编码进 score 或 member，例如 score 使用 `分数 * 10^6 + (最大时间戳 - 达成时间)`，但同时要评估整数精度。第二，score 是 IEEE 754 double，超过 2^53 的整数不能精确表示，不要把雪花 ID 或毫秒时间戳直接当高精度分数，必要时拆成多个字段或使用成员后缀排序。

按日、按周、按赛季建立不同的排行榜 key，并给历史榜单设置 TTL 或归档，避免一个 key 永远增长。超大榜单可以按用户分片存储，但跨分片的全局名次需要额外的汇总层，不能直接靠单个 ZSet 解决。

### 6.2 延时队列

把任务的“执行时间”作为 score，`ZADD` 写入延时队列；消费者用 `ZRANGEBYSCORE key 0 now LIMIT 0 100` 找出到期任务。为了在多个消费者之间避免重复领取，查询和删除要放进一个 Lua 脚本原子完成。

```bash
# 投递：1799999999000 是计划执行的毫秒时间戳
ZADD delay:notify 1799999999000 order:123

# 查看到期任务
ZRANGEBYSCORE delay:notify 0 1799999999000 LIMIT 0 100
```

```lua
-- KEYS[1] = delay:notify
-- ARGV[1] = 当前时间戳（毫秒），ARGV[2] = 本次最多认领数量
local ids = redis.call('ZRANGEBYSCORE', KEYS[1], 0, tonumber(ARGV[1]), 'LIMIT', 0, tonumber(ARGV[2]))
if #ids == 0 then
  return ids
end
redis.call('ZREM', KEYS[1], unpack(ids))
return ids
```

![Sorted Set 延时队列：执行时间做 score，到点后原子认领并登记租约](assets/rds-07-zset-delay-queue.drawio.svg)

这段脚本本身只解决了“多个消费者不会重复拿到同一任务”。如果消费者在 `ZREM` 之后、业务执行之前崩溃，任务仍然会丢；要得到至少一次语义，需要在认领时把任务同步写入 `processing` 集合或 Hash，记录领取时间和租约，业务成功后删除，超时后由巡检任务重新放回延时队列。需要更完整的定时调度、重试和死信能力时，优先用专业 MQ 的延迟消息，或者用数据库调度表加分布式锁。

### 6.3 滑动窗口限流

固定窗口限流有边界突刺，用 Sorted Set 记录窗口内的请求时间戳，可以在任意时刻精确统计最近一段时间的请求数。每次请求先用 `ZREMRANGEBYSCORE` 清理窗口外的记录，再统计 `ZCARD`，未超限就写入一条带唯一 ID 的记录。

```lua
-- KEYS[1] = rate:login:1001
-- ARGV[1] = now_ms，ARGV[2] = window_ms，ARGV[3] = limit，ARGV[4] = request_id
redis.call('ZREMRANGEBYSCORE', KEYS[1], 0, tonumber(ARGV[1]) - tonumber(ARGV[2]))
local count = redis.call('ZCARD', KEYS[1])
if count >= tonumber(ARGV[3]) then
  return 0
end
redis.call('ZADD', KEYS[1], ARGV[1], ARGV[4])
redis.call('PEXPIRE', KEYS[1], ARGV[2])
return 1
```

滑动窗口的内存占用与“窗口内请求数”成正比。给每个用户每分钟 5 次的登录限流只占很少内存，但如果是每秒上千次的高频接口，每个用户都维护一个 ZSet 就未必划算，此时固定窗口加令牌桶、或者本地限流加 Redis 全局配额更合适。`request_id` 要保证同一毫秒内的多个请求不会互相覆盖，可以用时间戳加随机串或请求 ID。

### 6.4 Sorted Set 使用技巧

- 按名次查询用 `ZRANGE` / `ZREVRANGE` / `ZRANK`，按分数范围查询用 `ZRANGEBYSCORE` / `ZCOUNT`，不要混用。
- `ZINCRBY` 是原子加分，但“先读分数再决定是否写”仍需要 Lua；批量加分的网络往返可以用 pipeline 合并。
- score 的 double 精度、同分字典序、成员唯一性要和产品规则一起设计，尤其是排行榜和积分系统。
- 用 `ZREMRANGEBYRANK` 或 `ZREMRANGEBYSCORE` 定期裁剪历史数据，避免单个 ZSet 无限增长。

## 七、Bitmap：签到、状态标记与活跃统计

Bitmap 不是独立的数据类型，它底层就是 String，Redis 提供了按 bit 偏移读写的命令。一个 31 天的签到表只需要 31 个 bit，约 4 字节，密集存储比每个用户每天一个 key 或一个 Set 成员省得多。

### 7.1 月度签到

把月份编码进 key，日期减 1 作为 offset，签到就是 `SETBIT key offset 1`。重复签到不会出错，`GETBIT` 检查某天是否签到，`BITCOUNT` 统计当月签到次数。

```bash
# 2026 年 12 月 28 日，offset = 28 - 1 = 27
SETBIT signin:1001:202612 27 1
GETBIT signin:1001:202612 27
BITCOUNT signin:1001:202612

# 统计第 1 天到第 8 天（第一个字节）的签到次数
BITCOUNT signin:1001:202612 0 0
```

![Bitmap 签到：offset 等于日期减 1，BITCOUNT 统计签到天数](assets/rds-08-bitmap-signin.drawio.svg)

连续签到天数需要在应用层基于位串计算，或者在签到成功时用额外的 Hash 记录连续天数。`BITCOUNT` 只负责统计 1 的个数，不直接提供“连续”语义。图中的 31 bit 是位图本身的大小，不包含 key、Redis 对象头和 allocator 对齐开销；实际内存会略大，但相对一个用户 31 个 String key 仍然小得多。

### 7.2 活跃用户与留存

每天一个 Bitmap，用用户 ID 映射出的连续整数作为 offset，可以统计日活、周活和多日留存。`BITOP AND` 对多天的位图求交集，得到连续活跃用户；`BITOP OR` 求并集，得到区间内活跃过的用户；`BITCOUNT` 统计人数。

```bash
SETBIT active:20261227 user_offset 1
SETBIT active:20261228 user_offset 1
BITOP AND active:both active:20261227 active:20261228
BITCOUNT active:both
```

`BITOP` 会生成一个新的结果 key，结果也需要设置 TTL 或及时 `UNLINK`。跨天留存的计算可以放到离线任务，在线接口只读预先算好的结果，避免对多个大 key 频繁执行位运算。

### 7.3 Bitmap 使用技巧

- offset 必须是非负整数，最大 offset 决定 Redis 为该 key 分配的字节数。数据库自增 ID 或稠密编号适合直接映射；雪花 ID、UUID 这类稀疏大整数直接当 offset 会造成巨大的空位，必须先哈希映射或按桶拆分。
- `BITCOUNT`、`BITOP` 都需要遍历整个位串，key 很大时是 O(N)，在线请求不要频繁对整个大 key 执行。
- 需要在一个 key 里存多个位段的紧凑计数时，可以用 `BITFIELD`，但要明确位宽、offset 和溢出策略（`WRAP`、`SAT`、`FAIL`）。
- 签到、活跃统计按“日期 + 分片”拆 key，既方便过期，也避免单 key 过大。

## 八、HyperLogLog：UV 与大规模基数估算

HyperLogLog（HLL）用于估算集合的基数，也就是“有多少个不同的元素”。它不保存成员，只维护固定大小的寄存器，因此特别适合 UV、独立设备数、独立搜索词这类只关心数量、允许少量误差的统计。

### 8.1 日 / 周 / 月 UV

`PFADD` 把元素加入 HLL，重复元素不会重复计数；`PFCOUNT` 返回估算值；`PFMERGE` 把多个 HLL 合并成一个，用于周 UV 或月 UV。

```bash
PFADD uv:page:home:20261228 user:42 user:18 user:77
PFCOUNT uv:page:home:20261228

PFADD uv:page:home:20261226 user:42 user:99
PFMERGE uv:page:home:week uv:page:home:20261226 uv:page:home:20261228
PFCOUNT uv:page:home:week
```

![HyperLogLog：PFADD 写入日 UV，PFMERGE 合并为周 UV，固定内存估算基数](assets/rds-09-hll-uv.drawio.svg)

Redis 的 HLL 每个 key 最多占用约 12 KB，标准误差约 0.81%。元素少时内部使用稀疏编码，占用会更小；随着基数增加会转成稠密编码。不同 HLL 可以合并，所以按天写入、按周按月合并，比每天维护一个巨大的 Set 更容易控制内存。

### 8.2 适用与不适用

HLL 只回答“大约有多少个不同值”。它不支持 `SISMEMBER` 这样的成员判断，也不能删除单个元素；要删除某个用户只能重建整个 HLL，或者依赖 key 的 TTL 自然过期。需要精确去重的会员判断、权限校验、订单去重，不要使用 HLL；计费、库存、财务统计这类精确数字也不要用 HLL 的估算值。

在 Redis Cluster 中，多 key 的 `PFCOUNT` 和 `PFMERGE` 需要所有 key 落在同一个 hash slot，否则会报跨槽错误。可以在 key 中使用 hash tag，例如 `{page:home}:uv:20261228`，让同一页面的日、周、月 key 落在同一个槽。

### 8.3 HLL 使用技巧

- 只把 HLL 用在允许约 1% 误差的统计展示上，精确值仍以业务库或离线数仓为准。
- 不要尝试从 HLL 删除成员；按天或按小时建 key，让过期和合并自然发生。
- 合并前确认所有 key 的槽位，集群多 key 操作用 hash tag 固定槽位。
- `PFADD` 重复写入是幂等的，但高并发重复写仍然消耗网络和 CPU，入口能做一次去重或采样更好。

## 九、GEO：附近门店与位置调度

Redis GEO 用来保存经纬度并做范围查询。底层仍然是 Sorted Set，GEO 把二维坐标编码成 geohash 作为 score，因此成员唯一，更新位置会覆盖旧坐标，同时继承了 ZSet 的成员管理能力。

### 9.1 附近门店与可用司机

门店、司机、订单地址都可以用 `GEOADD` 写入，查询时用 `GEOSEARCH` 按半径或矩形范围查找，并返回距离、坐标，按距离升序限制数量。

```bash
GEOADD shop:shanghai 121.4737 31.2304 shop:101
GEOADD shop:shanghai 121.4800 31.2350 shop:102

GEOSEARCH shop:shanghai FROMLONLAT 121.47 31.23 BYRADIUS 3 km WITHDIST WITHCOORD COUNT 10 ASC
GEODIST shop:shanghai shop:101 shop:102 km
GEOPOS shop:shanghai shop:101
```

![GEO 附近查询：GEOADD 写入坐标，GEOSEARCH 按半径返回候选与距离](assets/rds-10-geo-nearby.drawio.svg)

参数顺序是最容易犯错的地方：`GEOADD` 和 `FROMLONLAT` 都是经度在前、纬度在后，写成“纬度, 经度”会查到完全错误的位置。距离单位支持 `m`、`km`、`ft`、`mi`，搜索时要显式写出单位。`GEOSEARCH` 的 `COUNT` 可以限制返回数量，`ASC` 按距离从近到远排序，`WITHDIST`、`WITHCOORD` 会附带距离和坐标，按需开启即可，返回字段越多网络开销越大。

如果司机有“在线/接单中/离线”状态，不要只靠一个 GEO key 再在应用里过滤，否则近处全是离线司机时会浪费查询。可以按状态拆成多个 GEO key，例如 `geo:driver:idle:shanghai` 和 `geo:driver:busy:shanghai`，调度时只查空闲池。

### 9.2 电子围栏与过期清理

GEO 的强项是“给定一个点，找出范围内有哪些候选”，它不是电子围栏引擎。判断某辆车是否进入某个多边形区域，通常先用 `GEOSEARCH` 或 `BYBOX` 筛出附近候选，再在应用层做点是否在多边形内的计算；如果要实时产生“进入/离开”事件，需要定期上报位置、把位置变化写入 Stream 或消息队列，再由围栏服务消费判断。

GEO 没有成员级的自动过期。司机下线、门店关闭后需要主动 `ZREM`；如果担心漏删，可以额外维护一个以心跳时间为 score 的 Sorted Set，定时清理超时成员。单个 GEO key 城市或区域很大、成员很多时，要按城市、商圈或业务线拆 key，避免热点 key 和过大的范围扫描。

### 9.3 GEO 使用技巧

- 坐标顺序固定为经度、纬度，搜索时明确距离单位；更新位置就是一次 `GEOADD` 覆盖。
- 用 `COUNT` 和 `ASC` 限制返回规模；需要分页或复杂过滤时，先拿候选再在应用层排序，不要在 Redis 里做大范围全量拉取。
- 状态过滤用拆分 key 实现，比在应用里过滤更省带宽。
- GEO 成员不会自动过期，必须设计下线删除或心跳清理机制。

## 十、Stream：轻量消息队列与消费组

Stream 是 Redis 5.0 引入的追加日志结构，支持消息 ID、消费组、阻塞读取、待处理列表（PEL）和消息裁剪。相比 List，它更接近消息队列的语义，适合在已经使用 Redis 的系统中承载轻量级事件分发，而不必为每个小任务引入一套 Kafka 或 RocketMQ。

### 10.1 生产与消费组

生产者用 `XADD` 追加消息，`*` 让 Redis 生成递增消息 ID；消费者组用 `XGROUP CREATE` 创建，同组内多个消费者通过 `XREADGROUP` 分摊消息，不同消费组各自收到一份完整的消息副本。

```bash
# 追加事件，限制流长度在 10 万条左右
XADD stream:notify MAXLEN ~ 100000 * orderId 101 event PAID

# 创建消费组：0 表示从头消费，$ 表示只消费新消息
XGROUP CREATE stream:notify g:notify 0 MKSTREAM

# 两个消费者加入同一个消费组
XREADGROUP GROUP g:notify c1 COUNT 10 BLOCK 5000 STREAMS stream:notify >
XREADGROUP GROUP g:notify c2 COUNT 10 BLOCK 5000 STREAMS stream:notify >
```

![Stream 消费组：XREADGROUP 投递消息，XACK 确认，PEL 与 XAUTOCLAIM 兜底](assets/rds-11-stream-consumer-group.drawio.svg)

`>` 表示读取当前消费者还没有读过的新消息；如果要查看该消费者已分配但未确认的历史消息，把 `>` 换成具体的 ID（如 `0`）。`XGROUP CREATE` 的起始 ID 要根据业务选：新业务只关心上线后的消息用 `$`，需要回溯历史用 `0`，也可以指定一个具体时间对应的 ID。

### 10.2 Pending、失败重试与裁剪

消息被 `XREADGROUP` 投递给消费者后会进入该消费组的 Pending 列表，直到消费者执行 `XACK` 才移除。如果消费者崩溃、超时或处理失败，消息会留在 PEL 中，可以用 `XPENDING` 查看，用 `XAUTOCLAIM` 把空闲超过阈值消息转给其他消费者重试。

```bash
# 查看消费组的 pending 概况
XPENDING stream:notify g:notify

# 把空闲超过 60 秒的 pending 消息认领给 c2，一次最多 10 条
XAUTOCLAIM stream:notify g:notify c2 60000 0-0 COUNT 10

# 业务处理成功后确认
XACK stream:notify g:notify 100-0
```

Stream 提供的是至少一次投递，不是“只处理一次”。消费者可能已经完成业务写入，但在 `XACK` 之前崩溃，消息被重新投递后业务会再执行一次；因此消费逻辑必须幂等，例如用订单状态机、数据库唯一约束或幂等表去重。`XACK` 一定要放在业务成功之后，而不是收到消息就确认。

`XADD` 的 `MAXLEN ~ 100000` 是近似裁剪，实际长度可能略多于 100000，Redis 按内部节点清理，性能比精确裁剪 `MAXLEN 100000` 更好。也可以用 `XTRIM` 定期裁剪，或者按最小 ID 保留最近一段时间的数据。流长度不控制会持续占用内存，控制得太短又可能导致慢消费者还没处理完就被裁掉，阈值要结合消费延迟和允许的重试窗口来定。

### 10.3 Stream 使用技巧

- 单条 Stream 内消息全局有序；需要按订单、用户分区并行时，可以拆成多个 Stream key，或者由应用层按业务键路由。
- 消费组之间是广播关系，组内消费者是竞争关系；选择消费组数量时想清楚“每个下游都要一份”还是“多个实例分摊一份”。
- 失败处理需要自己设计：原地重试、转死信 Stream、记录数据库补偿都可以，Stream 不替你实现死信队列和指数退避。
- 吞吐量、跨机房复制、长期回溯和复杂重试要求高的场景，仍然使用 Kafka、RocketMQ 这类专业消息系统。

## 十一、组合实战与线上避坑

### 11.1 三个组合案例

内容社区场景里，文章详情用 String 缓存 JSON，更新时先写数据库再删除缓存；热门文章榜用 Sorted Set 按点赞、评论、阅读加权计算分数，定时写入 `rank:article:20261228`；标签筛选用 Set 保存文章标签，用 `SINTERCARD` 找共同标签；页面 UV 用 HyperLogLog 按天统计；评论、点赞事件写入 Stream，由搜索索引、通知、积分等多个消费组分别消费。这个组合里，缓存承担读扩展，ZSet 承担排序，HLL 承担估算，Stream 承担事件分发，各自的边界都很清楚。

秒杀与库存场景里，库存预热到 String，用 Lua 校验并扣减；用户去重和一人一单用 Set 或幂等 key；扣减成功后写入 Stream 或 MQ 创建订单，数据库侧再用唯一索引和状态机兜底；未支付订单超时取消放入 Sorted Set 延时队列或 MQ 延迟消息。不要把 Redis 扣库存的返回值直接当成订单成功，网络超时、消费失败和重复消费都需要对账与补偿。

门店配送场景里，空闲骑手位置写入按城市拆分的 GEO key，用户下单时用 `GEOSEARCH` 找附近候选；订单超时提醒放入 Sorted Set 延时队列；调度动作本身用带 token 的分布式锁或数据库乐观锁防并发重复派单；派单、到店、取货、送达事件写入 Stream 供轨迹、计费、通知消费。骑手位置更新频率高，要额外考虑心跳清理和离线骑手过滤，避免把已经下线的骑手派给用户。

### 11.2 缓存穿透、击穿与雪崩

缓存穿透、击穿、雪崩经常被放在一起问，但成因和应对方式不同：

| 问题 | 现象 | 常见处理 |
|------|------|---------|
| 缓存穿透 | 查询不存在的数据，每次都落到数据库 | 参数校验、空值短 TTL、布隆过滤器、接口限流 |
| 缓存击穿 | 单个热点 key 过期瞬间，大量请求同时回源 | 互斥重建、逻辑过期、热点 key 永不过期加后台刷新 |
| 缓存雪崩 | 大批 key 同时过期或 Redis 整体不可用 | TTL 随机抖动、多级缓存、熔断降级、集群高可用 |

一致性方面，Cache Aside 的写路径是先更新数据库再删除缓存。极端并发下仍可能出现旧值回填：读请求在数据库更新前读到旧数据，更新完成后它才把旧值写入缓存。TTL 能保证最终一致，需要更强保证时可以用版本号、binlog/CDC 订阅失效，或者对关键读链路加短暂的延迟二次删除。不要为了追求强一致把 Redis 缓存当成数据库事务的一部分，它本来就是为了分担读流量而引入的最终一致层。

### 11.3 大 key、热 key 与原子性

大 key 和热 key 是线上故障的两大常见来源。大 key 可能是几十 MB 的 String、几十万字段的 Hash、几百万成员的 Set/List，表现为 `DEL` 卡顿、网络拥塞、`HGETALL` 超时、主从复制延迟。排查可以用 `redis-cli --bigkeys`、`MEMORY USAGE key`、`SLOWLOG GET` 和 `INFO memory`。治理手段包括拆分 key、压缩 value、按时间分桶、用 `UNLINK` 异步删除、把大集合的遍历改成 `HSCAN`/`SSCAN`。

热 key 是某个 key 的 QPS 远高于其他 key，例如爆款商品、热门榜单、秒杀库存。单线程执行的 Redis 上，热 key 会打满一个分片，即使集群总容量足够也无法横向扩展。应对方式包括本地缓存、读写分离、把计数拆成多个子 key 再合并、对热点榜单做定时快照、在网关层做限流和缓存。

原子性方面，`MULTI`/`EXEC` 事务不会在运行时错误时回滚，例如对一个 String 执行 `LPUSH` 失败，其他命令仍可能已执行；需要“要么都成功、要么按条件中止”的逻辑，使用 Lua 脚本更可控。pipeline 只减少网络往返，不提供事务语义。Lua 脚本要保持短小，避免在脚本里做大量循环或复杂计算阻塞主线程；在 Cluster 中，脚本访问的多个 key 必须落在同一个槽。

### 11.4 内存、持久化与监控

缓存实例要设置 `maxmemory` 和合适的淘汰策略。缓存场景常用 `allkeys-lru`、`allkeys-lfu` 或针对带 TTL key 的 `volatile-*` 策略；如果实例同时存放分布式锁、队列等不应被淘汰的数据，就把它们拆到独立实例，避免内存压力下锁和任务被随机踢掉。用 `INFO memory`、`INFO stats` 看内存、命中率、淘汰数、过期数和连接数，用 `SLOWLOG` 找慢命令，用 `LATENCY` 观察延迟毛刺。

持久化方面，RDB 和 AOF 能降低重启丢数据的风险，但主从复制默认异步，故障切换仍可能丢失最近一段写入。对任务队列、分布式锁这类在切换窗口内会出问题的数据，必须在业务侧设计幂等、补偿和对账；对资金、订单等核心数据，Redis 只能是加速层或临时状态，最终事实以数据库为准。

## 十二、常见问题与场景化问答

### 12.1 List 和 Stream 都能做队列，怎么选

场景：系统里已经有 Redis，现在要发邮件、发站内通知，团队在犹豫用 List 还是 Stream。分析：List 的 `LPUSH` 加 `BLMOVE` 能满足基本先进先出，但消费确认、pending 追踪、消费者超时认领都需要自己维护，进程崩溃后的恢复逻辑容易写漏。Stream 原生提供消费组、消息 ID、PEL、`XACK` 和 `XAUTOCLAIM`，排查“哪条消息被谁领了、为什么没确认”更直接。解决思路：轻量、允许少量重复、需要消费组语义的任务用 Stream；需要高吞吐、跨机房复制、延迟重试、死信队列和长期回溯时，直接选 Kafka 或 RocketMQ，不要用 Redis 勉强承担核心消息系统的职责。

### 12.2 排行榜同分时名次不稳定怎么办

场景：两个用户积分相同，排行榜每次刷新顺序看起来不一样，运营要求“先达到该分数的人排在前面”。分析：Sorted Set 在 score 相同时按 member 字典序排序，`ZREVRANGE` 的字典序还是降序，与达成时间的先后无关；如果 member 只是用户 ID，名次就取决于字典序。解决思路：把时间或序号编码进排序键。可以把 score 设计成“主分数 × 倍率 + 时间修正值”，但要注意 double 的 2^53 精度上限；更稳妥的是 member 使用定长拼接字符串，例如“主分数补零 + 达成时间戳反序 + 用户 ID”，或者额外维护一个按达成时间排序的 ZSet，在应用层合并同分用户。无论哪种方案，都要统一测试同分、加分、撤销分数和跨天榜单边界。

### 12.3 100 万用户签到用 String 还是 Bitmap

场景：签到功能要记录每个用户每天的签到状态，还要统计当月签到天数和连续签到天数。分析：每天存一个 String 或 Set 成员会随用户数增长占用大量 key 和元数据；Bitmap 用日期的 bit offset 表示状态，一个用户一个月只占约 4 字节位图，`SETBIT`、`GETBIT`、`BITCOUNT` 都是现成命令。解决思路：用 `signin:{userId}:{yyyyMM}` 作为 key，offset 为日期减 1；连续签到和补签规则在应用层计算，必要时用 Hash 存连续天数和上次签到日期。需要注意的是 Bitmap 适合稠密的日期 offset，不适合把稀疏的用户 ID 直接当 offset 做大范围活跃统计。

### 12.4 UV 用 Set 还是 HyperLogLog

场景：首页要展示“今日独立访客数”，产品和运营都不能接受明显误差，但 Redis 内存已经比较紧张。分析：Set 能精确去重，也能判断某个用户是否访问过，但内存随 UV 线性增长；HyperLogLog 每个 key 最多约 12 KB，标准误差约 0.81%，不能查成员，也不能删除单个元素。解决思路：展示型 UV、趋势统计用 HyperLogLog，配合日 key 加 `PFMERGE` 做周月合并；需要精确人数、用户资格判断、计费或对账时用 Set 或 Bitmap，或者把精确明细落到数仓离线计算。上线前和真实值做一次抽样对比，确认误差在业务可接受范围内。

### 12.5 INCR 加 EXPIRE 限流为什么还会留下永久 key

场景：登录接口用 `INCR` 计数后再 `EXPIRE`，上线后发现有些限流 key 一直没有过期，用户被永久限制。分析：`INCR` 和 `EXPIRE` 是两条独立命令，如果应用在两条命令之间崩溃、连接断开或网络超时，计数器已经加 1 但没有设置过期时间。即使都用 Lua 保证原子，固定窗口在窗口边界仍可能出现 2 倍流量突刺。解决思路：把 `INCR` 和首次设置过期的逻辑放进 Lua 脚本；对边界敏感的场景改用 Sorted Set 滑动窗口或令牌桶。对已经产生的永久 key，可以巡检没有 TTL 的限流 key 并补上过期时间，或者直接升级为带 TTL 的 key 命名规范。

### 12.6 分布式锁到期了业务还没执行完怎么办

场景：订单导出任务用 `SET lock:order:1001 token NX PX 30000` 加锁，导出大文件需要 2 分钟，任务执行到一半锁过期，另一个实例进来重复导出。分析：TTL 是租约，不是业务执行时间的保证；没有续期时锁会在业务结束前释放，另一个客户端可以合法拿到新锁。解决思路：先缩短临界区，把耗时操作放到锁外或拆分批次；确需长时间持锁时使用 watchdog 定期续期，续期必须校验 token 并设置上限；同时给临界区内的写入加幂等键、唯一约束或 fencing token，确保旧持有者即使继续执行也不能造成重复副作用。对可靠性要求很高的场景，评估 Redlock 和主从切换丢锁的风险，不要把锁当成唯一正确性保障。

### 12.7 GEO 能直接做电子围栏吗

场景：配送系统想知道骑手什么时候进入商圈围栏，考虑用 `GEOADD` 存骑手位置然后定时查询。分析：GEO 提供的是“给定中心点和半径/矩形找附近成员”，它能筛出候选骑手，但不会维护多边形围栏，也不会在成员跨过边界时自动发出进入/离开事件。解决思路：用 `GEOSEARCH` 或 `BYBOX` 先拿候选，再在应用层做多边形包含判断；需要实时事件时，把位置上报写入 Stream 或消息队列，由围栏服务按时间窗口聚合状态变化。骑手离线还要额外用 ZSet 记录心跳时间并清理，避免把已下线成员算进附近列表。

## 十三、小结：按场景选型

| 业务场景 | 首选结构 | 关键命令 | 需要留意的边界 |
|---------|---------|---------|---------------|
| 对象缓存 | String | `GET`、`SET ... EX`、`DEL` | TTL 抖动、先写库后删缓存、避免大 value |
| 并发计数 / 库存 | String | `INCR`、`DECRBY`、Lua | 有符号 64 位范围、最终一致性、补偿对账 |
| 分布式锁 | String | `SET ... NX PX`、Lua 解锁 | 续期、误删、主从切换丢锁、fencing token |
| 对象字段 / 购物车 | Hash | `HSET`、`HGET`、`HINCRBY`、`HSCAN` | 大 Hash 禁用 `HGETALL`、字段级 TTL 版本限制 |
| 简单队列 / 时间线 | List | `LPUSH`、`BLMOVE`、`LTRIM` | 无 ACK、消费组和自动重试；控制长度 |
| 去重 / 标签关系 / 抽奖 | Set | `SADD`、`SISMEMBER`、`SINTERCARD`、`SPOP` | 大集合交并差阻塞；`SPOP` 与 `SRANDMEMBER` 语义不同 |
| 排行榜 / 延时队列 / 滑动窗口 | Sorted Set | `ZINCRBY`、`ZREVRANGE`、`ZRANGEBYSCORE`、`ZCARD` | double 精度、同分排序、至少一次与租约 |
| 签到 / 活跃留存 | Bitmap | `SETBIT`、`BITCOUNT`、`BITOP`、`BITFIELD` | offset 稀疏膨胀、全量统计 O(N) |
| UV / 独立设备数 | HyperLogLog | `PFADD`、`PFCOUNT`、`PFMERGE` | 近似值、不能删成员、集群同槽 |
| 附近门店 / 骑手调度 | GEO | `GEOADD`、`GEOSEARCH`、`GEODIST` | 经度在前、无成员过期、围栏需应用层判断 |
| 轻量事件队列 | Stream | `XADD`、`XREADGROUP`、`XACK`、`XAUTOCLAIM` | 至少一次需幂等、控制流长度、复杂场景用专业 MQ |

把这九种结构放在一起看，选择标准并不复杂：先看数据是单值、字段、列表、集合、有序集合、位状态、基数、位置还是事件流，再看业务需要精确还是估算、单条还是范围、能否接受最终一致和重复投递。把 key 命名、TTL、原子操作、big key 监控和业务幂等这几件事做好，Redis 才能在缓存和实时场景里稳定发挥作用。
