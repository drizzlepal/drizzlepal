# Kafka 端到端一致性实战：分区有序、幂等生产者、事务与关键配置

> 归档自 `drizzlepal-tech-blog` | 标签：Kafka、消息队列、分布式事务

Kafka 的端到端一致性靠分区有序、幂等生产者、事务与副本确认共同保证。本文在 3 节点 KRaft 集群实测 acks、min.insync.replicas、read_committed、consume-transform-produce 与生产者隔离，并给出配置清单。

下面的实测环境是本机启动的 3 节点 KRaft 合并模式集群（Kafka 3.8.0），Java 客户端 3.8.0，入口地址 `127.0.0.1:19092`。集群按生产基线设置了 `default.replication.factor=3`、`min.insync.replicas=2`、`unclean.leader.election.enable=false`，消费位点 Topic 和事务状态日志的副本数都是 3，最小同步副本数分别为 3 和 2。后面的配置默认值来自 Kafka 3.8.0 客户端与 Broker 的 `--describe --all` 输出；注意开源 Broker 自带的 `default.replication.factor` 和 `min.insync.replicas` 默认值都是 1，测试集群里显式改成了 3 和 2。

## 一、端到端一致性包含哪些环节

一条业务消息从生产者发出到消费者处理完，会经过三段链路：

| 环节 | 可能出现的故障 | Kafka 提供的机制 | 机制边界 |
|------|---------------|-----------------|---------|
| 生产端发送 | 网络超时后重试，Broker 重复追加或批次乱序 | 幂等生产者、序列号、`max.in.flight.requests.per.connection ≤ 5` | 只覆盖同一生产者会话内、单分区的重试 |
| Broker 存储 | Leader 在复制完成前宕机，未同步副本被选为新 Leader | `acks=all`、ISR、`min.insync.replicas`、`unclean.leader.election.enable=false` | 需要 Topic 副本数、Broker 默认值与生产者确认配合 |
| 消费端处理 | 处理完成前提交位点丢消息，处理完成后未提交位点重复消费 | `isolation.level=read_committed`、手工提交、`sendOffsetsToTransaction` | 外部数据库、HTTP 调用、缓存写入不在 Kafka 事务内 |

![Kafka 端到端一致性链路：生产端、Broker 副本与消费端事务边界](assets/kafka-01-e2e-consistency-chain.drawio.svg)

Kafka 文档里说的 exactly-once semantics（EOS，精确一次语义）覆盖的是 Kafka 内部的读写链路：生产者发送、Broker 落盘、消费者读取和消费位点提交。它能把「重复发送导致重复写入」和「消费位点与输出记录不同步」挡在 Kafka 内部，但不会自动让外部数据库写入也变成原子操作。要把端到端一致性落到真实系统，需要把 Kafka 侧的幂等与事务，和业务侧的幂等键、去重表或 Outbox 一起配置。

## 二、有序性：只保证分区内有序

### 2.1 分区日志与 key 路由

Kafka 的 Topic 由多个 Partition 组成，每个 Partition 是一条只追加的日志，记录按 offset 严格递增。副本同步与消费者读取都保持同一个分区的 offset 顺序，因此 Kafka 的有序性边界是「单个 Partition 内有序」，不是「整个 Topic 全局有序」。

生产者写入时，如果记录带了 key，默认分区器使用 murmur2 计算 `toPositive(murmur2(keyBytes)) % numPartitions`；同一个 key 在分区数不变时会落到同一个分区。如果 key 为 null，生产者使用粘性分区器按批次选择分区，无法把同一业务实体的多条消息固定到同一分区。修改分区数也会改变 `key` 到分区的映射，扩分区前已经写入旧分区的同一 key 记录，与扩分区后写入新分区的记录，不再处于同一个有序日志里。

### 2.2 重试与 max.in.flight 对顺序的影响

如果生产者开启了重试，同时 `max.in.flight.requests.per.connection` 大于 1，第一批请求超时后重试时，第二批请求可能已经先写入 Broker。没有幂等机制时，重试的第一批记录会追加到第二批之后，造成重复和乱序。开启幂等生产者后，Broker 按生产者 ID 与分区序列号校验，重复批次返回原 offset，乱序或过旧的序列号被拒绝，Kafka 官方的安全配置是幂等生产者配合 `max.in.flight.requests.per.connection ≤ 5`。

![分区有序：同一 key 路由到同一分区，非幂等重试可能打乱批次顺序](assets/kafka-02-partition-ordering.drawio.svg)

实测在 3 分区 Topic `e2e-ordering` 上，用同一个 key `user-42` 连续发送 8 条记录。生产者开启了幂等与 `acks=all`，8 条记录全部进入 Partition 1，offset 从 0 到 7 连续递增，消费者按 offset 顺序读到的结果完全一致：

