# Redis 持久化、备份与数据迁移

> 归档自 `drizzlepal-tech-blog` | 标签：Redis、缓存、运维

「Redis 不是内存数据库吗，为什么还要管磁盘？」这个问题在第一次集群整体重启后就不会再问了：缓存全空，请求洪峰直接打穿后端数据库。持久化决定重启后数据还在不在，备份决定误删和机器损坏后能不能找回，迁移决定换机器、换版本时业务停多久。本文基于 Redis 7.2.14 实测环境，把这三件连续的事一次讲清，文中配置与命令输出均为实测结果。

## 一、先分清三种故障层次

谈持久化之前先把故障分层，每层有不同的恢复手段：

| 故障层次 | 例子 | 靠什么恢复 | 持久化的角色 |
|---------|------|-----------|-------------|
| 单实例进程退出 | kill -9、OOM | 副本接管 | 不依赖磁盘，故障转移秒级 |
| 单机断电重启 | 宿主机宕机 | 本机 RDB/AOF | 重启后从磁盘加载 |
| 全集群同时消失 | 机房断电、误删容器 | 持久化文件 | 唯一的救命稻草 |

第一层最常见，所以集群模式下持久化常被轻视；但第三层一旦发生没有持久化就是事故。容量规划按「缓存可丢」做，持久化按「丢了会出事故」配。

![三种故障层次与恢复手段的对应关系](assets/rp-01-failure-layers.drawio.svg)

## 二、RDB 快照：fork 与写时复制

RDB（Redis DataBase）把某一时刻的全量数据以紧凑二进制格式写入磁盘。触发方式两种：配置里的 `save` 规则按变更条数和时间自动触发，或手动执行 `SAVE`（阻塞）/ `BGSAVE`（后台）。实测环境（Redis 7.2 默认值）：

```text
save 3600 1 300 100 60 10000
```

含义：3600 秒内至少 1 次修改、300 秒内至少 100 次、60 秒内至少 10000 次，满足任一条触发 BGSAVE。

`BGSAVE` 的执行原理是 fork 一个子进程，子进程把内存快照写进临时文件后替换旧的 `dump.rdb`。fork 瞬间主进程会阻塞，fork 之后父子进程靠操作系统的写时复制（Copy-On-Write）共享内存页，主进程继续接请求，被修改的页才会复制一份。实测单机 18KB 的 dump 几乎瞬时完成，数据量大时 fork 耗时与内存页数成正比，`INFO persistence` 里的 `rdb_last_fork_usec` 记录最近一次 fork 的微秒数。

fork 有一个著名的坑，实测里 Redis 启动时直接给了警告：

```text
WARNING Memory overcommit must be enabled! Without it, a background save or
replication may fail under low memory condition. ... add 'vm.overcommit_memory = 1'
```

内核不允许内存超配时，内存水位一高 fork 就会失败，BGSAVE 跟着失败。生产环境把 `vm.overcommit_memory = 1` 写进 sysctl 是持久化的前置条件。

![BGSAVE 的 fork 与写时复制流程](assets/rp-02-rdb-fork.drawio.svg)

RDB 的优点是文件紧凑、恢复快（直接加载二进制），缺点是两次快照之间的数据在断电时丢失，窗口可能是分钟级。

## 三、AOF 追加日志：把每条写命令记下来

AOF（Append Only File）换了一种思路：把每条写命令追加进日志，恢复时从头重放。落盘时机由 `appendfsync` 决定，实测为默认值 `everysec`：

| 策略 | 语义 | 丢失窗口 | 代价 |
|------|------|---------|------|
| always | 每条命令 fsync | 不丢 | 磁盘 IO 拖慢写入吞吐 |
| everysec | 每秒一次 fsync | 约 1 秒 | 生产默认，折中 |
| no | 交给操作系统 | 不可控（秒级） | 最快 |

AOF 文件会越写越长，Redis 用重写解决：fork 子进程按当前内存生成精简版命令流，替换旧文件。重写由 `auto-aof-rewrite-percentage`（增长比例，实测 100%）和 `auto-aof-rewrite-min-size`（实测 64MB）自动触发，也可手动 `BGREWRITEAOF`。重写期间的新写命令同时进入主 AOF 缓冲和重写缓冲，重写完成后追加，全程不丢数据。

Redis 7.0 起默认开启混合持久化（`aof-use-rdb-preamble`，实测 yes），AOF 变成一个目录（实测 `appendonlydir`）下的三个文件：

```text
appendonly.aof.46.base.rdb    ← 基座：RDB 二进制格式（混合持久化）
appendonly.aof.46.incr.aof    ← 增量：重写之后的写命令
appendonly.aof.manifest       ← 清单：记录当前生效的文件组合
```

恢复时先加载基座（二进制，秒级），再重放增量命令。基座用 RDB 格式正是混合持久化的含义：既保留 RDB 的快速加载，又用增量命令把丢失窗口压到 1 秒。

