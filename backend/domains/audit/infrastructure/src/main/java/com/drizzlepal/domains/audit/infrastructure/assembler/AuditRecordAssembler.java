package com.drizzlepal.domains.audit.infrastructure.assembler;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.audit.domain.model.valueobject.LoginAuditRecord;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecord;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogRecord;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.LoginLogDO;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.OperationLogDO;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.RuntimeLogDO;

/**
 * 审计记录与 DO 的双向装配（静态工具，无状态）。
 */
public final class AuditRecordAssembler {

    private AuditRecordAssembler() {}

    /** 领域记录转 DO（入库用）。 */
    public static OperationLogDO toDo(OperationAuditRecord record) {
        OperationLogDO dataObject = new OperationLogDO();
        dataObject.setId(record.id());
        dataObject.setTraceId(record.traceId());
        dataObject.setOccurredAt(record.occurredAt());
        dataObject.setUserId(record.userId());
        dataObject.setUsername(record.username());
        dataObject.setModule(record.module());
        dataObject.setAction(record.action());
        dataObject.setMethod(record.method());
        dataObject.setPath(record.path());
        dataObject.setTargetType(record.targetType());
        dataObject.setTargetId(record.targetId());
        dataObject.setParamsDigest(record.paramsDigest());
        dataObject.setResult(record.result());
        dataObject.setErrorCode(record.errorCode());
        dataObject.setClientIp(record.clientIp());
        dataObject.setUserAgent(record.userAgent());
        dataObject.setDeviceId(record.deviceId());
        dataObject.setCostMs(record.costMs());
        dataObject.setCreatedAt(LocalDateTime.now());
        return dataObject;
    }

    /** DO 转领域记录（查询用）。 */
    public static OperationAuditRecord toRecord(OperationLogDO dataObject) {
        return new OperationAuditRecord(dataObject.getId(), dataObject.getTraceId(), dataObject.getOccurredAt(),
                dataObject.getUserId(), dataObject.getUsername(), dataObject.getModule(), dataObject.getAction(),
                dataObject.getMethod(), dataObject.getPath(), dataObject.getTargetType(), dataObject.getTargetId(),
                dataObject.getParamsDigest(), dataObject.getResult(), dataObject.getErrorCode(),
                dataObject.getClientIp(), dataObject.getUserAgent(), dataObject.getDeviceId(), dataObject.getCostMs());
    }

    /** DO 列表转领域记录列表。 */
    public static List<OperationAuditRecord> toOperationRecords(List<OperationLogDO> dataObjects) {
        return dataObjects.stream().map(AuditRecordAssembler::toRecord).toList();
    }

    /** 领域记录转 DO（入库用）。 */
    public static LoginLogDO toDo(LoginAuditRecord record) {
        LoginLogDO dataObject = new LoginLogDO();
        dataObject.setId(record.id());
        dataObject.setTraceId(record.traceId());
        dataObject.setOccurredAt(record.occurredAt());
        dataObject.setEvent(record.eventType());
        dataObject.setIdentifier(record.identifier());
        dataObject.setUserId(record.userId());
        dataObject.setUsername(record.username());
        dataObject.setSessionId(record.sessionId());
        dataObject.setTerminal(record.terminal());
        dataObject.setDeviceId(record.deviceId());
        dataObject.setClientIp(record.clientIp());
        dataObject.setUserAgent(record.userAgent());
        dataObject.setFailReason(record.failReason());
        dataObject.setCreatedAt(LocalDateTime.now());
        return dataObject;
    }

    /** DO 转领域记录（查询用）。 */
    public static LoginAuditRecord toRecord(LoginLogDO dataObject) {
        return new LoginAuditRecord(dataObject.getId(), dataObject.getTraceId(), dataObject.getOccurredAt(),
                dataObject.getEvent(), dataObject.getIdentifier(), dataObject.getUserId(), dataObject.getUsername(),
                dataObject.getSessionId(), dataObject.getTerminal(), dataObject.getDeviceId(), dataObject.getClientIp(),
                dataObject.getUserAgent(), dataObject.getFailReason());
    }

    /** DO 列表转领域记录列表。 */
    public static List<LoginAuditRecord> toLoginRecords(List<LoginLogDO> dataObjects) {
        return dataObjects.stream().map(AuditRecordAssembler::toRecord).toList();
    }

    /** 领域记录转 DO（入库用）。 */
    public static RuntimeLogDO toDo(RuntimeLogRecord record) {
        RuntimeLogDO dataObject = new RuntimeLogDO();
        dataObject.setId(record.id());
        dataObject.setOccurredAt(record.occurredAt());
        dataObject.setLevel(record.level());
        dataObject.setTraceId(record.traceId());
        dataObject.setService(record.service());
        dataObject.setLogger(record.logger());
        dataObject.setThread(record.thread());
        dataObject.setMessage(record.message());
        dataObject.setException(record.exception());
        dataObject.setDeviceId(record.deviceId());
        dataObject.setCreatedAt(LocalDateTime.now());
        return dataObject;
    }

    /** DO 转领域记录（查询用）。 */
    public static RuntimeLogRecord toRecord(RuntimeLogDO dataObject) {
        return new RuntimeLogRecord(dataObject.getId(), dataObject.getOccurredAt(), dataObject.getLevel(),
                dataObject.getTraceId(), dataObject.getService(), dataObject.getLogger(), dataObject.getThread(),
                dataObject.getMessage(), dataObject.getException(), dataObject.getDeviceId());
    }

    /** DO 列表转领域记录列表。 */
    public static List<RuntimeLogRecord> toRuntimeRecords(List<RuntimeLogDO> dataObjects) {
        return dataObjects.stream().map(AuditRecordAssembler::toRecord).toList();
    }
}