```text
ORD send seq-1 -> partition=1 offset=0
ORD send seq-2 -> partition=1 offset=1
ORD send seq-3 -> partition=1 offset=2
ORD send seq-4 -> partition=1 offset=3
ORD send seq-5 -> partition=1 offset=4
ORD send seq-6 -> partition=1 offset=5
ORD send seq-7 -> partition=1 offset=6
ORD send seq-8 -> partition=1 offset=7
ORD consumed size=8 rows=[user-42=seq-1@p1#0, user-42=seq-2@p1#1, user-42=seq-3@p1#2, user-42=seq-4@p1#3, user-42=seq-5@p1#4, user-42=seq-6@p1#5, user-42=seq-7@p1#6, user-42=seq-8@p1#7]
```

### 2.3 消费端同样要维持顺序

在同一个消费者组内，一个 Partition 同一时刻只会分配给一个消费者，这是消费端保持分区顺序的基础。一个消费者可以持有多个 Partition，但要在每个 Partition 内按 offset 顺序处理。把消息丢给线程池并行处理后，如果多个线程同时处理同一个 Partition 的记录，顺序会立刻失效；常见做法是按 Partition 建单线程队列，或按业务 key 路由到固定工作线程。

重平衡也会影响消费结果。消费者在 rebalance 前没有提交位点，新消费者会从旧位点重读一部分记录，表现为重复消费。顺序本身仍按 offset 推进，但业务效果要求重复处理是幂等的。如果业务需要跨分区全局有序，只能减少到单分区并接受吞吐限制，或者在消费端按业务键聚合并重新排序；依赖多个分区的写入先后无法得到全局顺序。

## 三、幂等生产者：PID、序列号与配置约束

### 3.1 PID、序列号与去重窗口

幂等生产者解决的是生产者重试导致的重复追加。生产者启动后向 Broker 申请一个 Producer ID（PID）和 epoch；之后发往每个分区的批次携带递增序列号。Broker 为每个分区维护该 PID 的生产者状态，保留最近 5 个批次的序列号及对应 offset。

Broker 收到批次后有三种处理结果：序列号等于上一条加一时正常追加；序列号落在最近 5 个批次内且内容一致时判定为重复批次，直接返回原来的 offset，不重复写日志；序列号跳号或超出保留窗口时按乱序处理并返回错误。由此，同一个生产者会话内的重试不会在日志里产生重复记录，也不会把旧批次插到新批次后面。

![幂等生产者：PID、分区序列号与 Broker 最近 5 个批次的去重窗口](assets/kafka-03-idempotent-producer.drawio.svg)

幂等生产者只保护生产者重试这一段链路。生产者重启或换实例后会得到新的 PID，旧会话的序列号状态不再适用；应用层重复调用 `send` 两次会分配两个不同序列号，两条记录都会被追加；消费端处理失败后的重放也不受它保护。跨分区原子性同样不在幂等生产者范围内，需要交给事务完成。

### 3.2 配置约束与实测结果

Kafka 3.8.0 客户端在没有显式设置相关参数时，默认启用幂等生产者：`enable.idempotence=true`、`acks=all`、`max.in.flight.requests.per.connection=5`、`retries=2147483647`。如果显式写入与幂等冲突的参数，行为取决于是否显式开启幂等。下面是在 Kafka 3.8.0 客户端上读取实际生效配置并尝试创建生产者得到的结果：

| 配置输入 | 实际生效结果 |
|---------|-------------|
| 全部不设置 | `acks=-1`（即 `all`）、`enable.idempotence=true`、`max.in.flight=5`、`retries=2147483647` |
| `acks=1`，不设置幂等 | `acks=1`、`enable.idempotence=false`、`max.in.flight=5` |
| `acks=all`、`max.in.flight=6`，不设置幂等 | `acks=all`、`enable.idempotence=false`、`max.in.flight=6` |
| `enable.idempotence=true`、`acks=all`、`max.in.flight=5` | 创建成功，实际 `acks=-1`、幂等开启 |
| `enable.idempotence=true`、`acks=1` | 创建失败：`ConfigException: Must set acks to all in order to use the idempotent producer. Otherwise we cannot guarantee idempotence.` |
| `enable.idempotence=true`、`max.in.flight=6` | 创建失败：`ConfigException: Must set max.in.flight.requests.per.connection to at most 5 to use the idempotent producer.` |
| `enable.idempotence=false`、`acks=1` | 创建成功，退回至少一次语义，重试可能产生重复 |

显式启用幂等生产者时，尽量把 `acks=all`、`max.in.flight.requests.per.connection≤5` 一起写清楚，避免不同环境或配置中心把参数改回冲突组合。下面是一个可以直接编译运行的幂等生产者示例，假设目标 Topic 已按 3 分区创建：

