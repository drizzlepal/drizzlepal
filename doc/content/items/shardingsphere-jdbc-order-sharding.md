# ShardingSphere-JDBC 分库分表实战：从 InnoDB 页大小算出单表行数红线

> 归档自 `drizzlepal-tech-blog` | 标签：ShardingSphere、MySQL、分库分表、InnoDB、Java

单表涨到千万行后查询变慢，这笔账其实算得出来：InnoDB 默认 16KB 一页，一页放多少行、B+ 树长到几层，直接决定一次查询要碰多少个页。本文先算清这笔账，再以一个订单系统为例，把 ShardingSphere-JDBC 从接入配置、SQL 路由原理到迁移扩容完整讲一遍。

## 一、先算账：InnoDB 为什么在 2000 万行附近开始吃力

### 1.1 一页能放多少行

InnoDB 把数据和索引都存在 16KB 的页里（默认 `innodb_page_size`，可选 4KB 到 64KB）。一页并不全归行数据：文件头 38B、页头 56B、Infimum/Supremum 两条系统记录 26B、文件尾 8B，再加页目录（每 4~8 行占一个 2B 槽位），固定开销约 130B，真正放行的空间约 16.2KB。

一行占多少字节，决定一页挤得下多少行。以一个订单行为例（示意列结构）：

| 列 | 类型 | 存储开销（约） |
|------|------|------|
| id | BIGINT | 8B |
| buyer_id | BIGINT | 8B |
| seller_id | BIGINT | 8B |
| order_no | VARCHAR(32) | 33B（1B 长度前缀 + 32 字符） |
| amount | DECIMAL(12,2) | 6B |
| status | TINYINT | 1B |
| created_at | DATETIME | 5B（紧凑存储） |
| updated_at | DATETIME | 5B |

字段合计约 74B，再算 Compact 行格式的记录头 5B、可空位图、变长长度列表，约 80B。真实订单表往往还有收货地址快照、发票信息、扩展 JSON 等列，行宽按 100B 估是常见的工程取值。于是：

- 16.2KB ÷ 100B ≈ 160 行/页；
- 行宽涨到 1KB（带详情快照、大扩展字段的表很常见），一页只剩 16 行。

![InnoDB 16KB 页结构与每页行数的换算](assets/ss-01-innodb-page.drawio.svg)

### 1.2 三层 B+ 树装多少行：2000 万的出处

聚簇索引的非叶子页里不存整行，只有「主键值 + 子页指针」。按 BIGINT 8B、指针 6B 估算，一条 14B，一页约 1,170 条，这个数字就是 B+ 树的扇出。

三层 B+ 树的容量上限：

- 第 1 层：根页 1 页；
- 第 2 层：1,170 页；
- 第 3 层（叶子页）：1,170 × 1,170 ≈ 137 万页，行数据全在这一层。

总行数 = 叶子页总数 × 每页行数。行宽 1KB（每页 16 行）时，137 万 × 16 ≈ 2,190 万行。流传很广的「单表别超过 2000 万」就是这道乘法。换成 100B 的窄行，每页 160 行，三层树能装约 2.2 亿行。

所以 2000 万不是铁律，它隐含着「行宽 1KB 左右」这个前提。换算公式记这一条就够：

```text
单表行数上限 ≈ 1,170^(h-1) × (16KB ÷ 行宽)
```

h 是 B+ 树高度。自己的表离 4 层树还有多远，代入行宽一乘就知道。

![B+ 树高度与单表容量：2000 万经验值的推导](assets/ss-02-btree-capacity.drawio.svg)

### 1.3 真正的墙是缓冲池，不是树高

