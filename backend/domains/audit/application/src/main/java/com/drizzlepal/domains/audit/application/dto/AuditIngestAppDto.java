package com.drizzlepal.domains.audit.application.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicLong;

import com.drizzlepal.domains.audit.domain.model.valueobject.LoginAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogRecordDomainValueObj;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 有界入队缓冲：三类审计事件（操作/认证/运行日志）的内存聚合层。
 *
 * <p>
 * 队列超量时丢弃并累计丢弃计数，绝不阻塞业务线程；丢弃属于可接受的采集降级， 详见 {@link #droppedSoFar()}。领域记录主键在出队转
 * {@code *AuditRecord} 阶段补齐。
 * </p>
 */
public class AuditIngestAppDto implements ApplicationDto {

    private static final int MAX_QUEUE_SIZE = 4096;

    private final ConcurrentLinkedQueue<OperationAuditAppDto> operations = new ConcurrentLinkedQueue<>();

    private final ConcurrentLinkedQueue<LoginAuditAppDto> logins = new ConcurrentLinkedQueue<>();

    private final ConcurrentLinkedQueue<RuntimeLogAppDto> runtimes = new ConcurrentLinkedQueue<>();

    private final AtomicLong droppedCount = new AtomicLong();

    /** 入队操作审计事件，队列满时丢弃并计数。 */
    public void enqueueOperation(OperationAuditAppDto event) {
        if (operations.size() >= MAX_QUEUE_SIZE || !operations.offer(event)) {
            droppedCount.incrementAndGet();
        }
    }

    /** 入队认证审计事件，队列满时丢弃并计数。 */
    public void enqueueLogin(LoginAuditAppDto event) {
        if (logins.size() >= MAX_QUEUE_SIZE || !logins.offer(event)) {
            droppedCount.incrementAndGet();
        }
    }

    /** 入队运行日志事件，队列满时丢弃并计数。 */
    public void enqueueRuntime(RuntimeLogAppDto event) {
        if (runtimes.size() >= MAX_QUEUE_SIZE || !runtimes.offer(event)) {
            droppedCount.incrementAndGet();
        }
    }

    /** 出队全部待落库操作事件（转领域记录并补主键）。 */
    public List<OperationAuditRecordDomainValueObj> drainOperations() {
        List<OperationAuditRecordDomainValueObj> drained = new ArrayList<>();
        OperationAuditAppDto event;
        while ((event = operations.poll()) != null) {
            String id = event.id() == null ? generateId() : event.id();
            drained.add(new OperationAuditRecordDomainValueObj(id, event.traceId(), event.occurredAt(), event.userId(),
                    event.username(), event.module(), event.action(), event.method(), event.path(), event.targetType(),
                    event.targetId(), event.paramsDigest(), event.result(), event.errorCode(), event.clientIp(),
                    event.userAgent(), event.deviceId(), event.costMs()));
        }
        return drained;
    }

    /** 出队全部待落库认证事件（转领域记录并补主键）。 */
    public List<LoginAuditRecordDomainValueObj> drainLogins() {
        List<LoginAuditRecordDomainValueObj> drained = new ArrayList<>();
        LoginAuditAppDto event;
        while ((event = logins.poll()) != null) {
            drained.add(new LoginAuditRecordDomainValueObj(generateId(), event.traceId(), event.occurredAt(),
                    event.eventType(), event.identifier(), event.userId(), event.username(), event.sessionId(),
                    event.terminal(), event.deviceId(), event.clientIp(), event.userAgent(), event.failReason()));
        }
        return drained;
    }

    /** 出队全部待落库运行日志事件（主键传 null 由数据库生成）。 */
    public List<RuntimeLogRecordDomainValueObj> drainRuntimes() {
        List<RuntimeLogRecordDomainValueObj> drained = new ArrayList<>();
        RuntimeLogAppDto event;
        while ((event = runtimes.poll()) != null) {
            drained.add(new RuntimeLogRecordDomainValueObj(null, event.occurredAt(), event.level(), event.traceId(),
                    event.service(), event.logger(), event.thread(), event.message(), event.exception(),
                    event.deviceId()));
        }
        return drained;
    }

    /** 累计丢弃条数（观测用）。 */
    public long droppedSoFar() {
        return droppedCount.get();
    }

    /** 各队列剩余未落库条数（观测用）。 */
    public Map<String, Integer> pendingSnapshot() {
        return Map.of("operations", operations.size(), "logins", logins.size(), "runtimes", runtimes.size());
    }

    private static String generateId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
