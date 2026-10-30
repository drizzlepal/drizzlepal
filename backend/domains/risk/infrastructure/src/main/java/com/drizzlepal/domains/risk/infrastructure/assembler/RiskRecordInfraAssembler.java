package com.drizzlepal.domains.risk.infrastructure.assembler;
import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

import java.util.List;
import java.util.stream.Collectors;

import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistDomainValueObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskBlacklistInfraDataObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskEventInfraDataObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskRuleInfraDataObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskWhitelistInfraDataObj;

/**
 * 风控记录与 DO 的双向装配（静态工具，无状态）。
 */
public final  class RiskRecordInfraAssembler implements InfrastructureAssembler {

    private RiskRecordInfraAssembler () {}

    /** 领域记录转 DO（入库用）。 */
    public static RiskRuleInfraDataObj toDo(RiskRuleDomainValueObj record) {
        RiskRuleInfraDataObj dataObject = new RiskRuleInfraDataObj();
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
    public static RiskRuleDomainValueObj toRecord(RiskRuleInfraDataObj dataObject) {
        return new RiskRuleDomainValueObj(dataObject.getId(), dataObject.getCode(), dataObject.getName(), dataObject.getScene(),
                dataObject.getPriority(), dataObject.getConditionsJson(), dataObject.getAction(),
                dataObject.getMessage(), dataObject.getStatus(), dataObject.getCreatedAt(), dataObject.getUpdatedAt(),
                dataObject.getCreatedBy(), dataObject.getUpdatedBy(),
                dataObject.getDeleted() != null && dataObject.getDeleted());
    }

    /** 领域记录转 DO（入库用）。 */
    public static RiskEventInfraDataObj toDo(RiskEventDomainValueObj record) {
        RiskEventInfraDataObj dataObject = new RiskEventInfraDataObj();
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
    public static RiskEventDomainValueObj toRecord(RiskEventInfraDataObj dataObject) {
        return new RiskEventDomainValueObj(dataObject.getId(), dataObject.getScene(), dataObject.getTraceId(), dataObject.getUserId(),
                dataObject.getIdentifier(), dataObject.getIp(), dataObject.getDeviceId(), dataObject.getRiskScore(),
                dataObject.getRiskLevel(), dataObject.getDecision(), dataObject.getHitRuleCodesJson(),
                dataObject.getMessage(), dataObject.getOccurredAt(), dataObject.getCreatedAt(),
                dataObject.getCreatedBy());
    }

    /** 领域记录转 DO（入库用）。 */
    public static RiskBlacklistInfraDataObj toDo(RiskBlacklistDomainValueObj record) {
        RiskBlacklistInfraDataObj dataObject = new RiskBlacklistInfraDataObj();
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
    public static RiskBlacklistDomainValueObj toRecord(RiskBlacklistInfraDataObj dataObject) {
        return new RiskBlacklistDomainValueObj(dataObject.getId(), dataObject.getType(), dataObject.getValue(),
                dataObject.getReason(), dataObject.getExpiredAt(), dataObject.getCreatedAt(), dataObject.getCreatedBy(),
                dataObject.getDeleted() != null && dataObject.getDeleted());
    }

    /** 领域记录转 DO（入库用）。 */
    public static RiskWhitelistInfraDataObj toDo(RiskWhitelistDomainValueObj record) {
        RiskWhitelistInfraDataObj dataObject = new RiskWhitelistInfraDataObj();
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
    public static RiskWhitelistDomainValueObj toRecord(RiskWhitelistInfraDataObj dataObject) {
        return new RiskWhitelistDomainValueObj(dataObject.getId(), dataObject.getType(), dataObject.getValue(),
                dataObject.getReason(), dataObject.getExpiredAt(), dataObject.getCreatedAt(), dataObject.getCreatedBy(),
                dataObject.getDeleted() != null && dataObject.getDeleted());
    }

    /** DO 列表转领域记录列表。 */
    public static List<RiskRuleDomainValueObj> toRuleRecords(List<RiskRuleInfraDataObj> dataObjects) {
        return dataObjects.stream().map(RiskRecordInfraAssembler::toRecord).collect(Collectors.toList());
    }

    /** DO 列表转领域记录列表。 */
    public static List<RiskEventDomainValueObj> toEventRecords(List<RiskEventInfraDataObj> dataObjects) {
        return dataObjects.stream().map(RiskRecordInfraAssembler::toRecord).collect(Collectors.toList());
    }

    /** DO 列表转领域记录列表。 */
    public static List<RiskBlacklistDomainValueObj> toBlacklistRecords(List<RiskBlacklistInfraDataObj> dataObjects) {
        return dataObjects.stream().map(RiskRecordInfraAssembler::toRecord).collect(Collectors.toList());
    }

    /** DO 列表转领域记录列表。 */
    public static List<RiskWhitelistDomainValueObj> toWhitelistRecords(List<RiskWhitelistInfraDataObj> dataObjects) {
        return dataObjects.stream().map(RiskRecordInfraAssembler::toRecord).collect(Collectors.toList());
    }
}
