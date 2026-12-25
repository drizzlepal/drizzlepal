# Redis Cluster 集群模式：部署、状态查看与关键配置

> 归档自 `drizzlepal-tech-blog` | 标签：Redis、缓存、分布式

缓存从单机搬到集群，最直接的动力是容量和写入吞吐超出了单机上限：主从和哨兵能解决可用性，但数据仍挤在一台机器上。本文基于 Redis 7.2 的三主三从实测环境（版本 7.2.14），把集群模式的槽位机制、部署步骤、状态查看命令和常见场景下的关键配置一次讲清，文中所有命令输出均为实测结果。

## 一、从单机到集群：四种形态的取舍

| 形态 | 解决什么 | 留下什么问题 |
|------|---------|-------------|
| 单机 | 无 | 容量、写入、可用性全部受限 |
| 主从复制 | 读扩展、数据副本 | 主挂了要人工切换，写与容量不变 |
| 哨兵 Sentinel | 自动故障转移 | 写与容量仍单机；哨兵自身要部署多数派 |
| Cluster 集群 | 数据分片 + 自动故障转移 | 客户端要求支持集群协议；多键操作受槽限制 |

判断标准很直接：数据量或写压用一个 Redis 实例扛不住时，才需要 Cluster；只是求高可用，主从加哨兵更简单，运维成本也低得多。

![Redis 四种部署形态的演进与取舍](assets/rc-01-evolution.drawio.svg)

## 二、核心机制：16384 个槽与 Gossip

Cluster 把键空间切成 16384 个哈希槽，每个主节点负责一段。键落到哪个槽是确定的：`slot = CRC16(key) mod 16384`。槽是分片和迁移的单位，节点只认槽不认键，这也是 16384 这个数字的由来：槽位表放进 Gossip 心跳包里足够紧凑（16384 位约 2KB），同时官方给出的集群规模指导上限是 1000 个主节点。

```bash
127.0.0.1:17379> cluster keyslot "user:1000"
(integer) 1649
```

需要多个键落在同一槽时用 hash tag：键名中第一对花括号里的内容参与取模，花括号外不参与。

```bash
127.0.0.1:17379> cluster keyslot "{user1000}.profile"
(integer) 3443
127.0.0.1:17379> cluster keyslot "{user1000}.orders"
(integer) 3443
```

多键命令（MSET、事务、Lua 脚本）要求所有键同槽，不同槽直接报错：

```text
CROSSSLOT Keys in request don't hash to the same slot
```

节点之间通过 Gossip 协议（PING、PONG 消息）持续交换集群状态，每个节点还监听一个集群总线端口，等于客户端端口加 10000（实测输出中的 `127.0.0.1:17379@27379` 就是 17379 客户端端口对应 27379 总线端口）。客户端访问了不持有目标槽的节点时，节点返回 MOVED（槽位已永久归属别处）或 ASK（槽位迁移中，临时指向），智能客户端据此维护本地的槽位映射表，把请求直接发给正确的节点。

![哈希槽分片与 hash tag 同槽机制](assets/rc-02-hash-slot.drawio.svg)

## 三、部署三主三从最小集群

Cluster 要求至少 3 主，官方推荐每主配一副本，最小生产单元是 6 节点。实测环境端口规划：

| 节点 | 客户端端口 | 总线端口 | 角色 |
|------|-----------|---------|------|
| node1 | 17379 | 27379 | master（槽 0-5460） |
| node2 | 17380 | 27380 | master（槽 5461-10922） |
| node3 | 17381 | 27381 | master（槽 10923-16383） |
| node4 | 17384 | 27384 | node1 的副本 |
| node5 | 17382 | 27382 | node2 的副本 |
| node6 | 17383 | 27383 | node3 的副本 |

每个节点的 `redis.conf` 最小配置：

```conf
port 17379
bind 0.0.0.0
cluster-enabled yes
cluster-config-file nodes.conf
cluster-node-timeout 5000
appendonly yes
masterauth DevRedis@123456
requirepass DevRedis@123456
```

`cluster-config-file` 由 Redis 自己维护（槽位分配、节点 ID、主从关系都持久化在里面），只需要给个可写路径，不要手工编辑。六个节点起好后一条命令建集群：

```bash
redis-cli --cluster create \
  127.0.0.1:17379 127.0.0.1:17380 127.0.0.1:17381 \
  127.0.0.1:17382 127.0.0.1:17383 127.0.0.1:17384 \
  --cluster-replicas 1 -a 'DevRedis@123456'
```

`--cluster-replicas 1` 表示每个主节点配一个副本。建完立刻验证：

```text
cluster_state:ok
cluster_slots_assigned:16384
cluster_slots_ok:16384
cluster_known_nodes:6
cluster_size:3
```

