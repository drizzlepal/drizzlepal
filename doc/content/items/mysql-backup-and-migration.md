# MySQL 备份与迁移：从 mysqldump 到时间点恢复

> 归档自 `drizzlepal-tech-blog` | 标签：MySQL、数据库、运维

数据库丢数据的新闻隔几个月就有一条：误删库跑路、备份文件损坏、恢复演练从来没做过。备份这件事的价值不在「做了备份」，而在「恢复得回来」。本文所有命令在容器里的 MySQL 8.0.46 真实实例上执行：mysqldump 的关键参数、不带 `--databases` 的经典翻车现场、binlog 时间点恢复的完整演练，以及备份与迁移的方案选型。

## 一、备份先分层

谈工具之前先分层，每层回答不同的问题：

| 层 | 工具 | 解决什么 | 特点 |
|----|------|---------|------|
| 全量逻辑备份 | mysqldump / mysqlpump / mysqlsh | 整库结构和数据可重放 | 通用性最好，库大小敏感 |
| 全量物理备份 | XtraBackup / 冷拷 / 快照 | 按文件复制，恢复快 | 体量大时比逻辑备份快得多 |
| 增量备份 | binlog | 备份之后的变更流 | 时间点恢复的基础，默认开启 |

MySQL 8.0 起 binlog 默认开启（实测 `log_bin ON`），格式默认 ROW（记录行变更），保留期默认 30 天（实测 `binlog_expire_logs_seconds 2592000`）。这意味着一个日常的备份组合是：每日全量 + 持续存在的 binlog，恢复时全量打底、binlog 补增量。

![三层备份形态与各自职责](assets/mybk-01-backup-layers.drawio.svg)

## 二、mysqldump 实战

逻辑备份导出的是 SQL 语句，任何 MySQL 都能执行，是通用性最好的备份形态。标准参数组合：

```bash
mysqldump --single-transaction --routines --triggers --master-data=2 \
  -uroot -p shop > shop_full.sql
```

| 参数 | 作用 | 备注 |
|------|------|------|
| `--single-transaction` | 用一致性快照读导出 InnoDB，不锁表 | InnoDB 专属；MyISAM 表要用 `--lock-all-tables` |
| `--routines` | 导出存储过程和函数 | 默认不导，漏了恢复就缺 |
| `--triggers` | 导出触发器 | 默认开启，显式写出防呆 |
| `--master-data=2` | 把 binlog 位点写成注释写进文件 | 时间点恢复的锚点，`=1` 则不注释直接生效 |
| `--databases 库名` | 连 CREATE DATABASE 一起导 | 不加就是本次实测翻车点 |

实测文件头（8.0.46）与位点行：

```text
-- MySQL dump 10.13  Distrib 8.0.46, for Linux (x86_64)
22:-- CHANGE MASTER TO MASTER_LOG_FILE='binlog.000002', MASTER_LOG_POS=4494;
47:INSERT INTO `orders` VALUES (1,1001,99.00,'PAID','2026-12-25 05:17:19'), ...
```

`--single-transaction` 的原理值得展开：它在导出开始时开启一个 REPEATABLE READ 事务，InnoDB 的多版本机制让这个事务始终读同一份快照，导出过程中业务照常写入，但导出内容停在开始那一刻。整个导出不锁一张表，这是 InnoDB 表在线备份的基础。代价是导出期间要保留老版本数据，长事务会推高 undo 历史链，超大库导出要避开写高峰。

![--single-transaction 的一致性快照读原理](assets/mybk-02-single-transaction.drawio.svg)

**不带 `--databases` 导出，恢复时直接翻车。** 实测把 `shop` 库的备份恢复回去：

```text
mysql -e 'DROP DATABASE shop;'
mysql shop < shop_full.sql
ERROR 1049 (42000): Unknown database 'shop'
```

原因很直接：不加 `--databases` 时文件里只有 `USE` 之前的表结构，没有 CREATE DATABASE 与 USE 语句，目标库不存在就直接报错。两个修法：手工建库后再导入，或者导出时就带上 `--databases shop`，实测文件里会出现：

```text
22:CREATE DATABASE /*!32312 IF NOT EXISTS*/ `shop` ...
24:USE `shop`;
```

顺带一个实测验证：带 `--routines` 导出的文件恢复后，存储过程可用（实测 `CALL shop.count_orders()` 正常返回）。

条件导出单表部分数据用 `--where`：

```bash
mysqldump --single-transaction --where="id<=3" shop orders
```

实测导出的 INSERT 只含 id 1 到 3 的三行，做数据订正和单表搬迁时好用。

