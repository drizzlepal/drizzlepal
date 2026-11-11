package com.drizzlepal.domains.audit.infrastructure.assembler;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.audit.domain.model.valueobject.AuthAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogRecordDomainValueObj;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.AuditInfraDataObj;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.OperationLogInfraDataObj;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.RuntimeLogInfraDataObj;

/**
 * 审计记录与 DO 的双向装配（静态工具，无状态）。
 */
public final class AuditRecordInfraAssembler implements InfrastructureAssembler {

    private AuditRecordInfraAssembler() {}

    /** 领域记录转 DO（入库用）。 */
    public static OperationLogInfraDataObj toDo(OperationAuditRecordDomainValueObj record) {
        OperationLogInfraDataObj dataObject = new OperationLogInfraDataObj();
        dataObject.setId(record.getId());
        dataObject.setTraceId(record.getTraceId());
        dataObject.setOccurredAt(record.getOccurredAt());
        dataObject.setUserId(record.getUserId());
        dataObject.setUsername(record.getUsername());
        dataObject.setModule(record.getModule());
        dataObject.setAction(record.getAction());
        dataObject.setMethod(record.getMethod());
        dataObject.setPath(record.getPath());
        dataObject.setParamsDigest(record.getParamsDigest());
        dataObject.setResult(record.getResult());
        dataObject.setErrorCode(record.getErrorCode());
        dataObject.setClientIp(record.getClientIp());
        dataObject.setUserAgent(record.getUserAgent());
        dataObject.setDeviceId(record.getDeviceId());
        dataObject.setCostMs(record.getCostMs());
        dataObject.setCreatedAt(LocalDateTime.now());
        return dataObject;
    }

    /** DO 转领域记录（查询用）。 */
    public static OperationAuditRecordDomainValueObj toRecord(OperationLogInfraDataObj dataObject) {
        return new OperationAuditRecordDomainValueObj(dataObject.getId(), dataObject.getTraceId(),
                dataObject.getOccurredAt(), dataObject.getUserId(), dataObject.getUsername(), dataObject.getModule(),
                dataObject.getAction(), dataObject.getMethod(), dataObject.getPath(), dataObject.getParamsDigest(),
                dataObject.getResult(), dataObject.getErrorCode(), dataObject.getClientIp(), dataObject.getUserAgent(),
                dataObject.getDeviceId(), dataObject.getCostMs());
    }

    /** DO 列表转领域记录列表。 */
    public static List<OperationAuditRecordDomainValueObj> toOperationRecords(
            List<OperationLogInfraDataObj> dataObjects) {
        return dataObjects.stream().map(AuditRecordInfraAssembler::toRecord).toList();
    }

    /** 领域记录转 DO（入库用）。 */
    public static AuditInfraDataObj toDo(AuthAuditRecordDomainValueObj record) {
        AuditInfraDataObj dataObject = new AuditInfraDataObj();
        dataObject.setId(record.getId());
        dataObject.setTraceId(record.getTraceId());
        dataObject.setOccurredAt(record.getOccurredAt());
        dataObject.setEvent(record.getEventType());
        dataObject.setIdentifier(record.getIdentifier());
        dataObject.setResourceId(record.getResourceId());
        dataObject.setUserId(record.getUserId());
        dataObject.setUsername(record.getUsername());
        dataObject.setSessionId(record.getSessionId());
        dataObject.setTerminal(record.getTerminal());
        dataObject.setDeviceId(record.getDeviceId());
        dataObject.setClientIp(record.getClientIp());
        dataObject.setUserAgent(record.getUserAgent());
        dataObject.setFailReason(record.getFailReason());
        dataObject.setResult(record.getResult());
        dataObject.setDetail(record.getDetail());
        dataObject.setCreatedAt(LocalDateTime.now());
        return dataObject;
    }

    /** DO 转领域记录（查询用）。 */
    public static AuthAuditRecordDomainValueObj toRecord(AuditInfraDataObj dataObject) {
        return new AuthAuditRecordDomainValueObj(dataObject.getId(), dataObject.getTraceId(),
                dataObject.getOccurredAt(), dataObject.getEvent(), dataObject.getIdentifier(),
                dataObject.getUserId(), dataObject.getUsername(), dataObject.getSessionId(),
                dataObject.getTerminal(), dataObject.getDeviceId(), dataObject.getClientIp(),
                dataObject.getUserAgent(), dataObject.getFailReason(),
                dataObject.getResourceId(), dataObject.getResult(), dataObject.getDetail());
    }

    /** DO 列表转领域记录列表。 */
    public static List<AuthAuditRecordDomainValueObj> toAudits(List<AuditInfraDataObj> dataObjects) {
        return dataObjects.stream().map(AuditRecordInfraAssembler::toRecord).toList();
    }

    /** 领域记录转 DO（入库用）。 */
    public static RuntimeLogInfraDataObj toDo(RuntimeLogRecordDomainValueObj record) {
        RuntimeLogInfraDataObj dataObject = new RuntimeLogInfraDataObj();
        dataObject.setId(record.getId());
        dataObject.setOccurredAt(record.getOccurredAt());
        dataObject.setLevel(record.getLevel());
        dataObject.setTraceId(record.getTraceId());
        dataObject.setService(record.getService());
        dataObject.setLogger(record.getLogger());
        dataObject.setThread(record.getThread());
        dataObject.setMessage(record.getMessage());
        dataObject.setException(record.getException());
        dataObject.setDeviceId(record.getDeviceId());
        dataObject.setCreatedAt(LocalDateTime.now());
        return dataObject;
    }

    /** DO 转领域记录（查询用）。 */
    public static RuntimeLogRecordDomainValueObj toRecord(RuntimeLogInfraDataObj dataObject) {
        return new RuntimeLogRecordDomainValueObj(dataObject.getId(), dataObject.getOccurredAt(), dataObject.getLevel(),
                dataObject.getTraceId(), dataObject.getService(), dataObject.getLogger(), dataObject.getThread(),
                dataObject.getMessage(), dataObject.getException(), dataObject.getDeviceId());
    }

    /** DO 列表转领域记录列表。 */
    public static List<RuntimeLogRecordDomainValueObj> toRuntimeRecords(List<RuntimeLogInfraDataObj> dataObjects) {
        return dataObjects.stream().map(AuditRecordInfraAssembler::toRecord).toList();
    }
}