```java
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.serialization.StringSerializer;

import java.util.Properties;

public class IdempotentProducerDemo {
    public static void main(String[] args) throws Exception {
        Properties props = new Properties();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, "127.0.0.1:19092");
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, "true");
        props.put(ProducerConfig.ACKS_CONFIG, "all");
        props.put(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION, "5");

        try (KafkaProducer<String, String> producer = new KafkaProducer<>(props)) {
            for (int i = 1; i <= 3; i++) {
                ProducerRecord<String, String> record =
                        new ProducerRecord<>("e2e-ordering", "user-42", "seq-" + i);
                RecordMetadata meta = producer.send(record).get();
                System.out.println(meta.partition() + "#" + meta.offset());
            }
        }
    }
}
```

这段示例在测试集群上连接到已有 Topic 后输出了 `1#8`、`1#9`、`1#10`，说明后续批次继续追加在同一分区的连续 offset 上。真正需要防止业务重发和消费重放时，还要在消费端或数据库侧建立唯一键约束，例如订单表用业务单号做唯一索引并采用 Upsert，或者单独维护去重表。

## 四、事务与 read_committed

### 4.1 事务消息、控制批次与 LSO

幂等生产者解决单分区重复追加，事务解决跨分区、跨记录以及消费位点的原子性。生产者配置非空的 `transactional.id` 后，调用 `initTransactions()` 向事务协调器注册，拿到 PID 与 epoch；之后通过 `beginTransaction()`、`send()`、`sendOffsetsToTransaction()`、`commitTransaction()` 或 `abortTransaction()` 组织事务。

事务协调器把每个事务的状态记录在 `__transaction_state` 内部 Topic 中，Kafka 3.8.0 默认 50 个分区、3 副本、最小同步副本数 2。提交或中止时，协调器会向事务涉及的每个数据分区写入控制批次（COMMIT 或 ABORT 标记）。消费者开启 `isolation.level=read_committed` 后，读取位置受 LSO（Last Stable Offset）约束：在事务未结束时，已写入的未提交记录不会返回；事务结束后，已中止事务的物理记录会被 aborted transaction index 过滤。

![事务可见性：控制批次、abort index 与 read_committed 过滤中止事务](assets/kafka-04-transaction-visibility.drawio.svg)

### 4.2 read_committed 与 read_uncommitted 实测

探测程序创建了 3 分区 Topic `tx-visibility`，使用 `transactional.id=tx-visibility-producer` 依次执行三个事务：第一个事务写入 `commit-1` 到 `commit-3` 并提交；第二个事务写入 `abort-4`、`abort-5`，调用 `producer.flush()` 后中止；第三个事务写入 `commit-6` 并提交。同一个分区读取结果如下：

| 消费隔离级别 | 返回条数 | 物理 offset | 读取到的 value |
|-------------|---------|------------|---------------|
| `read_uncommitted` | 6 | 0, 1, 2, 4, 5, 7 | `commit-1`、`commit-2`、`commit-3`、`abort-4`、`abort-5`、`commit-6` |
| `read_committed` | 4 | 0, 1, 2, 7 | `commit-1`、`commit-2`、`commit-3`、`commit-6` |

`read_uncommitted` 不关心事务结果，直接返回日志中的全部数据记录；`read_committed` 只返回已提交事务的数据记录，被中止事务的 `abort-4` 与 `abort-5` 虽然仍物理保存在日志里，但对它不可见。offset 3 和 offset 6 是控制批次占用的位置，这正是返回的物理 offset 从 2 直接跳到 4、从 5 直接跳到 7 的原因。控制批次不会作为业务消息交给消费者。

### 4.3 abort 之前是否 flush 的差异

调试时发现一个容易误判的细节：如果一个事务只调用 `send()` 后马上 `abortTransaction()`，尚未发送出去、仍留在生产者本地缓冲区的记录会被直接丢弃，Broker 日志里根本没有这些记录，`read_uncommitted` 也看不到它们；只有先调用 `producer.flush()` 把记录发送到 Broker，再中止事务，日志里才会留下物理记录和 ABORT 控制批次，随后由 `read_committed` 过滤掉。

所以，线上排查「abort 的数据去哪了」时要先确认记录是否已经发送到 Broker。事务还可能被 `transaction.timeout.ms` 或 Broker 的 `transaction.max.timeout.ms` 限制；长事务会推高 LSO，让同一分区后续已提交的记录也不能被 `read_committed` 消费者读到。事务应该尽量短，事务内不要做慢查询、远程调用或大批量计算。

## 五、端到端 EOS：消费、处理、生产与位点提交

### 5.1 consume-transform-produce 的事务边界