`cluster_size:3` 表示有 3 个主节点各持有一段槽，`slots_assigned` 和 `slots_ok` 都等于 16384 才算槽位全覆盖。

![三主三从集群拓扑与 Gossip 通信](assets/rc-03-topology.drawio.svg)

## 四、状态查看命令速查

| 命令 | 作用 | 备注 |
|------|------|------|
| `cluster info` | 集群整体状态 | state、槽覆盖、节点数、消息统计 |
| `cluster nodes` | 全部节点清单 | 节点 ID、主从、槽区间、连接状态 |
| `cluster slots` | 槽区间与归属 | 每段槽列出主节点和副本 |
| `cluster myid` | 当前节点 ID | 日志排障对 ID 时用 |
| `cluster keyslot 键名` | 计算键的槽位 | 只计算不落库 |
| `cluster countkeysinslot 槽号` | 统计本节点槽内键数 | 只统计当前连接的节点 |
| `cluster getkeysinslot 槽号 数量` | 列出槽内键名 | 迁移前摸底用 |
| `redis-cli --cluster check 主:端口` | 全面体检 | 校验槽一致性与覆盖 |
| `redis-cli --cluster info 主:端口` | 各主节点键数统计 | 观察倾斜用 |

`cluster nodes` 的实测输出，每行一个节点：

```text
1f3e656a3bedab126af75535d6f66173635c1694 127.0.0.1:17382@27382 master - 0 1798169184561 22 connected 5461-10922
1e01328c864084d9ae14a45eae62f15ef76f6bb4 127.0.0.1:17379@27379 myself,master - 0 1798169184000 24 connected 0-5460
9c5659cf7aa4567d8475c54bc6b79d94df4e8500 127.0.0.1:17381@27381 master - 0 1798169183455 23 connected 10923-16383
6acbd9b86ff5543dcdf8e24d11a10e40f2a736e5 127.0.0.1:17384@27384 slave 1e01328c... 0 1798169184460 24 connected
```

字段从左到右：节点 ID、地址与总线端口、flags（master/slave/myself/pfail/fail）、主节点 ID（副本行才有）、最后通信时间、配置纪元、连接状态、负责的槽区间。排障时先看 flags 里有没有 `fail` 或 `pfail`，再看槽区间有没有缺口或重叠。

体检命令的实测结论段：

```text
[OK] All nodes agree about slots configuration.
>>> Check for open slots...
>>> Check slots coverage...
[OK] All 16384 slots covered.
```

出现 open slots 说明上次迁移中断，按提示用 fix 子命令修复。

## 五、常见场景与关键配置

**内存与淘汰策略按节点生效。** `maxmemory` 和 `maxmemory-policy` 作用在单个节点上，集群没有全局淘汰。实测环境 `maxmemory 0`（不限制）、策略 `noeviction`。这留下一个经典坑：数据倾斜时某个节点先满，写满的节点按 noeviction 拒绝写入，别的节点内存再闲也帮不上忙。容量规划按「最大单节点」做，监控也按节点看。

**cluster-require-full-coverage 决定缺槽时的行为。** 默认 `yes`：任何一个槽没有节点负责，整个集群拒绝写请求。对可用性要求高于一致性的缓存场景，可以设成 `false`，缺槽只影响访问该槽的请求，其余照常。判断依据只有一条：业务能不能接受「部分键写入报错」比「全部写不进」更好。

**cluster-node-timeout 是故障检测的节拍器。** 实测环境配 5000ms（官方默认 15000ms）。一个节点超过该时长不可达，被其他节点标记 `pfail`；半数以上主节点都这么认为时升级为 `fail`，触发副本选举。这个值太小会把网络抖动当成故障，太大则故障转移变慢，跨机房部署应该放大而不是缩小。

**连接与慢查询按节点排查。** `maxclients`（实测 10000）同样按节点计；连接堆积时先看报错节点的 `INFO clients`。慢查询日志 `slowlog-log-slower-than` 默认 10000 微秒，`slowlog-max-len` 默认 128 条，集群下要逐个节点查 `SLOWLOG GET`，没有全局视图。

**持久化语义与单机一致。** 实测环境 `appendonly yes`（everysec 刷盘）。集群的故障转移依赖副本数据新鲜度，AOF 决定的是「整个集群全部重启后数据还在不在」，不是故障转移（那是副本接管，不读磁盘）。因此集群至少保留一种持久化，防止集体断电后缓存全空打穿后端数据库。

![故障检测与副本选举的时间线](assets/rc-04-failover.drawio.svg)

## 六、常见问题与场景化问答