有人会问：树高从 3 变 4，一次主键点查只是多读一页，有什么大不了？单看点查确实如此。4 层树的前两层加起来才 1,171 页、约 18MB，基本常驻内存。叶子页才是大头：2,000 万行 × 1KB = 20GB 叶子页；buyer_id、order_no、created_at 这些二级索引各自又是一棵 B+ 树，叶子页只存「索引列 + 主键」，行窄页密，三个索引合计约 2GB。单表总量 22GB 上下，就吃掉一台 32GB buffer pool 实例的大半，而这台实例还承载着用户、商品等几十张表；buffer pool 只有 8~16GB 的实例更是注定装不下。

热页被反复换出后，按 buyer_id 的列表查询从内存命中退化成随机磁盘 IO，机械盘毫秒到十毫秒级的单次寻道让 P99 崩得很快，SSD 好一个量级，但随机读打满带宽后同样崩。行数增长还在另外三个地方同时收紧：

| 环节 | 随行数恶化的表现 |
|------|------|
| DDL | Online DDL 或 gh-ost 的耗时、资源占用线性上涨，变更窗口越来越难约 |
| 备份与恢复 | 逻辑备份变慢，恢复演练时间拉长，重来一次的成本翻倍 |
| 主从复制 | 大事务回放变慢，高峰期延迟秒级起步，从库读到的就是旧数据 |

所以工程上另有一条更保守的线：阿里 Java 开发手册建议单表超过 500 万行或容量超过 2GB 考虑分库分表。500 万是提前动手的工程线，给 DDL、备份、扩容留余量；2000 万是 1KB 行宽下三层 B+ 树的估算线。两条线是宽严之别，不冲突。内存大、行窄的实例扛到四千万行没感觉也正常；DDL 频繁、主从延迟敏感的系统，一千万行就该着手准备。

动手拆之前照例把常规手段用尽：索引优化、SQL 治理、读写分离、冷数据归档（本库《MySQL 分库分表》一文有完整清单）。这些做完还顶不住，再动手拆，因为分库分表的复杂度是指数级的，返工成本极高。

## 二、ShardingSphere-JDBC 是什么

### 2.1 客户端和代理的差别

分库分表中间件按部署形态分两类，Apache ShardingSphere 一个项目把两种都做了：

| 形态 | 部署位置 | 代表 |
|------|------|------|
| 客户端 | jar 内嵌在应用进程，应用直连各分库 | ShardingSphere-JDBC |
| 代理 | 独立部署的中间层，应用把它当成一个 MySQL 连 | ShardingSphere-Proxy、MyCat |

ShardingSphere-JDBC 的定位是「增强的 JDBC DataSource」：应用启动时把它装配成数据源，SQL 解析、路由、改写、归并全部发生在应用进程内，没有独立进程，也没有额外的网络一跳。代价是它跟应用绑死，Java 以外的语言没有官方客户端，异构系统要么换 Proxy，要么应用层自写路由。

Proxy 把自己伪装成一个 MySQL（默认端口 3307），应用零改造，任何语言的驱动都能连；多出来的一跳网络转发和高可用部署是它的成本。MyCat 停滞多年，新项目基本只在这两者之间选。选型口径：Java 技术栈、追求性能，用 JDBC；异构语言、DBA 要独立管库、应用不能动，用 Proxy。两者共享同一套分片规则语法，先 JDBC 后 Proxy，规则文件大部分可以平移。

![客户端与代理两种模式的架构差异](assets/ss-03-jdbc-vs-proxy.drawio.svg)

### 2.2 接入方式：认准 ShardingSphereDriver

5.x 的接入方式换过一轮：5.3.0 起 Spring Boot Starter 与 Spring Namespace 被移除，官方统一改走原生 JDBC 驱动 ShardingSphereDriver（5.1.2 引入）。以 5.5.x 为例，依赖只有一个：

```xml
<dependency>
    <groupId>org.apache.shardingsphere</groupId>
    <artifactId>shardingsphere-jdbc</artifactId>
    <version>5.5.2</version>
</dependency>
```

Spring Boot 的 application.yml 把数据源交给这个驱动，URL 指向独立的规则文件：