把输入消费、业务转换、输出生产和消费位点提交放进同一个 Kafka 事务，就是常见的 consume-transform-produce 模式。消费者需要关闭自动提交、使用 `read_committed` 读取输入；生产者通过 `sendOffsetsToTransaction(offsets, consumer.groupMetadata())` 把输入分区位点提交加入当前事务，然后和输出记录一起执行 `commitTransaction()`。提交成功时输出记录与位点一起可见，中止时两者一起回滚，不会出现输出已写但位点未提交、或者位点已提交但输出丢失的状态。

位点提交里带上 `consumer.groupMetadata()` 有两个作用：告诉事务协调器这批位点属于哪个消费者组，并在组内代际变化时拒绝旧实例的位点提交，降低重平衡期间旧实例继续写输出的风险。

![端到端 EOS：消费位点与输出记录随同一 Kafka 事务提交，ProducerFencedException 隔离僵尸实例](assets/kafka-05-eos-consume-transform-produce.drawio.svg)

### 5.2 可运行的 EOS 示例

下面代码假设 `eos-input` 与 `eos-output` 已创建为 3 分区、3 副本；运行时它会持续消费输入、按 poll 批次开启事务并提交输出与位点，直到进程被停止。如果生产环境需要处理多个并发任务，每个任务使用独立的 `transactional.id`，例如 `eos-demo-<task-id>`，不要让两个活跃实例共用同一个值。

```java
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.KafkaException;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public class KafkaEosPipelineDemo {
    private static final String BOOTSTRAP = "127.0.0.1:19092";
    private static final String INPUT_TOPIC = "eos-input";
    private static final String OUTPUT_TOPIC = "eos-output";

    public static void main(String[] args) {
        Properties producerProps = new Properties();
        producerProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, BOOTSTRAP);
        producerProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        producerProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        producerProps.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, "true");
        producerProps.put(ProducerConfig.ACKS_CONFIG, "all");
        producerProps.put(ProducerConfig.TRANSACTIONAL_ID_CONFIG, "eos-demo-1");

        Properties consumerProps = new Properties();
        consumerProps.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, BOOTSTRAP);
        consumerProps.put(ConsumerConfig.GROUP_ID_CONFIG, "eos-demo-group");
        consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        consumerProps.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "false");
        consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        consumerProps.put(ConsumerConfig.ISOLATION_LEVEL_CONFIG, "read_committed");

        try (KafkaProducer<String, String> producer = new KafkaProducer<>(producerProps);
             KafkaConsumer<String, String> consumer = new KafkaConsumer<>(consumerProps)) {
            producer.initTransactions();
            consumer.subscribe(List.of(INPUT_TOPIC));

            while (true) {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
                if (records.isEmpty()) {
                    continue;
                }
                producer.beginTransaction();
                try {
                    Map<TopicPartition, OffsetAndMetadata> offsets = new HashMap<>();
                    for (ConsumerRecord<String, String> record : records) {
                        producer.send(new ProducerRecord<>(
                                OUTPUT_TOPIC, record.key(), record.value() + "->done"));
                        offsets.put(new TopicPartition(record.topic(), record.partition()),
                                new OffsetAndMetadata(record.offset() + 1));
                    }
                    producer.sendOffsetsToTransaction(offsets, consumer.groupMetadata());
                    producer.commitTransaction();
                    System.out.println("committed " + records.count() + " records");
                } catch (KafkaException e) {
                    producer.abortTransaction();
                    throw e;
                }
            }
        }
    }
}
```

在测试集群里向 `eos-input` 写入 6 条记录，key 为 `device-4`、`device-0`、`device-5` 各两次，分别落到 3 个分区。相同事务模式的探测程序分两批提交：

```text
EOS tx committed records=2 processed=2
EOS tx committed records=4 processed=6
EOS group=eos-group committedOffsets={eos-input-2=2, eos-input-1=2, eos-input-0=2} sum=6
EOS output read_committed size=6 rows=[device-0=seq-2->done@p1#0, device-0=seq-5->done@p1#1, device-4=seq-1->done@p0#0, device-4=seq-4->done@p0#1, device-5=seq-3->done@p2#0, device-5=seq-6->done@p2#1]
```

输出记录的条数是 6，`eos-group` 在三个输入分区上提交的位点都是 2，总和为 6；每个分区内的处理顺序与该分区输入顺序一致。上面的示例代码也在同一集群编译并运行通过，提交两个事务后 `eos-demo-group` 在三个输入分区的 `CURRENT-OFFSET` 均为 2，`LAG` 为 0。

### 5.3 生产者隔离与外部系统边界

同一个 `transactional.id` 只允许一个活跃生产者。第二个实例用相同的 `transactional.id` 调用 `initTransactions()` 时，协调器会提升 epoch，旧实例随后再提交事务就会被拒绝。实测两个生产者共用 `fencing-demo` 时，第二个实例初始化后，第一个实例提交失败的根因是：

```text
ProducerFencedException: There is a newer producer with the same transactionalId which fences the current one.
```

