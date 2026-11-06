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
public final class RiskRecordInfraAssembler implements InfrastructureAssembler {

    private RiskRecordInfraAssembler() {}

    /** 领域记录转 DO（入库用）。 */
    public static RiskRuleInfraDataObj toDo(RiskRuleDomainValueObj record) {
        RiskRuleInfraDataObj dataObject = new RiskRuleInfraDataObj();
        dataObject.setId(record.getId());
        dataObject.setCode(record.getCode());
        dataObject.setName(record.getName());
        dataObject.setScene(record.getScene());
        dataObject.setPriority(record.getPriority());
        dataObject.setConditionsJson(record.getConditionsJson());
        dataObject.setAction(record.getAction());
        dataObject.setMessage(record.getMessage());
        dataObject.setStatus(record.getStatus());
        dataObject.setCreatedAt(record.getCreatedAt());
        dataObject.setUpdatedAt(record.getUpdatedAt());
        dataObject.setCreatedBy(record.getCreatedBy());
        dataObject.setUpdatedBy(record.getUpdatedBy());
        dataObject.setDeleted(record.isDeleted());
        return dataObject;
    }

    /** DO 转领域记录（查询用）。 */
    public static RiskRuleDomainValueObj toRecord(RiskRuleInfraDataObj dataObject) {
        return new RiskRuleDomainValueObj(dataObject.getId(), dataObject.getCode(), dataObject.getName(),
                dataObject.getScene(), dataObject.getPriority(), dataObject.getConditionsJson(), dataObject.getAction(),
                dataObject.getMessage(), dataObject.getStatus(), dataObject.getCreatedAt(), dataObject.getUpdatedAt(),
                dataObject.getCreatedBy(), dataObject.getUpdatedBy(),
                dataObject.getDeleted() != null && dataObject.getDeleted());
    }

    /** 领域记录转 DO（入库用）。 */
    public static RiskEventInfraDataObj toDo(RiskEventDomainValueObj record) {
        RiskEventInfraDataObj dataObject = new RiskEventInfraDataObj();
        dataObject.setId(record.getId());
        dataObject.setScene(record.getScene());
        dataObject.setTraceId(record.getTraceId());
        dataObject.setUserId(record.getUserId());
        dataObject.setIdentifier(record.getIdentifier());
        dataObject.setIp(record.getIp());
        dataObject.setDeviceId(record.getDeviceId());
        dataObject.setRiskScore(record.getRiskScore());
        dataObject.setRiskLevel(record.getRiskLevel());
        dataObject.setDecision(record.getDecision());
        dataObject.setHitRuleCodesJson(record.getHitRuleCodesJson());
        dataObject.setMessage(record.getMessage());
        dataObject.setOccurredAt(record.getOccurredAt());
        dataObject.setCreatedAt(record.getCreatedAt());
        dataObject.setCreatedBy(record.getCreatedBy());
        return dataObject;
    }

    /** DO 转领域记录（查询用）。 */
    public static RiskEventDomainValueObj toRecord(RiskEventInfraDataObj dataObject) {
        return new RiskEventDomainValueObj(dataObject.getId(), dataObject.getScene(), dataObject.getTraceId(),
                dataObject.getUserId(), dataObject.getIdentifier(), dataObject.getIp(), dataObject.getDeviceId(),
                dataObject.getRiskScore(), dataObject.getRiskLevel(), dataObject.getDecision(),
                dataObject.getHitRuleCodesJson(), dataObject.getMessage(), dataObject.getOccurredAt(),
                dataObject.getCreatedAt(), dataObject.getCreatedBy());
    }

    /** 领域记录转 DO（入库用）。 */
    public static RiskBlacklistInfraDataObj toDo(RiskBlacklistDomainValueObj record) {
        RiskBlacklistInfraDataObj dataObject = new RiskBlacklistInfraDataObj();
        dataObject.setId(record.getId());
        dataObject.setType(record.getType());
        dataObject.setValue(record.getValue());
        dataObject.setReason(record.getReason());
        dataObject.setExpiredAt(record.getExpiredAt());
        dataObject.setCreatedAt(record.getCreatedAt());
        dataObject.setCreatedBy(record.getCreatedBy());
        dataObject.setDeleted(record.isDeleted());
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
        dataObject.setId(record.getId());
        dataObject.setType(record.getType());
        dataObject.setValue(record.getValue());
        dataObject.setReason(record.getReason());
        dataObject.setExpiredAt(record.getExpiredAt());
        dataObject.setCreatedAt(record.getCreatedAt());
        dataObject.setCreatedBy(record.getCreatedBy());
        dataObject.setDeleted(record.isDeleted());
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
