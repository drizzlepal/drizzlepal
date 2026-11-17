# 数据持久化：通用仓储基类与 Liquibase 追加式演进

> 归档自 `content-009`｜标签：数据库

写业务代码时，改动是自由的：改错回滚、重跑、扔掉重写都行。schema 不行。一条 changeset 被执行的那一刻起，就从「可修改的源码」变成了「历史记录」。不认这条界线，后面关于迁移的讨论都是空谈。

## 一、代码能回滚，schema 不能

代码可以回滚、可以重试、可以整个废弃；schema 的生命由演进顺序定义——第 3 条 changeset 在第 2 条之后跑，这个顺序本身就是事实的一部分。

所以规则只有一条：**只能追加，不能回写**。已经跑过的 changeset 文件，一个字符都不改。

## 二、回写为什么必败

Liquibase 在 `DATABASECHANGELOG` 表里给每条 changeset 存一个校验和。你回写了历史文件，下一次启动时所有跑过它的环境会同时报 checksum mismatch。不是「可能有风险」，是确定会发生。

DEV 环境可以清库重来，所以本地改历史文件经常「没事」；生产不行。这个差异让问题特别阴险：本地全绿，上线才炸。部署脚本里有个逃生口——compose 起来时做 `down -v`，连数据卷一起删掉。这能绕开校验和，但前提是「这个环境可以重建」。生产没有这个前提。

追加式演进的收益是让「重放历史」永远可用：新建一个环境，从空库跑到最新，随时可以。

![追加式演进：新文件说话，旧文件不动](assets/04-changelog-flow.svg)

## 三、基类收敛了什么

仓储侧围绕三个类：`BaseDO`（主键、`deleted`、创建/更新时间）、`BaseAuditDO`（再加 `created_by` / `updated_by` / `deleted_by` / `deleted_at`）、`BaseMybatisPlusRepository`（流程）。

`saveOrUpdate` 先 `selectById` 判存在性，然后分三支：

- 不存在 → 置 `deleted=false`、写创建时间、调 `beforeCreate`、`insert`；
- 存在但已软删 → 恢复 `deleted=false`、保留原 `createdAt`、调 `beforeUpdate`、`updateById`；
- 存在且活跃 → 保留 `createdAt` 与 `deleted`、刷新 `updatedAt`、调 `beforeUpdate`、`updateById`。

审计字段就落在那两个钩子里，子类只补自己的部分。操作人统一从令牌上下文取：

```java
String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
```

注意是 `userId`，不是 username——username 能改，改完历史审计就断链了。另外，审计列不能靠 mapper.xml 里手写 SQL 绕过：有审计列的表，所有写入路径都得经过基类，否则迟早有一条路写出来的行没有操作人，而且没人发现。

软删除统一走 `softDeleteById`：置 `deleted=true`、刷新 `updated_at`，不做物理删除。

## 四、软删除撞上唯一约束

软删除后，那条记录还在表里。`name` 上的普通唯一索引会继续占着这个名字，用户删掉一个标签再想建同名的，直接冲突。

PG 的部分唯一索引正好解决：

```sql
CREATE UNIQUE INDEX uk_tag_name ON tag (name) WHERE deleted = false;
```

历史名可复用，活跃行仍唯一。

这里有个具体的坑：Liquibase 的 `<createIndex>` **没有 `where` 参数**。本仓 pom 里 liquibase-core 是 5.0.1，master changelog 的 `schemaLocation` 指向 4.23 的 XSD，这两份 XSD 里 `createIndex` 都只接受 `tableName`、`indexName`、`unique`、`clustered`、`tablespace`、`using`、`associatedWith`。写 `where` 会在解析阶段被校验拦下，别指望它。

所以部分唯一索引一律走内联 SQL：

```xml
<changeSet id="tag-0003-partial-unique" author="drizzlepal">
  <sql dbms="postgresql"><![CDATA[
    CREATE UNIQUE INDEX uk_tag_name ON tag (name) WHERE deleted = false;
  ]]></sql>
</changeSet>
```

## 五、另外三处容易写错

**乐观锁写回。** update 的 where 里带 `version = 当前值`，但内存实体写回时忘了加一：SQL 成了 `set version = 3 where id = ? and version = 3`。第一次能成功，第二次也「成功」——因为版本号从来没动过，并发检查等于不存在。规则很硬：读出来的 version 加一，写回去。

**MyBatis-Plus 的 lambda。** 条件构造器用 `Entity::getXxx` 方法引用是安全的；把 lambda 表达式塞进属性解析路径，在 Java 17 下可能反推不出属性名——合成方法的名字里没有原始签名信息，序列化阶段抛 `OgnlException`。这类报错出现在运行时而不是编译期，一旦进了生产就是整条查询挂掉。统一用方法引用，成本为零。

**JDBC 连接要显式声明 schema。** 每个域一条 URL，带 `currentSchema`：

```
POSTGRES_DOMAIN_AUTH_JDBC_URL=jdbc:postgresql://127.0.0.1:15450/postgres?currentSchema=auth
```

schema 归属是部署的一部分，不是兜底项。留一个「没配就走 public」的默认值，等于给串库留后门：单体模式下所有域都在 public，出问题时你分不清是哪一行、哪个域写的。

![仓储规约：基类收敛流程，约束落在地上](assets/04-repository.svg)

## 六、失败的迁移也是判例

追加式还有一个不太被提的价值：它承认迁移会失败，并且把失败留在原地。

某条 changeset 当时想当然，后来发现索引建错了、字段类型选窄了，正确做法是再写一条去修。那条错的还在 `DATABASECHANGELOG` 里，标记着「这里曾经这么想过」。把它改对，看起来是清洁，实际是把这段历史的地址抹掉了——下次有人问「这个字段为什么是 varchar(64)」，没有任何线索。

## 七、起手式只有一个

下一个需求来时，不管动的是 schema、seed 还是资源绑定，第一步都一样：

1. 新建一个版本号更高的 changeset 文件，不改旧的；
2. 在 `db.changelog-master.xml` 里追加 include；
3. 写 `<rollback>`。

第三条本仓做得不好：现有 changeset 大多没有 rollback，回滚只能靠人肉，而人肉回滚在生产上通常等于不回滚。这是笔已知的欠账，不是规范写得不够清楚。

做到这三步，回放能力就一直在；省掉任何一步，下次重建环境时都要重新付账。
