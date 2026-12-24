# 事务隔离级别与 Spring 传播机制深度解析

> 归档自 `drizzlepal-tech-blog` | 标签：MySQL、事务、隔离级别、MVCC、Spring、传播机制

事务并发控制里，隔离级别和传播机制常被混为一谈，但它们属于两个层面：隔离级别是数据库的事，管并发事务之间能看到彼此什么数据；传播机制是 Spring 的事，管事务方法互相调用时事务怎么传递。两者都写在 `@Transactional` 上，却互不替代。

全文分三部分：第一部分讲隔离级别，展开 MVCC 与 InnoDB 的加锁细节；第二部分讲 Spring 的七种传播行为、实现原理和常见坑；第三部分把两者放在一起对比。

## 第一部分：事务的隔离性（数据库层面）

### 一、为什么需要隔离

ACID 中的 I（隔离性）要求：并发执行的多个事务，互不干扰，效果上像是一个接一个串行执行的。完全串行性能太差，所以 SQL 标准定义了四个级别，让你在一致性和并发性能之间选择。

### 二、并发事务的三类读问题

| 问题 | 含义 | 例子 |
|------|------|------|
| 脏读 | 读到别的事务未提交的数据 | A 把余额从 100 改成 50（未提交），B 读到 50；A 回滚，B 读到的 50 是不存在的 |
| 不可重复读 | 同一事务内两次读同一行，值不一样（被别人修改或删除并提交） | 第一次读余额 100，第二次读变成 50 |
| 幻读 | 同一事务内两次按同一条件查询，行数不一样（被别人插入并提交） | 第一次查到 5 条，第二次查到 6 条 |

不可重复读针对"已有行的内容变化"，幻读针对"符合条件的行数变化"。另外还有丢失更新（两个事务都读了旧值再各自写回，后者覆盖前者），它是写写冲突，靠锁或乐观锁版本号解决，不由隔离级别单独消除。

![并发事务的三类读问题：脏读、不可重复读、幻读的时序](assets/tx-01-read-problems.drawio.svg)

### 三、四种隔离级别

| 隔离级别 | 脏读 | 不可重复读 | 幻读 |
|----------|------|------------|------|
| 读未提交（READ UNCOMMITTED） | 可能 | 可能 | 可能 |
| 读已提交（READ COMMITTED） | 解决 | 可能 | 可能 |
| 可重复读（REPEATABLE READ） | 解决 | 解决 | 标准里可能，InnoDB 基本解决 |
| 串行化（SERIALIZABLE） | 解决 | 解决 | 解决 |

默认级别：MySQL（InnoDB）是可重复读；Oracle、PostgreSQL、SQL Server 是读已提交。

```sql
SELECT @@transaction_isolation;                              -- 查看（MySQL 8）
SET SESSION TRANSACTION ISOLATION LEVEL READ COMMITTED;      -- 设置当前会话
```

### 四、读未提交

几乎不加保护，读最新的数据，包括未提交的。实际基本不用。

### 五、读已提交与可重复读：靠 MVCC

MVCC（多版本并发控制）让读不阻塞写、写不阻塞读。

每行记录有隐藏列：`DB_TRX_ID`（最后修改它的事务 ID）和 `DB_ROLL_PTR`（回滚指针，指向 undo log 里的旧版本）。一行数据的多个历史版本通过 undo log 串成版本链。

事务执行快照读（普通 `SELECT`）时，生成一个 Read View，判断版本链上哪个版本对自己可见。

Read View 的核心字段：

| 字段 | 含义 |
|------|------|
| m_ids | 生成 Read View 时，活跃（未提交）的事务 ID 列表 |
| min_trx_id | 活跃事务里最小的 ID |
| max_trx_id | 下一个将要分配的事务 ID |
| creator_trx_id | 创建这个 Read View 的事务 ID |

可见性判断（对版本链上的某个版本，看它的 trx_id）：