实测执行一次 `BGREWRITEAOF` 的前后对比：

```text
重写前（序列号 46）                重写后（序列号 47）
appendonly.aof.46.base.rdb  119K  appendonly.aof.47.base.rdb  18K
appendonly.aof.46.incr.aof   32K  appendonly.aof.47.incr.aof    0
```

32K 的增量命令重写后并入新基座，incr 清零，目录从 156K 缩到 24K。重写的好处一目了然。

![Redis 7.x 多部件 AOF 结构与混合持久化](assets/rp-03-aof-structure.drawio.svg)

![BGREWRITEAOF 前后的文件变化实测](assets/rp-04-rewrite.drawio.svg)

## 四、恢复优先级与运维要点

同时开了 RDB 和 AOF 时，重启加载 AOF（更完整），RDB 被忽略；只有 AOF 关闭才加载 RDB。所以日常巡检要先确认 `aof_enabled:1`（实测 INFO persistence 输出），再确认 `aof_last_write_status:ok` 与 `rdb_last_bgsave_status:ok`。

```text
rdb_last_bgsave_status:ok
rdb_last_bgsave_time_sec:0
aof_enabled:1
aof_last_write_status:ok
aof_last_bgrewrite_status:ok
```

持久化文件要定期校验。自带的两个工具开箱即用，实测校验 RDB 文件：

```text
[offset 17849] Checksum OK
[offset 17849] \o/ RDB looks OK! \o/
[info] 165 keys read
[info] 2 expires
```

AOF 尾部损坏（断电时的常见伤）用 `redis-check-aof --fix` 截掉不完整的最后一条命令即可恢复；RDB 校验失败基本只能回退备份，这也是备份不能省的原因。

运维上还有两件配套事：`vm.overcommit_memory = 1`（防 fork 失败，见第二节实测警告）；关闭透明大页 THP（Redis 官方警告它会造成 fork 后的复制延迟放大），云主机镜像里要固化这两项内核参数。

## 五、备份：持久化不等于备份

持久化文件在同一块盘上，机器损坏、误删目录、逻辑删除（DEL 一大片键）都救不回来。备份要做的是把文件复制到别处：

1. 定时触发 `BGSAVE`（或依赖 save 规则），保证 dump.rdb 新鲜；
2. 把 `dump.rdb` 复制到备份机或对象存储，文件名带时间戳；
3. AOF 同样归档：直接打包 `appendonlydir` 目录（含 manifest），恢复时按清单组合；
4. 每次备份后跑 `redis-check-rdb` / `redis-check-aof` 校验，校验不过的备份等于没有；
5. 定期做恢复演练：起一个空实例，把备份文件放进 dir，启动后比对键数。

一个最小可用的每日备份脚本骨架：

```bash
#!/bin/sh
BACKUP_DIR=/data/backup/$(date +%F)
mkdir -p "$BACKUP_DIR"
redis-cli -p 17379 -a "$REDIS_PASSWORD" --no-auth-warning BGSAVE
# 等 BGSAVE 完成（轮询 rdb_bgsave_in_progress 变 0）
while [ "$(redis-cli -p 17379 -a "$REDIS_PASSWORD" --no-auth-warning \
      INFO persistence | grep -c 'rdb_bgsave_in_progress:0')" -ne 1 ]; do
  sleep 1
done
cp /data/dump.rdb "$BACKUP_DIR/dump.rdb"
cp -r /data/appendonlydir "$BACKUP_DIR/"
redis-check-rdb "$BACKUP_DIR/dump.rdb" >/dev/null || echo "RDB 备份校验失败" >&2
find /data/backup -maxdepth 1 -mtime +14 -exec rm -rf {} \;   # 保留 14 天
```

云上还有一层：对数据盘做快照，防整盘故障。快照不替代文件级备份（恢复粒度粗），两者叠加。

![分层备份流程：触发、拷贝、校验、演练](assets/rp-05-backup-layers.drawio.svg)

## 六、数据迁移：按停机窗口选方案

迁移场景各不相同，方案按两个问题收敛：能不能接受停机窗口，源目标版本是否一致。

| 方案 | 做法 | 适用 | 特点 |
|------|------|------|------|
| RDB 冷迁 | 源 BGSAVE，拷 dump.rdb 到目标 dir，重启目标加载 | 可停机、版本一致或兼容 | 最简单，窗口=停机时间 |
| 主从同步热迁 | 目标 `REPLICAOF 源` 全量+增量同步，切换时 `REPLICAOF NO ONE` | 不停机、版本兼容 | 在线最平滑，注意目标变成只读 |
| DUMP + RESTORE | 客户端逐键 `DUMP` 取序列化值，`RESTORE` 到目标 | 键数量可控、需要按规则筛选 | 灵活，注意目标 TTL 要用 RESTORE 参数保留 |
| MIGRATE | 源实例上执行 `MIGRATE host port key db timeout [COPY] [REPLACE]` | 单实例到单实例，逐键在线搬 | 原子操作，内部即 DUMP+RESTORE |
| redis-shake | 专用同步工具，全量+增量持续同步 | 大规模、跨版本、集群对集群 | 双写校验、限速，生产首选 |