这个机制能挡住重启、主备切换时残留的旧生产者。代价是 `transactional.id` 的分配必须明确：每个流任务或分区处理任务一个 ID，并且在重启后保持不变，才能接上未完成的事务；如果把所有实例都配成同一个 ID，新实例会不断把其它实例 fence 掉。

Kafka 事务的范围也只到 Kafka。消费处理过程中写入 MySQL、Redis、HTTP 接口或外部消息队列，仍然需要自己的幂等策略：数据库用唯一键和 Upsert，或者采用事务性 Outbox 把业务落库和待发送消息写入同一个本地事务，再由 CDC 或投递程序发往 Kafka。Kafka Streams 的 `processing.guarantee=exactly_once_v2`、Flink Kafka Sink 的两阶段提交，解决的是 Kafka 侧读写和 checkpoint 的一致性；外部 Sink 是否幂等要在对应连接器里确认。

## 六、副本耐久：acks、ISR 与 min.insync.replicas

### 6.1 acks 与 ISR 的配合

`acks` 控制生产者等待多少个副本确认：

- `acks=0`：生产者不等待 Broker 响应，网络或 Broker 故障都可能丢消息。
- `acks=1`：Leader 写入本地日志即返回，Leader 未复制完成就宕机时可能丢消息。
- `acks=all`（或 `-1`）：Leader 等待当前 ISR 中的副本确认。注意这里的 all 指「当前 ISR」，不是固定的全部副本数；如果 ISR 已经缩到 2，`acks=all` 只等这 2 个副本确认。

`min.insync.replicas` 给这条规则加了写入下限：当 ISR 数量小于该值时，带 `acks=all` 的写入会被拒绝并抛出 `NotEnoughReplicasException`；`acks=1` 不受这个下限保护。Broker 通过 `replica.lag.time.max.ms`（默认 30,000 ms）判断副本是否掉出 ISR；`unclean.leader.election.enable=false` 会阻止未同步副本在 Leader 故障后当选，避免用可用性换取数据丢失。

![副本耐久：RF=3、min.insync.replicas=2 时 ISR=3、2、1 的写入结果与 acks=all / acks=1 差异](assets/kafka-06-acks-isr-min-isr.drawio.svg)

### 6.2 故障注入实测

在 3 节点集群创建单分区主题 `e2e-replication`，`replication.factor=3`、`min.insync.replicas=2`，初始状态是 Leader 为节点 3、ISR 为 `3,1,2`。按以下顺序注入故障：

1. 停掉节点 3。Topic 描述显示新 Leader 为节点 1，ISR 变为 `1,2`；用 `acks=all` 且开启幂等写入消息 `one-broker-down` 成功。
2. 再停掉节点 2。ISR 只剩 `1`，小于 `min.insync.replicas=2`。关闭幂等和重试并把 `delivery.timeout.ms` 调到 3,000 ms 后，`acks=all` 收到 `NotEnoughReplicasException: Messages are rejected since there are fewer in-sync replicas than required.`；同一时刻 `acks=1` 仍然返回 `OK partition=0 offset=1`。
3. 重启节点 2 和节点 3。ISR 恢复为 `1,2,3`，从起始位置读取主题，得到 offset 0 的 `one-broker-down` 和 offset 1 的 `msg-acks=1`。

这一步验证了两件事：`acks=all` 加 `min.insync.replicas=2` 在挂 1 个 Broker 时仍能保证写入；连续挂掉 2 个副本导致 ISR 不足时，`acks=all` 会拒绝写入，不会把消息写到只有单个 Leader 的日志上并返回成功。`acks=1` 虽然能写成功，但这条记录只存在于 Leader，如果此时 Leader 也故障，数据就会丢失。

### 6.3 副本配置的边界

`min.insync.replicas` 必须配合副本数和 topic 预创建一起看。我在单副本 Topic 上把 `min.insync.replicas` 设为 2 时，`acks=all` 仍然写入成功：有效的最小同步副本数会被实际副本数约束，单副本 Topic 变不出第二份副本。生产环境应该把 Broker 的 `default.replication.factor=3`、`min.insync.replicas=2` 与 Topic 创建参数同时固定下来，并关闭 `auto.create.topics.enable`，避免某个客户端首次写入时自动创建一个低副本 Topic。

## 七、Kafka 关键配置清单

### 7.1 Producer 关键配置