```yaml
spring:
  datasource:
    driver-class-name: org.apache.shardingsphere.driver.ShardingSphereDriver
    url: jdbc:shardingsphere:classpath:sharding.yaml
```

此后业务代码、MyBatis 映射、单测里出现的都是逻辑表名，分片规则对代码不可见。

### 2.3 一条 SQL 的五步旅程

ShardingSphere-JDBC 把一条 SQL 从进到出拆成五步：

1. 解析：词法、语法分析生成语法树（5.x 基于 ANTLR），识别出表名和分片条件；
2. 路由：把分片键值代入分片算法算出目标库表，带分片键走精确路由，不带就广播到全部真实表；
3. 改写：逻辑表替换成真实表，必要时补列，比如分页归并需要的排序键；
4. 执行：在与目标库的连接上执行，多个目标时并发发送；
5. 归并：把多个结果集按排序、聚合、分页语义合并成对上层唯一的结果集。

拿一条查询走一遍（4 库 × 16 表、分片键 buyer_id）：

```sql
SELECT * FROM t_order WHERE buyer_id = 1001 AND status = 1;
```

1001 % 4 = 1 定库 ds_1，1001 % 16 = 9 定表 t_order_9，改写后的真实 SQL 只发到 ds_1 的一张表。同一条 SQL 若不带 buyer_id，路由结果就是 64 张真实表，归并层再做排序与分页。接入期打开 props 里的 sql-show: true，日志会同时打印逻辑 SQL 和实际路由 SQL，核对规则写没写对全靠它。

![一条 SQL 在 ShardingSphere-JDBC 里的五步旅程](assets/ss-04-sql-pipeline.drawio.svg)

## 三、真实场景：订单系统从单表到 4 库 16 表

### 3.1 系统现状与决策

下面是一个典型的中型电商订单系统，数字为示意，重在走通方法。

订单主表 t_order 上线两年攒了 1.1 亿行（日均 15 万单），行宽约 1KB（带商品与地址快照、发票信息），数据量约 110GB。时间线上的信号：

| 行数 | 症状 |
|------|------|
| 约 3,000 万 | 「我的订单」列表偶发 2 秒慢查询，buffer pool 命中率下滑 |
| 约 6,000 万 | 晚间报表扫全表把磁盘 IO 打满，影响线上下单 |
| 约 8,000 万 | gh-ost 加索引 40 分钟起步，高峰主从延迟 10 秒以上，DDL 窗口约不上 |

查询流量统计给出关键输入：92% 的订单查询来自买家端「我的订单」，全部带 buyer_id；卖家和运营侧合计 8%，条件以 seller_id、时间、状态为主。这个分布直接定了两件事：分片键选 buyer_id；卖家侧查询走异构存储，不给分片库增加广播负担。

规模按未来三年预估：峰值日订单 50 万，三年约 5.5 亿行。按单表 1,000 万行的红线反推，至少需要 55 张表，取 2 的幂次方便日后成倍扩容，定为 4 库 × 16 表共 64 张真实表，三年后单表约 860 万行，仍在红线内。一库一实例，写压与磁盘容量都好评估，每个实例再挂从库，报表类重读走从库。

### 3.2 表结构与分片设计

订单相关的三张表一起设计：

| 表 | 定位 | 分片方式 |
|------|------|------|
| t_order | 订单主表 | buyer_id 哈希取模分库分表，主键交给 ShardingSphere 内置 SNOWFLAKE 生成 |
| t_order_item | 订单明细 | 与主表同一分片键、同一套取模规则，配置成绑定表，join 不出片 |
| t_config | 字典表（店铺配置、退换货原因） | 配置成广播表，每个库存全量 |

order_no 用基因法发号：把 buyer_id 对 64 取模的值 g（0~63，6 位信息）编进订单号低位。拿到订单号就能取出 g，g % 4 是库号、g % 16 是表号，按订单号查详情同样精确路由，不必广播。代价是 t_order 的分片策略要从 standard 换成 complex（shardingColumns 配 buyer_id,order_no），算法换 CLASS_BASED 自定义实现，基因抽取逻辑与发号器共用同一段代码，单测锁死。