## 三、binlog 与时间点恢复

时间点恢复（Point-In-Time Recovery，PITR）回答的问题是：恢复到误操作发生前的任意时刻。流程固定三步：恢复最近全量、从全量位点重放 binlog、停在误操作之前。用实测的完整演练说明。

**① 备份时记录位点。** `--master-data=2` 写下的那一行就是恢复的出发点：

```text
-- CHANGE MASTER TO MASTER_LOG_FILE='binlog.000002', MASTER_LOG_POS=8076;
```

**② 备份之后正常写入两条数据，然后模拟误操作。**

```text
INSERT ... → 7 行
DELETE FROM shop.orders → 0 行
```

**③ 看清 binlog 里发生了什么。** 实测 `SHOW BINLOG EVENTS` 的输出（STATEMENT 格式，ROW 格式下看到的是行事件）：

```text
Log_name       Pos   Event_type      End_log_pos  Info
binlog.000002  8076  Anonymous_Gtid  8155   SET @@SESSION.GTID_NEXT= 'ANONYMOUS'
binlog.000002  8155  Query           8241   BEGIN
binlog.000002  8241  Intvar           8273   INSERT_ID=6
binlog.000002  8273  Query            8431   INSERT INTO shop.orders (user_id, amount) VALUES (3001, 18.00), (3002, 36.00)
binlog.000002  8431  Xid              8462   COMMIT /* xid=401 */
binlog.000002  8462  Anonymous_Gtid   8541   SET @@SESSION.GTID_NEXT= 'ANONYMOUS'
binlog.000002  8541  Query            8619   BEGIN
binlog.000002  8619  Query            8715   DELETE FROM shop.orders
binlog.000002  8715  Xid              8746   COMMIT /* xid=407 */
```

误删事务从位点 8462 开始。重放时停在它之前即可：`mysqlbinlog --start-position=8076 --stop-position=8462 binlog.000002 | mysql`。

**④ 恢复演练实测。** 全量还原回到 5 行，重放 binlog 增量后回到 7 行，两条备份后写入的数据完好。

这里有一个实测踩到的环境坑：官方 `mysql:8.0` Docker 镜像里没有 `mysqlbinlog`，导出前要先把 binlog 文件拷出来，放到装有完整客户端的机器上执行重放。这不是文档问题，是镜像裁剪，生产里会一直遇到。

![时间点恢复：全量位点、binlog 重放与停止位点](assets/mybk-03-pitr.drawio.svg)

## 四、其他备份手段

**MySQL Shell 并行备份。** 镜像自带的 mysqlsh 是官方新推的路线，`util.dumpInstance` 多线程导出，实测输出是一组带元数据的文件（`@.sql`、`@.post.sql`、`@.done.json` 等），恢复用 `util.loadDump` 对应导入，配合 `threads` 参数吞吐远高于单线程 mysqldump，大库优先考虑。

**XtraBackup 物理热备。** 逻辑备份要「导出 SQL 再执行」，物理备份直接复制 InnoDB 数据文件，恢复是文件级拷贝。几十 GB 以上的库，物理备份的速度优势是数量级的。Percona XtraBackup 8.0 配 MySQL 8.0，全量加增量都支持，是中大规模 MySQL 备份的事实标准。

**可传输表空间。** 单表搬迁专用：源端 `FLUSH TABLES t FOR EXPORT` 后把 `.ibd` 文件拷走，目标端 `IMPORT TABLESPACE` 挂载，跳过 SQL 层，大表迁移最快的路径。

**存储层快照。** LVM 快照或云盘快照拷的是整个数据目录，粒度粗、要求恢复时整实例还原，适合做「最后兜底」层，不能替代前几种。

## 五、备份策略

把前面的手段组合成日常策略：

- 每日一次全量（大库用 XtraBackup，小库 mysqldump 足够），binlog 全程累积增量；
- 备份文件立即拷离本机（异机或对象存储），机器损坏时本机备份等于没有；
- 每次备份后校验：mysqldump 文件能 `mysql < 文件` 走一遍恢复演练才算数，XtraBackup 用 `--prepare` 校验；
- 保留策略按恢复目标定：30 天 binlog 配 7 到 30 天全量是常见起点；
- 每季度真做一次完整恢复演练，演练要计时。

![每日全量 + binlog 增量的时间轴策略](assets/mybk-04-backup-strategy.drawio.svg)

## 六、迁移方案选型

迁移与备份共享底层手段，多出「业务切换」这一步。按停机窗口选：

