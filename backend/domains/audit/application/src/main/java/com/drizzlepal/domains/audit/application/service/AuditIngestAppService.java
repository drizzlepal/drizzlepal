package com.drizzlepal.domains.audit.application.service;

import java.util.List;

import com.drizzlepal.domains.audit.application.dto.AuditIngestAppDto;
import com.drizzlepal.domains.audit.application.dto.LoginAuditAppDto;
import com.drizzlepal.domains.audit.application.dto.OperationAuditAppDto;
import com.drizzlepal.domains.audit.application.dto.RuntimeLogAppDto;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.repository.LoginAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.OperationAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.RuntimeLogRecordRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 审计事件采集应用服务：跨域事件/运行日志先进有界缓冲，由域内调度器批量批量落库。
 *
 * <p>
 * 采集契约：入队永不阻塞业务、缓冲满即丢弃累计计数；落库失败不回滚业务（等批重试）， 丢弃/失败均可通过 {@link #droppedSoFar()}
 * 观测。
 * </p>
 */
public class AuditIngestAppService implements ApplicationService {

    /** 单表一次批量写入的批次上限。 */
    private static final int BATCH_SIZE = 500;

    /** 有界入队缓冲 DTO。 */
    private final AuditIngestAppDto buffer;

    /** 操作审计仓储。 */
    private final OperationAuditRecordRepositoryDomainRepository operationRepository;

    /** 认证审计仓储。 */
    private final LoginAuditRecordRepositoryDomainRepository loginRepository;

    /** 运行日志仓储。 */
    private final RuntimeLogRecordRepositoryDomainRepository runtimeRepository;

    /**
     * 构造采集服务。
     *
     * @param buffer
     *        有界入队缓冲
     * @param operationRepository
     *        操作审计仓储
     * @param loginRepository
     *        认证审计仓储
     * @param runtimeRepository
     *        运行日志仓储
     */
    public AuditIngestAppService(AuditIngestAppDto buffer,
            OperationAuditRecordRepositoryDomainRepository operationRepository,
            LoginAuditRecordRepositoryDomainRepository loginRepository,
            RuntimeLogRecordRepositoryDomainRepository runtimeRepository) {
        this.buffer = buffer;
        this.operationRepository = operationRepository;
        this.loginRepository = loginRepository;
        this.runtimeRepository = runtimeRepository;
    }

    /** 入队操作审计事件。 */
    public void enqueueOperation(OperationAuditAppDto event) {
        buffer.enqueueOperation(event);
    }

    /** 入队认证审计事件。 */
    public void enqueueLogin(LoginAuditAppDto event) {
        buffer.enqueueLogin(event);
    }

    /** 入队运行日志事件。 */
    public void enqueueRuntime(RuntimeLogAppDto event) {
        buffer.enqueueRuntime(event);
    }

    /**
     * 冲刷缓冲到仓储（手动调用或调度器驱动）。
     *
     * @return 本次实际落库的记录数
     */
    public int flushPending() {
        int flushed = flushOperations();
        flushed += flushLogins();
        flushed += flushRuntimes();
        return flushed;
    }

    /** 累计丢弃条数（观测用）。 */
    public long droppedSoFar() {
        return buffer.droppedSoFar();
    }

    /** 各队列剩余未落库条数（观测用）。 */
    public java.util.Map<String, Integer> pendingSnapshot() {
        return buffer.pendingSnapshot();
    }

    private int flushOperations() {
        List<OperationAuditRecordDomainValueObj> records = buffer.drainOperations();
        for (int from = 0; from < records.size(); from += BATCH_SIZE) {
            operationRepository.saveAll(records.subList(from, Math.min(from + BATCH_SIZE, records.size())));
        }
        return records.size();
    }

    private int flushLogins() {
        List<LoginAuditRecordDomainValueObj> records = buffer.drainLogins();
        for (int from = 0; from < records.size(); from += BATCH_SIZE) {
            loginRepository.saveAll(records.subList(from, Math.min(from + BATCH_SIZE, records.size())));
        }
        return records.size();
    }

    private int flushRuntimes() {
        List<RuntimeLogRecordDomainValueObj> records = buffer.drainRuntimes();
        for (int from = 0; from < records.size(); from += BATCH_SIZE) {
            runtimeRepository.saveAll(records.subList(from, Math.min(from + BATCH_SIZE, records.size())));
        }
        return records.size();
    }
}