卖家与运营侧查询（8%）不进分片库：canal 订阅 binlog，把订单宽表同步到 Elasticsearch，店铺订单页、运营报表走 ES 检索（数据同步方案同本库《ES + Spring Boot 全文检索》一文）。

### 3.3 sharding.yaml

基础版先只按 buyer_id 路由，规则如下（基因扩展见下一节的说明）：

```yaml
mode:
  type: Standalone          # 有注册中心时可换 Cluster，多实例共享并持久化分片规则

dataSources:
  ds_0:
    dataSourceClassName: com.zaxxer.hikari.HikariDataSource
    driverClassName: com.mysql.cj.jdbc.Driver
    jdbcUrl: jdbc:mysql://10.0.0.11:3306/order_db_0?useSSL=false&serverTimezone=Asia/Shanghai
    username: order_app
    password: ${ORDER_DB_PASSWORD}
  ds_1:
    dataSourceClassName: com.zaxxer.hikari.HikariDataSource
    driverClassName: com.mysql.cj.jdbc.Driver
    jdbcUrl: jdbc:mysql://10.0.0.12:3306/order_db_1?useSSL=false&serverTimezone=Asia/Shanghai
    username: order_app
    password: ${ORDER_DB_PASSWORD}
  ds_2:
    dataSourceClassName: com.zaxxer.hikari.HikariDataSource
    driverClassName: com.mysql.cj.jdbc.Driver
    jdbcUrl: jdbc:mysql://10.0.0.13:3306/order_db_2?useSSL=false&serverTimezone=Asia/Shanghai
    username: order_app
    password: ${ORDER_DB_PASSWORD}
  ds_3:
    dataSourceClassName: com.zaxxer.hikari.HikariDataSource
    driverClassName: com.mysql.cj.jdbc.Driver
    jdbcUrl: jdbc:mysql://10.0.0.14:3306/order_db_3?useSSL=false&serverTimezone=Asia/Shanghai
    username: order_app
    password: ${ORDER_DB_PASSWORD}

rules:
- !SHARDING
  tables:
    t_order:
      actualDataNodes: ds_${0..3}.t_order_${0..15}
      databaseStrategy:
        standard:
          shardingColumn: buyer_id
          shardingAlgorithmName: db-buyer-mod
      tableStrategy:
        standard:
          shardingColumn: buyer_id
          shardingAlgorithmName: order-table-mod
      keyGenerateStrategy:
        column: id
        keyGeneratorName: snowflake
    t_order_item:
      actualDataNodes: ds_${0..3}.t_order_item_${0..15}
      databaseStrategy:
        standard:
          shardingColumn: buyer_id
          shardingAlgorithmName: db-buyer-mod
      tableStrategy:
        standard:
          shardingColumn: buyer_id
          shardingAlgorithmName: order-table-mod
  bindingTables:
    - t_order,t_order_item
  broadcastTables:
    - t_config
  shardingAlgorithms:
    db-buyer-mod:
      type: MOD
      props:
        sharding-count: 4
    order-table-mod:
      type: MOD
      props:
        sharding-count: 16
  keyGenerators:
    snowflake:
      type: SNOWFLAKE

props:
  sql-show: true
```

要支持按 order_no 路由，把 t_order 的两处 strategy 换成 complex：

```yaml
      databaseStrategy:
        complex:
          shardingColumns: buyer_id,order_no
          shardingAlgorithmName: order-complex
      tableStrategy:
        complex:
          shardingColumns: buyer_id,order_no
          shardingAlgorithmName: order-complex
```

再在 shardingAlgorithms 下追加 CLASS_BASED 算法（strategy: COMPLEX，algorithmClassName 指向自定义类）：算法收到 buyer_id 直接取模，收到 order_no 先抽 6 位基因再取模，两列同现时任取其一，两条路径算出的目标必然一致。