| 配置项 | Kafka 3.8 默认值 | 建议与说明 |
|-------|-----------------|-----------|
| `enable.idempotence` | `true` | 保持开启；显式 `acks=1` 或 `max.in.flight>5` 时，未显式开启会被判定为冲突而不启用，显式开启会直接报 `ConfigException` |
| `acks` | `all`（`-1`） | 端到端耐久使用 `all`；`acks=0/1` 在 Leader 故障时可能丢已确认消息 |
| `max.in.flight.requests.per.connection` | `5` | 幂等模式下不超过 5；这是兼顾吞吐与顺序的官方安全上限 |
| `retries` | `2147483647`（2,147,483,647） | 保留自动重试，用 `delivery.timeout.ms` 控制总等待时间，不要为了快速失败把它设成 0 |
| `delivery.timeout.ms` | `120000` | 必须不小于 `linger.ms + request.timeout.ms`；超时后 `send` 失败，业务层需要重试或补偿 |
| `linger.ms` / `batch.size` | `0` / `16384` | 吞吐调优项，不影响事务语义；调大 `linger.ms` 后重新检查 `delivery.timeout.ms` 约束 |
| `transactional.id` | `null` | 只有事务生产者需要；每个流任务唯一、跨重启稳定，用于生产者隔离和事务恢复 |
| `transaction.timeout.ms` | `60000` | 不得超过 Broker 的 `transaction.max.timeout.ms`（默认 900,000 ms）；事务应在超时前完成 |

### 7.2 Broker 与 Topic 关键配置

| 配置项 | Kafka 3.8 开源默认值 | 建议与说明 |
|-------|---------------------|-----------|
| `default.replication.factor` | `1` | 生产 Broker 设为 `3`，否则自动创建的 Topic 只有 1 份副本 |
| `min.insync.replicas` | `1` | 生产设为 `2`（配合 RF=3 与 `acks=all`）；它只在 `acks=all` 时约束写入 |
| `unclean.leader.election.enable` | `false` | 保持关闭，避免不同步副本在 Leader 故障后当选导致数据丢失 |
| `auto.create.topics.enable` | `true` | 建议关闭，Topic 由发布流程预创建；否则自动建 Topic 的参数容易偏离基线 |
| `num.partitions` | `1` | 自动创建 Topic 的默认分区数；预创建时按吞吐与 ordered key 规划，扩分区会改变 key 映射 |
| `offsets.topic.replication.factor` | `3` | 消费位点 Topic 的副本数，保持为 3 |
| `transaction.state.log.replication.factor` | `3` | 事务状态日志副本数，保持为 3 |
| `transaction.state.log.min.isr` | `2` | 事务状态日志的最小同步副本数，保持为 2 |
| `transaction.state.log.num.partitions` | `50` | 事务状态日志分区数；大集群事务并发高时按事务协调器负载评估 |
| `transaction.max.timeout.ms` | `900000` | 客户端 `transaction.timeout.ms` 的上限；修改时要同步检查客户端配置 |
| `replica.lag.time.max.ms` | `30000` | 判定 Follower 掉出 ISR 的时间；过小会因网络抖动频繁收缩 ISR，过大则故障切换变慢 |

### 7.3 Consumer 关键配置

| 配置项 | Kafka 3.8 默认值 | 建议与说明 |
|-------|-----------------|-----------|
| `isolation.level` | `read_uncommitted` | 使用 Kafka 事务时设为 `read_committed`；它能过滤中止事务，但会受 LSO 与长事务影响 |
| `enable.auto.commit` | `true` | 设为 `false`；非事务消费在处理完成后手工提交位点，事务消费通过 `sendOffsetsToTransaction` 提交 |
| `auto.offset.reset` | `latest` | 新消费组没有位点时从最新开始；首次需要历史数据时明确设 `earliest` 或使用 seek，别依赖默认行为 |
| `max.poll.records` | `500` | 单批处理耗时高时调小，避免一次 poll 返回过多记录导致两次 poll 间隔超限 |
| `max.poll.interval.ms` | `300000` | 两次 poll 的最大间隔；超时会触发 rebalance 并导致重复消费 |
| `session.timeout.ms` / `heartbeat.interval.ms` | `45000` / `3000` | 按网络与 GC 停顿调整，心跳间隔通常是会话超时的三分之一，并受 Broker 的 group 超时范围约束 |
| `partition.assignment.strategy` | `RangeAssignor, CooperativeStickyAssignor` | 可显式选用 `CooperativeStickyAssignor` 减少重平衡停顿，并通过静态成员资格降低抖动（按业务需要开启） |
| `group.id` | 无默认值 | 消费组必填；事务内提交位点时会通过 `groupMetadata()` 携带组信息 |

![Kafka 端到端一致性关键配置地图：Producer、Broker/Topic、Consumer 与上线红线](assets/kafka-07-config-guardrails.drawio.svg)

### 7.4 推荐生产基线