- `trx_id == creator_trx_id` → 自己改的，可见
- `trx_id < min_trx_id` → 生成 Read View 前就已提交，可见
- `trx_id >= max_trx_id` → 生成 Read View 后才开启的事务，不可见
- `min_trx_id <= trx_id < max_trx_id`：
  - `trx_id` 在 m_ids 里 → 创建时还没提交，不可见
  - `trx_id` 不在 m_ids 里 → 已提交，可见

不可见就顺着版本链找上一个版本，直到找到可见的。

![MVCC 版本链：旧版本留在 undo log，DB_ROLL_PTR 串联，快照读沿链回退](assets/tx-02-mvcc-version-chain.drawio.svg)

两个级别的区别，就在 Read View 什么时候生成：

| 隔离级别 | Read View 生成时机 | 效果 |
|----------|--------------------|------|
| 读已提交 | 每次执行 SELECT 都重新生成 | 每次都能看到最新已提交的数据，所以会有不可重复读 |
| 可重复读 | 第一次快照读时生成，之后一直复用 | 整个事务看到的数据一致，解决了不可重复读 |

![RC 与 RR：Read View 生成时机的差异](assets/tx-03-readview-rc-rr.drawio.svg)

举例：事务 A（ID=100）把 name 改成 B 但未提交；事务 B 此时读取，Read View 的 m_ids 含 100，所以看不到 100 改的版本，沿版本链回退，读到修改前的值。

### 六、当前读与加锁

`SELECT ... FOR UPDATE`、`SELECT ... FOR SHARE`（`LOCK IN SHARE MODE`）、`UPDATE`、`DELETE`、`INSERT` 读取的是最新数据，不能走快照，必须加锁。

| 锁 | 作用 |
|----|------|
| 记录锁（Record Lock） | 锁住索引记录 |
| 间隙锁（Gap Lock） | 锁住索引记录之间的间隙，阻止别人往间隙里插入 |
| 临键锁（Next-Key Lock） | 记录锁 + 间隙锁，可重复读下的默认加锁单位 |

![InnoDB 行锁的三种形态：记录锁、间隙锁、临键锁的加锁范围](assets/tx-04-innodb-locks.drawio.svg)

InnoDB 在可重复读下对幻读的处理：

- 快照读：靠 MVCC，Read View 不变，别人后来插入的行看不见。
- 当前读：靠临键锁，把范围锁住，别人插不进来。

有个特例：事务里先快照读，再对同样范围做 `UPDATE`（当前读），可能更新到别人新插入的行，之后再快照读又能看见它，仍然出现"幻影"。所以说基本解决，而不是绝对。

读已提交级别下：一般只加记录锁，没有间隙锁，所以并发度更高，但允许幻读。很多互联网公司因此把隔离级别调成读已提交，减少间隙锁带来的死锁和阻塞（同时要注意主从复制的 binlog 格式要用 ROW）。

### 七、串行化

所有普通 `SELECT` 自动变成加共享锁的当前读，读写互斥，并发最差。

### 八、实战要点

- 默认就好：MySQL 保持可重复读，除非有明确的性能或死锁问题。
- 读已提交更常见于高并发互联网业务，注意业务上能接受不可重复读和幻读。
- 不要把隔离级别当成万能：丢失更新、库存扣减等要用 `UPDATE ... SET stock = stock - 1 WHERE stock > 0`、乐观锁或悲观锁解决。
- 长事务是大敌：会让 undo log 无法清理、持有锁时间长、增加死锁概率。
- 不同数据库的实现细节有差异（比如 PostgreSQL 的可重复读在实现上更接近"快照隔离"，对幻读的表现和 MySQL 不同），迁移时要核对。

## 第二部分：事务的传播机制（Spring 层面）

### 一、是什么

当方法 A（有事务）调用方法 B（也标注了 `@Transactional`）时，B 是加入 A 的事务、新开一个事务，还是不使用事务，由 B 的传播行为（Propagation）决定。

```java
@Transactional(propagation = Propagation.REQUIRED)
public void methodB() { ... }
```

它是 Spring 事务管理器的概念，和数据库无关，数据库只认"一个连接上的一个事务"。

### 二、七种传播行为