### 3.4 业务代码

```java
@Mapper
public interface OrderMapper {

    @Insert("INSERT INTO t_order (order_no, buyer_id, seller_id, amount, status, created_at) "
          + "VALUES (#{orderNo}, #{buyerId}, #{sellerId}, #{amount}, #{status}, #{createdAt})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Order order);

    @Select("SELECT * FROM t_order WHERE buyer_id = #{buyerId} "
          + "ORDER BY created_at DESC LIMIT #{offset}, #{size}")
    List<Order> selectByBuyer(@Param("buyerId") long buyerId,
                              @Param("offset") int offset,
                              @Param("size") int size);
}
```

id 不出现在 INSERT 列里，keyGenerateStrategy 让 ShardingSphere 在改写阶段生成主键补进 SQL，useGeneratedKeys 把生成值回填到实体。order_no 由应用里的发号服务生成，基因位随 buyer_id 一起算好。列表查询带 buyer_id，精确路由到单库单表，归并层直接透传。

全文没有出现 t_order_9 这样的真实表名。分页深翻页要留意 LIMIT 语义：不带分片键时各片先取回 from + size 条再归并丢弃，跳页越深代价越大，处理思路见下文问答。

### 3.5 迁移上线：五步双写

1.1 亿行历史数据不可能停机导入，走通用的双写迁移（与本库《MySQL 备份与迁移》《MySQL 分库分表》的五步骨架一致）：

1. 建 64 张空表与规则文件，先以单表模式指向旧库，规则灰度开关就位；
2. 开启双写：下单链路同时写旧单表与新分片表，旧表为准，新表失败落补偿表重投；
3. 存量按主键区间分批搬迁，增量靠双写追平，行数与抽样校验通过；
4. 读流量按比例灰度切到分片表，观察 P99 与错误率；
5. 写切换收口，旧表转只读，观察两周后归档下线。

![订单系统拆分后的整体拓扑](assets/ss-05-order-topology.drawio.svg)

## 四、扩容：4 库变 8 库会发生什么

预估总会偏。三年后日订单若到 100 万，单表重新逼近红线，扩容路径是成倍翻库：4 → 8。

取模的数学性质决定了迁移成本：buyer_id % 8 的结果要么等于 % 4 的旧值（留下），要么等于旧值加 4（迁走）。每个旧库恰好裂成两个新库，16 张表在两个新库保留原编号，表内部不重洗，只在库间搬一半行。ShardingSphere 侧的改动只有 sharding-count: 4 → 8 和 actualDataNodes: ds_${0..7}。若不是成倍（比如 4 → 6），取模结果几乎全变，等于全量重新分片，这也是片数建议取 2 的幂的原因。

![成倍扩容：每个旧库恰好一分为二](assets/ss-06-double-expand.drawio.svg)

扩容时机看三个指标：单表行数逼近红线、实例写 QPS 到达容量评估值、磁盘水位过七成。都交给监控提前报警，别等慢查询把用户打疼了才动手。

## 五、常见问题与场景化问答

**按订单号查详情怎么路由。** 场景：用户拿订单号查物流详情，SQL 里没有 buyer_id。分析：order_no 低位编入了 g = buyer_id % 64，g % 4 是库号、g % 16 是表号，信息足够定位唯一物理表。解决思路：把 t_order 的分片策略升级为 complex（shardingColumns: buyer_id,order_no），CLASS_BASED 算法按列分别取值；基因抽取与发号器共用同一段代码，单测锁死两者一致。

**绑定表配了，join 还是广播。** 场景：t_order 与 t_order_item 配了 bindingTables，sql-show 显示 join 仍被拆成多库笛卡尔积。分析：绑定表生效有两个前提，两表的分片键与算法完全一致，且 SQL 本身要携带分片键参与路由，只有绑定配置、没有路由条件时照样广播。解决思路：核对两张表的 shardingAlgorithmName 是否同名；查询补上分片键（WHERE o.buyer_id = ?，或让等值条件覆盖分片键）；再用 sql-show 逐条确认改写后的目标表数量。

