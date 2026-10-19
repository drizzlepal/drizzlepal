package com.drizzlepal.domains.risk.infrastructure.persistence.assembler;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import com.drizzlepal.domains.risk.domain.model.RiskBlacklist;
import com.drizzlepal.domains.risk.domain.model.RiskEvent;
import com.drizzlepal.domains.risk.domain.model.RiskRule;
import com.drizzlepal.domains.risk.domain.model.RiskWhitelist;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskBlacklistDO;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskEventDO;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskRuleDO;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskWhitelistDO;

/**
 * 风控记录与 DO 的双向装配（静态工具，无状态）。
 */
public final class RiskRecordAssembler {

    private RiskRecordAssembler() {}

    /** 领域记录转 DO（入库用）。 */
    public static RiskRuleDO toDo(RiskRule record) {
        RiskRuleDO dataObject = new RiskRuleDO();
        dataObject.setId(record.id());
        dataObject.setCode(record.code());
        dataObject.setName(record.name());
        dataObject.setScene(record.scene());
        dataObject.setPriority(record.priority());
        dataObject.setConditionsJson(record.conditionsJson());
        dataObject.setAction(record.action());
        dataObject.setMessage(record.message());
        dataObject.setStatus(record.status());
        dataObject.setCreatedAt(record.createdAt());
        dataObject.setUpdatedAt(record.updatedAt());
        dataObject.setCreatedBy(record.createdBy());
        dataObject.setUpdatedBy(record.updatedBy());
        dataObject.setDeleted(record.deleted());
        return dataObject;
    }

    /** DO 转领域记录（查询用）。 */
    public static RiskRule toRecord(RiskRuleDO dataObject) {
        return new RiskRule(dataObject.getId(), dataObject.getCode(), dataObject.getName(),
                dataObject.getScene(), dataObject.getPriority(), dataObject.getConditionsJson(),
                dataObject.getAction(), dataObject.getMessage(), dataObject.getStatus(),
                dataObject.getCreatedAt(), dataObject.getUpdatedAt(), dataObject.getCreatedBy(),
                dataObject.getUpdatedBy(),
                dataObject.getDeleted() != null && dataObject.getDeleted());
    }

    /** 领域记录转 DO（入库用）。 */
    public static RiskEventDO toDo(RiskEvent record) {
        RiskEventDO dataObject = new RiskEventDO();
        dataObject.setId(record.id());
        dataObject.setScene(record.scene());
        dataObject.setTraceId(record.traceId());
        dataObject.setUserId(record.userId());
        dataObject.setIdentifier(record.identifier());
        dataObject.setIp(record.ip());
        dataObject.setDeviceId(record.deviceId());
        dataObject.setRiskScore(record.riskScore());
        dataObject.setRiskLevel(record.riskLevel());
        dataObject.setDecision(record.decision());
        dataObject.setHitRuleCodesJson(record.hitRuleCodesJson());
        dataObject.setMessage(record.message());
        dataObject.setOccurredAt(record.occurredAt());
        dataObject.setCreatedAt(record.createdAt());
        dataObject.setCreatedBy(record.createdBy());
        return dataObject;
    }

    /** DO 转领域记录（查询用）。 */
    public static RiskEvent toRecord(RiskEventDO dataObject) {
        return new RiskEvent(dataObject.getId(), dataObject.getScene(), dataObject.getTraceId(),
                dataObject.getUserId(), dataObject.getIdentifier(), dataObject.getIp(),
                dataObject.getDeviceId(), dataObject.getRiskScore(), dataObject.getRiskLevel(),
                dataObject.getDecision(), dataObject.getHitRuleCodesJson(), dataObject.getMessage(),
                dataObject.getOccurredAt(), dataObject.getCreatedAt(), dataObject.getCreatedBy());
    }

    /** 领域记录转 DO（入库用）。 */
    public static RiskBlacklistDO toDo(RiskBlacklist record) {
        RiskBlacklistDO dataObject = new RiskBlacklistDO();
        dataObject.setId(record.id());
        dataObject.setType(record.type());
        dataObject.setValue(record.value());
        dataObject.setReason(record.reason());
        dataObject.setExpiredAt(record.expiredAt());
        dataObject.setCreatedAt(record.createdAt());
        dataObject.setCreatedBy(record.createdBy());
        dataObject.setDeleted(record.deleted());
        return dataObject;
    }

    /** DO 转领域记录（查询用）。 */
    public static RiskBlacklist toRecord(RiskBlacklistDO dataObject) {
        return new RiskBlacklist(dataObject.getId(), dataObject.getType(), dataObject.getValue(),
                dataObject.getReason(), dataObject.getExpiredAt(), dataObject.getCreatedAt(),
                dataObject.getCreatedBy(),
                dataObject.getDeleted() != null && dataObject.getDeleted());
    }

    /** 领域记录转 DO（入库用）。 */
    public static RiskWhitelistDO toDo(RiskWhitelist record) {
        RiskWhitelistDO dataObject = new RiskWhitelistDO();
        dataObject.setId(record.id());
        dataObject.setType(record.type());
        dataObject.setValue(record.value());
        dataObject.setReason(record.reason());
        dataObject.setExpiredAt(record.expiredAt());
        dataObject.setCreatedAt(record.createdAt());
        dataObject.setCreatedBy(record.createdBy());
        dataObject.setDeleted(record.deleted());
        return dataObject;
    }

    /** DO 转领域记录（查询用）。 */
    public static RiskWhitelist toRecord(RiskWhitelistDO dataObject) {
        return new RiskWhitelist(dataObject.getId(), dataObject.getType(), dataObject.getValue(),
                dataObject.getReason(), dataObject.getExpiredAt(), dataObject.getCreatedAt(),
                dataObject.getCreatedBy(),
                dataObject.getDeleted() != null && dataObject.getDeleted());
    }

    /** DO 列表转领域记录列表。 */
    public static List<RiskRule> toRuleRecords(List<RiskRuleDO> dataObjects) {
        return dataObjects.stream().map(RiskRecordAssembler::toRecord).collect(Collectors.toList());
    }

    /** DO 列表转领域记录列表。 */
    public static List<RiskEvent> toEventRecords(List<RiskEventDO> dataObjects) {
        return dataObjects.stream().map(RiskRecordAssembler::toRecord).collect(Collectors.toList());
    }

    /** DO 列表转领域记录列表。 */
    public static List<RiskBlacklist> toBlacklistRecords(List<RiskBlacklistDO> dataObjects) {
        return dataObjects.stream().map(RiskRecordAssembler::toRecord).collect(Collectors.toList());
    }

    /** DO 列表转领域记录列表。 */
    public static List<RiskWhitelist> toWhitelistRecords(List<RiskWhitelistDO> dataObjects) {
        return dataObjects.stream().map(RiskRecordAssembler::toRecord).collect(Collectors.toList());
    }
}