| 传播行为 | 当前有事务 | 当前无事务 |
|----------|------------|------------|
| REQUIRED（默认） | 加入当前事务 | 新建事务 |
| REQUIRES_NEW | 挂起当前事务，新建一个独立事务 | 新建事务 |
| NESTED | 创建嵌套事务（基于保存点） | 新建事务 |
| SUPPORTS | 加入当前事务 | 以非事务方式执行 |
| NOT_SUPPORTED | 挂起当前事务，以非事务方式执行 | 以非事务方式执行 |
| MANDATORY | 加入当前事务 | 抛异常 |
| NEVER | 抛异常 | 以非事务方式执行 |

可以按三类记：

- 加入或新建：REQUIRED、SUPPORTS、MANDATORY。
- 挂起：REQUIRES_NEW、NOT_SUPPORTED。
- 保存点：NESTED。

### 三、REQUIRED：共用一个事务

```java
@Transactional
public void order() {
    stockService.deduct();      // REQUIRED，加入当前事务
    payService.pay();           // REQUIRED，加入当前事务
}
```

它们是同一个物理事务，同一个数据库连接。任何一个方法抛出（触发回滚的）异常，整个事务整体回滚。

内层方法抛异常，即使外层 try-catch 吞掉，事务也已经被标记为 rollback-only，外层最终提交时会抛 `UnexpectedRollbackException`，这是最常见的坑。

### 四、REQUIRES_NEW：完全独立的新事务

```java
@Transactional
public void order() {
    saveOrder();
    logService.saveLog();       // REQUIRES_NEW：挂起外层事务，使用新连接新事务
    throw new RuntimeException();   // 外层回滚，但日志已经提交，不受影响
}
```

外层事务被挂起，内层开启新事务，各自独立提交或回滚。内层成功提交后，外层即使回滚，内层的结果也保留。

占用两个数据库连接：连接池较小时，外层持有一个连接、内层再申请一个，大量并发下可能耗尽连接池导致死锁式等待。外层持有的行锁，内层想更新同一行就会等死（外层不提交，内层拿不到锁，内层不返回，外层不能继续）。

适合：审计日志、操作记录、发送消息记录，无论主业务成败都要保留的操作。

### 五、NESTED：嵌套事务（保存点）

```java
@Transactional
public void order() {
    saveOrder();
    try {
        couponService.use();        // NESTED：在当前事务里设一个保存点
    } catch (Exception e) {
        // 内层回滚到保存点，外层继续
    }
    pay();
}
```

同一个物理事务，内层通过数据库的保存点（Savepoint）实现局部回滚。

内层失败：只回滚到保存点，外层可以继续。外层回滚：内层一起回滚（因为它们是同一个事务）。

需要 JDBC 的保存点支持，用 `DataSourceTransactionManager` 可以；JPA 的 `JpaTransactionManager` 默认不支持嵌套，使用时要确认。

### 六、REQUIRES_NEW 与 NESTED 对比

| 对比项 | REQUIRES_NEW | NESTED |
|--------|--------------|--------|
| 物理事务 | 两个独立的 | 同一个，内层是保存点 |
| 数据库连接 | 两个 | 一个 |
| 内层失败 | 只回滚内层，外层不受影响 | 回滚到保存点，外层可继续 |
| 外层失败 | 内层已提交，不回滚 | 内层一起回滚 |
| 隔离性 | 彼此看不到对方未提交的数据 | 同一事务内，互相可见 |

![REQUIRED、REQUIRES_NEW、NESTED 的事务时序对比](assets/tx-05-propagation-required-new-nested.drawio.svg)

### 七、其他四种

- SUPPORTS：有事务就加入，没有就不开。适合"有事务更好，没事务也行"的只读查询。
- NOT_SUPPORTED：挂起当前事务，强制以非事务方式运行。适合不需要事务、又不想占用外层事务连接的耗时操作（比如发送邮件、调用外部接口），避免长事务。
- MANDATORY：必须在已有事务中调用，否则抛异常。用来强制约束某个方法只能由事务方法调用。
- NEVER：不能有事务，有就抛异常。用于明确禁止在事务中执行的操作。

### 八、传播机制的实现原理（简述）