**无分片键的后台查询很慢。** 场景：运营后台按手机号查订单，动辄数秒。分析：这类查询被广播到 64 张真实表，连接与归并开销随片数放大，深翻页时每片还要取回足量行再丢弃。解决思路：高频检索条件异构到 ES，运营查询已经落在 ES 上；必须进库的查询加分页与超时保护；报表类重读叠加 READWRITE_SPLITTING 规则挂从库；个别定向查询用 HintManager 把范围缩到单库。

**雪花 ID 列表排序偶发乱序。** 场景：列表按 id 倒序，偶发新单排在旧单后面。分析：雪花 ID 趋势有序而非绝对有序，多实例时钟偏差和序列号是两个独立维度，跨机器不存在严格全序；多实例并发发号还要确认 workerId 互不重复，否则有撞号风险。解决思路：列表排序显式用 created_at；SNOWFLAKE 生成器给每个实例显式配置 worker-id；对时钟敏感的发号器做 NTP 校准并定义回拨处理，改用号段模式也是常见替代。

**跨片事务怎么保证。** 场景：下单同时扣库存、写订单、加积分，落到多个库。分析：ShardingSphere 提供三种事务模式：LOCAL 是默认，各分片各自提交，不保证跨片原子；XA 强一致、同步阻塞；BASE 对接 Seata AT。本方案里订单与明细绑定同片，真正跨片的是订单与库存、账户之间。解决思路：订单主链路用 LOCAL，业务侧以本地消息表或事务消息做最终一致，失败侧落补偿任务重投；必须强一致的金额短事务再上 XA 或 Seata AT/TCC（本库《分布式事务》一文有完整对比），把强一致范围压到最小。

**为什么不上 ShardingSphere-Proxy。** 场景：评审时有同学提议独立部署 Proxy，运维统一收口。分析：Proxy 对应用透明、异构友好，但订单服务是纯 Java 且对下单链路延迟敏感，多一跳转发会直接抬高 P99，还多出一个要做高可用的组件。解决思路：先 JDBC，等出现异构语言共用同一批分片库、或 DBA 要在代理层统一管理变更时再评估 Proxy；两者规则语法同源，真要迁移时 sharding.yaml 大部分可以平移。

**字典表误配成广播表。** 场景：有人把每天写入 10 万次的积分流水表加进了 broadcastTables。分析：广播表每次写要同步写全部 4 个库，写放大直接 4 倍，任一库失败整笔失败，它只适合低频变更的字典数据。解决思路：误配的表改回分片表或迁出分片体系；sharding.yaml 进 git 管理，broadcastTables 名单变更必须有人复核。

## 六、小结

- 2,000 万行是算出来的：16KB 页、约 1KB 行宽、1,170 扇出的三层 B+ 树 ≈ 2,190 万行；行宽变了上限跟着变，公式比口诀可靠。
- 真正的墙是缓冲池装不下叶子页：随机 IO、DDL、备份、主从延迟一起恶化，500 万行的工程线是给这些留余量。
- ShardingSphere-JDBC 是内嵌在应用里的增强数据源，解析、路由、改写、执行、归并五步对业务透明；5.3.0 起统一用 ShardingSphereDriver 接入，规则收在 sharding.yaml。
- 订单系统落地要点：分片键跟着 92% 的查询走（buyer_id），明细配绑定表，字典配广播表，主键交雪花，订单号编基因，卖家查询异构到 ES。
- 扩容只做成倍翻库：4 → 8 时每个旧库恰好一分为二，表不重洗，配置只改 sharding-count 和 actualDataNodes。
- 跨片一致性别指望中间件兜底：LOCAL 加业务层最终一致打底，XA 只留给强一致的短事务。