`MIGRATE` 的实测（两个临时单实例之间，源 17399、目标 17398）：

```text
127.0.0.1:17399> MIGRATE 127.0.0.1 17398 migrate:key 0 5000
OK
源 17399 exists: 0    目标 17398 exists: 1    值: hello-cluster

127.0.0.1:17399> MIGRATE 127.0.0.1 17398 migrate:list 0 5000 COPY
OK
源 17399 exists: 1    目标 17398 exists: 1
```

不带 `COPY` 是移动（源删除），带 `COPY` 是复制（两边都有）；`REPLACE` 用于目标键已存在时覆盖。

选型提示：版本跨大版本（比如 6.x 到 7.x）优先 redis-shake 或主从同步（复制协议向下兼容性有限，先在预发验证）；Cluster 之间迁移按槽路由逐节点同步，或直接用 redis-shake 的集群模式；只有几个 GB 又能停机，RDB 冷迁最省事。

![数据迁移方案选型决策](assets/rp-06-migration-decision.drawio.svg)

## 七、常见问题与场景化问答

**BGSAVE 失败，日志提示 fork 不能分配内存。** 场景：内存水位高的机器上快照突然失败。分析：内核未开内存超配，fork 需要为子进程预留页表被拒（实测启动警告见第二节）。解决思路：`sysctl vm.overcommit_memory=1` 并写入 /etc/sysctl.conf；同时避免把 maxmemory 顶满物理内存，给 fork 和复制页留余量。

**everysec 是不是最多丢一秒数据。** 场景：评估灾难恢复目标。分析：正常情况 fsync 每秒一次，丢失窗口约 1 秒；但极端情况（fsync 卡住两秒，或 AOF 写线程被阻塞）会退化为丢失两秒。解决思路：对丢失零容忍的键另想办法（写后同步落地关系库），不要指望 AOF 提供事务级保证。

**AOF 重写期间写入安全吗。** 场景：担心重写时新写入丢失。分析：重写期间新命令同时写进主 AOF 和重写缓冲区，重写完成后把缓冲区追加进新文件再原子替换，全程不丢。解决思路：放心用，但注意重写瞬间的 fork 阻塞（与 BGSAVE 同理），大内存实例安排在低峰自动触发。

**重启后键比预期少。** 场景：恢复后应用报部分数据缺失。分析：优先级是 AOF 高于 RDB，若 AOF 开着但文件尾部断电损坏，Redis 可能拒绝启动或截断。解决思路：`redis-check-aof --fix` 修复尾部；还不行回退最近备份并接受窗口内丢失；同时检查 maxmemory-policy，noeviction 满了会拒绝写入，看似「丢数据」其实是写不进去。

**备份文件拷到新机器恢复不了。** 场景：换机演练时实例起不来。分析：常见三个原因，AOF 目录没带 manifest（7.x 多部件文件缺一不可）、dir 路径权限不对、跨大版本加载不兼容的 RDB。解决思路：整个 appendonlydir 目录打包；恢复前用 check 工具校验；跨版本用 redis-shake 迁移代替直接加载文件。

**MIGRATE 大量键太慢。** 场景：逐键 MIGRATE 千万级键。分析：MIGRATE 单键往返一次，网络延迟被放大千万倍。解决思路：改用 redis-shake 做批量同步；或临时实例对之间用管道批量 DUMP/RESTORE；Cluster 内部的键移动交给 reshard（它内部就是按槽批量搬运）。

**能不能只靠主从复制不做备份。** 场景：有人说副本就是备份。分析：主从复制防机器故障，防不了误操作：DEL FLUSHALL 会被忠实地复制到每个副本。解决思路：备份必须落到独立介质并带版本保留，副本、持久化、备份三层各管一类故障。

## 八、小结

- 故障分层看恢复：进程挂靠副本、机器挂靠本机持久化、全集群挂靠持久化文件，一层都不能裸奔。
- RDB 靠 fork 与写时复制出快照，恢复快但有丢失窗口；`vm.overcommit_memory=1` 是它的前置条件。
- AOF 按 everysec 落盘最多丢约 1 秒；7.x 的多部件结构（base.rdb + incr.aof + manifest）就是混合持久化。
- 重启加载顺序 AOF 优先于 RDB；巡检盯 `aof_last_write_status` 与 `rdb_last_bgsave_status`；文件用 check 工具校验。
- 备份是独立于持久化的一层：BGSAVE 后拷走、校验、留版本、做演练，误删只有这层能救。
- 迁移按停机窗口与版本差异选：冷迁最省事，主从热迁最平滑，redis-shake 管大规模与跨版本。
- 副本防机器故障，持久化防重启丢失，备份防误删，三层各司其职，互相不可替代。