Spring 通过 `TransactionInterceptor`（AOP 代理）拦截 `@Transactional` 方法，调用 `PlatformTransactionManager.getTransaction(definition)`：

1. 检查当前线程是否已有事务（事务资源绑定在 `ThreadLocal` 里，`TransactionSynchronizationManager`）。
2. 根据传播行为决定：已有事务则加入／挂起并新建／创建保存点／抛异常；没有事务则新建／非事务执行／抛异常。
3. 方法正常返回 → commit；抛出异常 → 按回滚规则 rollback。
4. 挂起的事务在内层结束后恢复。

这也解释了几个限制：

- 事务绑定在线程上，换线程（线程池、`@Async`、`parallelStream`）就不在同一个事务里。
- 必须通过代理调用，同类内部 `this.methodB()` 自调用，传播行为不生效。

### 九、常见坑与最佳实践

| 坑 | 原因与对策 |
|----|------------|
| 自调用传播失效 | `this.xxx()` 不走代理。拆到另一个 Bean 里调用 |
| 内层异常被吞，外层提交报 UnexpectedRollbackException | REQUIRED 下事务已被标记 rollback-only。不想影响外层就改用 REQUIRES_NEW 或 NESTED |
| 只回滚了运行时异常 | 默认仅 RuntimeException 和 Error 回滚，受检异常要配 `rollbackFor = Exception.class` |
| REQUIRES_NEW 导致连接池耗尽或死锁 | 控制嵌套深度，避免内外层锁同一行，连接池要有余量 |
| 长事务 | 把远程调用、文件 I/O、消息发送移出事务，或用 NOT_SUPPORTED |
| 多线程里事务不生效 | 线程池里的操作不在原事务内，要么各自开事务，要么用编程式事务 |
| 事务里发 MQ | 事务提交前消息已发出，事务回滚后消息撤不回来。用事务提交后再发（`TransactionSynchronization.afterCommit`、事务事件监听 `@TransactionalEventListener`）或本地消息表 |
| 只读事务 | `@Transactional(readOnly = true)` 可以让某些实现做优化（如 MySQL 驱动、Hibernate 跳过脏检查），但不是强制禁止写，不同实现表现不同 |

### 十、同时设置隔离级别、传播行为等

```java
@Transactional(
    propagation = Propagation.REQUIRED,
    isolation = Isolation.READ_COMMITTED,   // DEFAULT 表示沿用数据库默认
    rollbackFor = Exception.class,
    timeout = 30,
    readOnly = false)
```

注意：隔离级别、超时、只读这些属性，只在"新建事务"时生效。如果是加入已有事务（比如 REQUIRED 加入外层），内层声明的隔离级别会被忽略，沿用外层事务的设置。

## 第三部分：隔离级别 vs 传播机制

| 维度 | 隔离级别 | 传播机制 |
|------|----------|----------|
| 层面 | 数据库 | Spring 框架 |
| 解决的问题 | 多个事务并发时的数据干扰 | 事务方法嵌套调用时事务如何传递 |
| 关注点 | 能看到别人事务的哪些数据 | 当前方法是加入、新建、挂起还是不用事务 |
| 取值 | 4 种 | 7 种 |
| 实现 | MVCC + 锁 | ThreadLocal 绑定事务资源 + AOP 拦截 + 保存点 |

![隔离级别与传播机制：不同维度的两件事](assets/tx-06-isolation-vs-propagation.drawio.svg)

## 一句话总结

隔离级别解决并发事务的脏读、不可重复读、幻读：读已提交每次读都生成新的 Read View，可重复读整个事务复用同一个 Read View，InnoDB 再用临键锁处理当前读的幻读，所以默认可重复读基本解决了幻读；传播机制是 Spring 对嵌套事务方法的处理：默认 REQUIRED 加入已有事务共进退，REQUIRES_NEW 挂起并新建独立事务（占两个连接，互不影响），NESTED 用保存点实现局部回滚，其余几种控制是否必须或禁止事务；使用时要特别注意自调用失效、rollback-only 导致的 UnexpectedRollbackException、受检异常不回滚，以及换线程后事务不再延续。