**cluster_state 变成 fail。** 场景：监控告警显示集群状态 fail。分析：state 是派生值，只要存在没有节点负责的槽（slots_ok < 16384）就为 fail；常见原因是主节点失联且副本没来得及提升，或某次槽迁移中断留下 open slots。解决思路：`cluster nodes` 找 `fail`/`pfail` 标记定位失联节点；`--cluster check` 看槽覆盖；迁移中断按提示 `--cluster fix`；节点恢复后等待 Gossip 收敛，state 自动回 ok。

**主节点挂了，多久能恢复服务。** 场景：演练时 kill 一个主节点观察切换。分析：检测阶段约一个 `cluster-node-timeout`（实测环境 5 秒），多数主节点确认后副本发起选举、提升为主并接管槽位，正常秒级完成。解决思路：客户端要配置重试与连接刷新，让 MOVED 后的下一个请求直接打到新主；副本数为零的主挂了不会自动恢复，保证每个主至少一个副本。

**多键操作报 CROSSSLOT。** 场景：`MSET user:1000 a user:2000 b` 直接报错（实测输出见第二节）。分析：两个键槽位不同，多键命令、事务、Lua 都要求同槽。解决思路：把必须一起操作的键设计进同一个 hash tag（`{user1000}.profile`、`{user1000}.orders`）；没有关联的键拆成多次单键请求，让客户端各自路由。

**客户端报 MOVED 错误。** 场景：应用直接抛出 `MOVED 3443 127.0.0.1:17381`。分析：请求发到了不负责该槽的节点，说明客户端没有跟随重定向。解决思路：换支持集群协议的客户端（Jedis Cluster、Lettuce、redis-py 的 RedisCluster），它们缓存槽位映射表并自动刷新；命令行调试用 `redis-cli -c` 跟随重定向。

**集群怎么扩容。** 场景：内存吃紧要加节点。分析：新主节点加入时不持有槽，必须从旧节点迁移槽给它。解决思路：`--cluster add-node` 加空主节点，`--cluster reshard` 按槽迁移（迁移中的槽源节点标记 migrating、目标节点标记 importing，请求先到源节点，未命中则 ASK 到目标），`--cluster rebalance` 均衡槽位，最后 `--cluster add-node --cluster-slave` 补副本。迁移选低峰执行，大 key 迁移会拉长窗口。

![扩容与槽迁移流程：migrating、importing 与 ASK](assets/rc-05-reshard.drawio.svg)

**countkeysinslot 一直是 0。** 场景：写入了数据，统计槽内键数却是 0。分析：该命令只统计当前连接节点的本地数据，键实际落在持有这个槽的其他节点。解决思路：`cluster keyslot` 算出槽号后，用 `cluster slots` 找到槽的归属节点，连过去再统计（实测：槽 3443 归 17379 节点，连对后计数为 2）。

**节点内存倾斜。** 场景：某个节点内存和带宽明显高于其他节点。分析：hash tag 滥用会把一类键全堆到一个槽；大 key 放大单次请求与迁移成本。解决思路：`redis-cli --cluster-info`（或 `--cluster info`）看各主节点键数分布，`--bigkeys` 采样找大 key，`MEMORY USAGE` 逐个确认；hash tag 只给确需多键操作的键用；大 key 拆成小键或改用分桶设计。

**要不要给集群配 min-replicas-to-write。** 场景：担心故障转移后数据丢失。分析：该配置要求主节点至少有 N 个可达副本才接受写入，配合 min-replicas-max-lag（副本延迟上限）限制异步复制的窗口，代价是副本抖动时主节点拒绝写入。解决思路：缓存场景通常不开，把可用性放在前面；把 Redis 当存储用（会丢数据就出事故）的场景再开，并接受写拒绝的概率。

![集群故障的排查决策链](assets/rc-06-troubleshoot.drawio.svg)

## 七、小结

- 选型先分清：求高可用上主从加哨兵，容量与写压超单机才上 Cluster。
- 槽位机制三件事记牢：CRC16 取模 16384、hash tag 控同槽、MOVED 与 ASK 重定向。
- 部署最小 3 主 3 从，`cluster-config-file` 让 Redis 自己管，建集群一条 `--cluster create` 命令。
- 状态排查三板斧：`cluster info` 看全局、`cluster nodes` 看节点、`--cluster check` 做体检。
- 关键配置的集群语义：maxmemory、maxclients、慢查询全部按节点生效，没有全局视图，监控和容量规划都要逐节点做。
- `cluster-node-timeout` 决定故障检测节奏，`cluster-require-full-coverage` 决定缺槽时全集群拒绝写还是部分可用。
- 多键同槽用 hash tag，跨槽报 CROSSSLOT；扩容走 reshard，迁移窗口选低峰。