| 方案 | 做法 | 适用 | 停机窗口 |
|------|------|------|---------|
| dump 冷迁 | 导出 SQL 到目标执行 | 库小、版本兼容 | 秒到分钟级（切换时间） |
| 主从同步热迁 | 目标作为源的副本，持续追平后切流量 | 不停机、版本兼容 | 接近零 |
| 物理文件迁 | XtraBackup 恢复或表空间传输 | 大库、同版本 | 分钟级 |
| 同步工具 | canal 解析 binlog 写目标、CloudCanal / DataX | 跨异构、长时间双跑 | 接近零 |

**主从热迁**是把迁移做成高可用的形态：目标实例 `CHANGE REPLICATION SOURCE TO`（8.0.22+ 前是 CHANGE MASTER TO）挂到源实例，先全量再增量持续追平；切换时应用改连接串，反向再搭一条主从防回切。双写校验是稳态：用工具（pt-table-checksum 类）比对两边数据，确认追平再切。

**不停机迁移**的通用五步：新旧双写（先写旧为准）→ 存量搬迁 → 增量追平 → 校验比对 → 切读切写、下线旧写。这套路子对 MySQL 之间、MySQL 到异构存储都通用，成本在双写与校验代码上。

![迁移方案选型决策](assets/mybk-05-migration-decision.drawio.svg)

## 七、常见问题与场景化问答

**恢复时报 Unknown database。** 场景：本文实测翻车现场。分析：dump 文件不含建库语句。解决思路：恢复前手工建库，或导出加 `--databases`；跨环境恢复时后者更省事，但要注意目标库名可能不同。

**mysqldump 把库锁住了。** 场景：业务高峰期备份出现锁等待。分析：InnoDB 表没加 `--single-transaction` 时，mysqldump 会默认 `--lock-tables`，按库逐个加本地锁；或者库里混着 MyISAM 表，事务不生效。解决思路：InnoDB 全加 `--single-transaction`；混引擎库分表处理，MyISAM 表单独用 `--lock-all-tables` 在低峰导。

**逻辑备份恢复太慢。** 场景：几百 GB 的 dump 文件恢复要半天。分析：SQL 重放受单线程与索引维护拖累。解决思路：换物理备份（XtraBackup 文件级恢复）；或 mysqlsh 的 loadDump 并行导入；恢复前可临时关闭 binlog 与唯一性检查再打开，用恢复演练计时验证。

**时间点恢复能精确到误删前一刻吗。** 场景：误删发生在中午 12:03，想恢复到 12:02:59。分析：可以，binlog 逐事件重放，`--stop-position` 停在误操作事务的起始位点（本文实测的 8462）。解决思路：先用 SHOW BINLOG EVENTS 定位误操作位置，再重放；ROW 格式下事件不直接可读，用 mysqlbinlog 的 decode 输出确认位置。

**容器环境找不到 mysqlbinlog。** 场景：本文实测坑。分析：官方镜像裁剪了这个二进制。解决思路：把 binlog 文件 docker cp 出来，到完整客户端环境执行重放；或镜像里安装完整客户端包。

**binlog 会不会把磁盘吃满。** 场景：写繁忙的实例 binlog 增长很快。分析：默认保留 30 天（实测值），高写入下确实占空间。解决思路：按 RPO 缩短 `binlog_expire_logs_seconds`；同时 binlog 也是主从复制的载体，过期时间必须覆盖「最久未同步的从库」与「最旧的全量备份加恢复窗口」两者的需求。

**迁移到新版本要注意什么。** 场景：8.0 升 8.4 或降回 5.7。分析：向上一般兼容，向下必踩新语法新特性。解决思路：主从热迁让新版本做从库追旧版本数据，校验后切换；降级先在预发全量导入加应用回归；跨大版本别直接物理迁（文件格式不通用），走逻辑或同步链路。

## 八、小结

- 分层记：逻辑备份通用、物理备份快、binlog 管增量与时间点，三层组合成完整策略。
- mysqldump 三件套：`--single-transaction` 保在线不锁表，`--routines --triggers` 保对象完整，`--master-data=2` 留恢复锚点。
- 实测两个坑记牢：不带 `--databases` 恢复报 Unknown database；官方镜像里没有 mysqlbinlog。
- PITR 固定三步：全量打底、binlog 重放、停在误操作位点之前，演练过了才算会。
- 备份文件必须异机存放，未校验的备份不算备份。
- 迁移按窗口选：可停机走 dump 冷迁，不停机走主从热迁，异构与长期双跑交给同步工具。