- Topic：`replication.factor=3`、`min.insync.replicas=2`、`unclean.leader.election.enable=false`，关闭自动建 Topic；在有顺序要求的业务里按聚合键固定分区，并把分区数一次性规划好。
- Broker：`default.replication.factor=3`、`min.insync.replicas=2`、`offset` 与事务状态日志使用 3 副本；监控 `UnderReplicatedPartitions`、`OfflinePartitionsCount`、ISR 收缩次数与事务超时次数。
- Producer：`enable.idempotence=true`、`acks=all`、`max.in.flight.requests.per.connection≤5`，保留重试并使用合理的 `delivery.timeout.ms`；需要 EOS 时设置唯一且稳定的 `transactional.id`。
- Consumer：手动提交位点或随事务提交，外部副作用使用唯一键、Upsert、去重表或 Outbox；压测单批处理耗时并据此调整 `max.poll.records` 与 `max.poll.interval.ms`。
- 监控：除 Broker 副本指标外，关注消费者组 LAG、rebalance 次数、事务中止和超时次数、`__transaction_state` 与位点 Topic 的副本状态。发生故障时，先确认消息有没有写到 Broker、事务有没有提交，再判断是重试重复、消费重放还是副本丢失。

## 八、常见问题与场景化问答

![Kafka 一致性排查路径：乱序、重复、写入失败与事务不可见的排查顺序](assets/kafka-08-troubleshooting-flow.drawio.svg)

### 8.1 幂等生产者开启后还会出现重复消息吗

场景：应用调用 `producer.send(record).get()` 超时后捕获异常，在业务代码里把同一笔请求再发送一次，下游仍然看到重复记录。

分析：幂等生产者只能识别同一个 PID 在同一分区上的重试批次。应用层重新发送是一条新记录，会被分配下一个序列号并正常追加；生产者进程重启后 PID 也会变化。消费端处理完成后、提交位点前重启，同样会再次拉取并处理旧记录。

解决思路：把幂等生产者当作传输层去重，不当作业务去重。消费端或数据库用业务唯一键做 Upsert、去重表或状态机校验；生产者超时后的重试需要带业务请求 ID，避免把「投递结果未知」直接当成「未写入」重复生成新的业务记录。

### 8.2 为什么开启了 read_committed 还是读不到新数据

场景：生产者开启事务并写入记录，但消费者切到 `read_committed` 后迟迟读不到，LAG 还在上升。

分析：`read_committed` 消费者只能读到 LSO 之前的已提交记录。某个事务在较早 offset 开始后一直没有 commit 或 abort，LSO 就停在这个位置，后面的记录即使来自其他已提交事务也不能先读。事务协调器、长时间运行的处理逻辑或未处理的异常都可能导致事务悬挂。

解决思路：检查生产者是否在每个分支都执行了 `commitTransaction()` 或 `abortTransaction()`，给 `transaction.timeout.ms` 设置合理上限并确保小于 Broker 的 `transaction.max.timeout.ms`；不要在一个事务里做慢查询或远程调用。消费者侧确认 `isolation.level=read_committed`，监控事务打开时长、aborted transaction 与消费 LAG，必要时重启卡住的事务实例让协调器回滚。

### 8.3 已经配置 acks=all，为什么仍可能丢消息

场景：Broker 宕机后，业务发现 Kafka 里缺少已经返回成功的消息。

分析：`acks=all` 只等待当前 ISR 的确认。如果 Topic 实际只有 1 副本，或者 `min.insync.replicas=1`、`unclean.leader.election.enable=true`，在副本不足时仍可能让落后副本当选 Leader。单副本 Topic 上即使把 `min.insync.replicas` 设成 2，有效约束也会受实际副本数限制。另一个常见原因是消费端启用了自动提交，消息还没处理完位点就前进了。

解决思路：在 Broker 和 Topic 两层检查 `replication.factor=3`、`min.insync.replicas=2`、`unclean.leader.election.enable=false`，关闭自动建 Topic；用 `kafka-topics.sh --describe` 确认每个分区的 Leader 与 ISR。消费端关闭自动提交，处理完成后手动提交，或在 EOS 模式下把位点放进事务提交。

### 8.4 同一业务 key 一定能保证有序吗

场景：同一个订单 ID 的多条事件顺序偶发错乱，但生产者配置了 key，也开启了幂等。

分析：key 固定映射到同一分区的前提是分区数没有变化、分区器没有自定义路由逻辑、key 没有变成 null。扩分区后同一业务键可能映射到新分区；消费端如果用线程池并发处理同一分区记录，也会破坏顺序；关闭幂等后重试仍可能让旧批次排到新批次后面。

解决思路：上线前确定分区数，避免运行中扩分区；生产端使用幂等生产者与 `max.in.flight≤5`；消费端按分区串行处理，或者按业务 key 路由到固定线程。需要跨分区全局有序时，只能使用单分区，或者在业务层按聚合键重新归并；不要依赖多个分区的写入时间排序。

### 8.5 事务提交超时或遇到 ProducerFencedException 怎么处理

场景：应用发布新实例、旧实例还在提交事务，或者事务提交调用超时，日志出现 `ProducerFencedException` 或超时异常。

分析：同一 `transactional.id` 的新实例调用 `initTransactions()` 后，会提升 epoch 并 fence 旧实例；旧实例之后的提交会被拒绝。提交调用超时则可能处于结果未知状态，盲目重试提交可能加重协调器负担，甚至在旧实例上反复失败。

解决思路：对 `ProducerFencedException` 和 `InvalidProducerEpochException`，旧实例应立即停止发送并关闭，不重试当前事务；新实例使用相同 `transactional.id` 初始化后接管。对超时异常，先确认事务是否已提交、输入位点是否推进，再结合外部系统的幂等键决定补发还是回滚；`transactional.id` 必须按任务固定分配，避免多个活跃实例互相 fence。

### 8.6 Kafka 事务能覆盖数据库写入吗

场景：消费者从 Kafka 读取消息，在处理逻辑里写 MySQL，同时向另一个 Kafka Topic 生产结果，希望「数据库写入 + 输出消息 + 消费位点」全部原子完成。

分析：`sendOffsetsToTransaction` 只把 Kafka 输出记录和消费位点纳入 Kafka 事务，MySQL 事务与 Kafka 事务是两个独立系统，没有共享的提交协议。即使 Kafka 侧提交成功，数据库写入失败或回滚时，Kafka 输出已经可见；反过来，数据库提交后 Kafka 事务中止，也会出现数据不一致。

解决思路：优先采用事务性 Outbox：在同一个数据库事务里写业务表和 outbox 表，提交后由 CDC 或投递程序把 outbox 记录发送到 Kafka，消费端继续用业务唯一键幂等。也可以让下游消费逻辑本身幂等，重复投递时执行 Upsert 或状态机判断。只有确有必要且基础设施支持时，才引入 XA 或两阶段提交，并评估协调器故障下的阻塞成本。

### 8.7 常用排障命令

下面命令假设 Kafka 命令行工具在 `PATH` 中，Broker 入口按实际地址替换。`kafka-topics.sh` 看 Leader 与 ISR，`kafka-consumer-groups.sh` 看位点与 LAG，`kafka-configs.sh` 核对 Broker 或 Topic 的动态配置：

```bash
BOOTSTRAP=127.0.0.1:19092
kafka-topics.sh --bootstrap-server "$BOOTSTRAP" --describe --topic e2e-replication
kafka-consumer-groups.sh --bootstrap-server "$BOOTSTRAP" --describe --group eos-demo-group --offsets
kafka-configs.sh --bootstrap-server "$BOOTSTRAP" --entity-type brokers --entity-name 1 --describe --all
```

需要查看物理日志里的 producerId、序列号与控制批次时，可以用 `kafka-dump-log.sh --files <segment.log> --print-data-log` 检查分区日志段。排查时把 Broker 日志里的 `NotEnoughReplicasException`、`ProducerFencedException`、`InvalidProducerEpochException`、`TimeoutException` 与 Topic 描述、消费组位点放在一起看，比只盯生产者配置更容易定位问题出在副本确认、事务协调还是消费端提交。

## 九、小结

- Kafka 的端到端一致性由分区有序、幂等生产者、事务和副本确认共同构成；Topic 不保证全局有序，只有单个 Partition 内按 offset 有序。实测同一个 key 的 8 条记录全部进入同一分区，offset 从 0 到 7 连续。
- 幂等生产者用 PID、epoch 和分区序列号去重，只覆盖同一生产者会话、单分区、最近 5 个批次的重复重试。Kafka 3.8.0 客户端默认开启幂等（`acks=all`、`max.in.flight=5`）；显式设置 `acks=1` 或 `max.in.flight>5` 会导致幂等失效或启动报错。
- 事务通过协调器、控制批次、LSO 和 aborted transaction index，把跨分区输出与消费位点变成原子操作。实测 6 条物理记录中，`read_uncommitted` 读到 6 条，`read_committed` 只读到 4 条；offset 3 和 6 是控制批次。
- consume-transform-produce 把输出记录和输入位点放在同一事务里提交，实测 6 条输入处理后输出 6 条、消费者组三个分区位点各为 2；相同 `transactional.id` 的新实例会 fence 旧实例，旧实例提交报 `ProducerFencedException`。外部数据库或 HTTP 副作用仍需业务幂等、Outbox 或两阶段提交兜底。
- 副本耐久依赖 `replication.factor=3`、`min.insync.replicas=2`、`acks=all` 与 `unclean.leader.election.enable=false` 的组合。实测挂 1 个 Broker 时 `acks=all` 写入成功，挂 2 个导致 ISR 不足时 `acks=all` 抛出 `NotEnoughReplicasException`，而 `acks=1` 仍能写入但只存在于 Leader。按第七节配置清单落地，再结合第八节排查路径，就能把 Kafka 内部的端到端一致性落到可检查的配置和监控项上。
