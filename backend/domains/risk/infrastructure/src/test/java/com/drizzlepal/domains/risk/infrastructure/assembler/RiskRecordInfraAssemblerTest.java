package com.drizzlepal.domains.risk.infrastructure.assembler;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistDomainValueObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskBlacklistInfraDataObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskEventInfraDataObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskRuleInfraDataObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskWhitelistInfraDataObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 记录装配器单元测试：覆盖所有 toDo/toRecord 及列表转换方法。 */
class RiskRecordInfraAssemblerTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 10, 1, 0, 0, 0);

    @Test
    void toDoAndToRecord_rule_shouldRoundTrip() {
        RiskRuleDomainValueObj record = new RiskRuleDomainValueObj("r1", "R101", "规则名", "LOGIN", 1, "[]", "BLOCK",
                "消息", "ACTIVE", NOW, NOW, "admin", "admin", false);

        TestIo.input("id", record.getId());
        TestIo.input("code", record.getCode());
        RiskRuleInfraDataObj doObj = RiskRecordInfraAssembler.toDo(record);

        TestIo.output("doCode", doObj.getCode());
        TestIo.output("doStatus", doObj.getStatus());

        assertEquals("R101", doObj.getCode());
        assertEquals("ACTIVE", doObj.getStatus());

        RiskRuleDomainValueObj back = RiskRecordInfraAssembler.toRecord(doObj);
        TestIo.output("backCode", back.getCode());
        assertEquals("R101", back.getCode());
        assertFalse(back.isDeleted());
    }

    @Test
    void toDoAndToRecord_rule_deletedTrue_shouldMapDeleted() {
        RiskRuleDomainValueObj record = new RiskRuleDomainValueObj("r1", "R101", "规则名", "LOGIN", 1, "[]", "BLOCK",
                "消息", "ACTIVE", NOW, NOW, "admin", "admin", true);

        TestIo.input("deleted", true);
        RiskRuleInfraDataObj doObj = RiskRecordInfraAssembler.toDo(record);
        TestIo.output("doDeleted", doObj.getDeleted());
        assertTrue(Boolean.TRUE.equals(doObj.getDeleted()));

        RiskRuleDomainValueObj back = RiskRecordInfraAssembler.toRecord(doObj);
        TestIo.output("backDeleted", back.isDeleted());
        assertTrue(back.isDeleted());
    }

    @Test
    void toDoAndToRecord_event_shouldRoundTrip() {
        RiskEventDomainValueObj record = new RiskEventDomainValueObj("e1", "LOGIN", "trace-1", "u1", "id1", "127.0.0.1",
                "dev1", 85, "HIGH", "BLOCK", "[\"R1\"]", "消息", NOW, NOW, "admin");

        TestIo.input("id", record.getId());
        TestIo.input("scene", record.getScene());
        RiskEventInfraDataObj doObj = RiskRecordInfraAssembler.toDo(record);

        TestIo.output("doScene", doObj.getScene());
        TestIo.output("doRiskScore", doObj.getRiskScore());

        assertEquals("LOGIN", doObj.getScene());
        assertEquals(85, doObj.getRiskScore());

        RiskEventDomainValueObj back = RiskRecordInfraAssembler.toRecord(doObj);
        TestIo.output("backScene", back.getScene());
        assertEquals("LOGIN", back.getScene());
    }

    @Test
    void toDoAndToRecord_blacklist_shouldRoundTrip() {
        RiskBlacklistDomainValueObj record = new RiskBlacklistDomainValueObj("b1", "IP", "1.2.3.4", "理由", null, NOW,
                "admin", false);

        TestIo.input("id", record.getId());
        TestIo.input("type", record.getType());
        RiskBlacklistInfraDataObj doObj = RiskRecordInfraAssembler.toDo(record);

        TestIo.output("doType", doObj.getType());
        TestIo.output("doValue", doObj.getValue());

        assertEquals("IP", doObj.getType());
        assertEquals("1.2.3.4", doObj.getValue());

        RiskBlacklistDomainValueObj back = RiskRecordInfraAssembler.toRecord(doObj);
        TestIo.output("backType", back.getType());
        assertEquals("IP", back.getType());
        assertFalse(back.isDeleted());
    }

    @Test
    void toRecord_blacklist_deletedNull_shouldMapFalse() {
        RiskBlacklistInfraDataObj doObj = new RiskBlacklistInfraDataObj();
        doObj.setId("b1");
        doObj.setType("IP");
        doObj.setDeleted(null);

        TestIo.input("deleted", "null");
        RiskBlacklistDomainValueObj back = RiskRecordInfraAssembler.toRecord(doObj);
        TestIo.output("backDeleted", back.isDeleted());
        assertFalse(back.isDeleted());
    }

    @Test
    void toRecord_blacklist_deletedTrue_shouldMapTrue() {
        RiskBlacklistInfraDataObj doObj = new RiskBlacklistInfraDataObj();
        doObj.setId("b1");
        doObj.setType("IP");
        doObj.setDeleted(true);

        TestIo.input("deleted", true);
        RiskBlacklistDomainValueObj back = RiskRecordInfraAssembler.toRecord(doObj);
        TestIo.output("backDeleted", back.isDeleted());
        assertTrue(back.isDeleted());
    }

    @Test
    void toDoAndToRecord_whitelist_shouldRoundTrip() {
        RiskWhitelistDomainValueObj record = new RiskWhitelistDomainValueObj("w1", "UID", "user-1", "理由", null, NOW,
                "admin", false);

        TestIo.input("id", record.getId());
        TestIo.input("type", record.getType());
        RiskWhitelistInfraDataObj doObj = RiskRecordInfraAssembler.toDo(record);

        TestIo.output("doType", doObj.getType());
        TestIo.output("doValue", doObj.getValue());

        assertEquals("UID", doObj.getType());
        assertEquals("user-1", doObj.getValue());

        RiskWhitelistDomainValueObj back = RiskRecordInfraAssembler.toRecord(doObj);
        TestIo.output("backType", back.getType());
        assertEquals("UID", back.getType());
        assertFalse(back.isDeleted());
    }

    @Test
    void toRecord_whitelist_deletedNull_shouldMapFalse() {
        RiskWhitelistInfraDataObj doObj = new RiskWhitelistInfraDataObj();
        doObj.setId("w1");
        doObj.setType("UID");
        doObj.setDeleted(null);

        TestIo.input("deleted", "null");
        RiskWhitelistDomainValueObj back = RiskRecordInfraAssembler.toRecord(doObj);
        TestIo.output("backDeleted", back.isDeleted());
        assertFalse(back.isDeleted());
    }

    @Test
    void toRuleRecords_shouldConvertList() {
        RiskRuleInfraDataObj doObj = new RiskRuleInfraDataObj();
        doObj.setId("r1");
        doObj.setCode("R101");
        doObj.setDeleted(false);
        List<RiskRuleInfraDataObj> list = List.of(doObj);

        TestIo.input("size", list.size());
        List<RiskRuleDomainValueObj> result = RiskRecordInfraAssembler.toRuleRecords(list);

        TestIo.output("resultSize", result.size());
        assertEquals(1, result.size());
        assertEquals("R101", result.get(0).getCode());
    }

    @Test
    void toEventRecords_shouldConvertList() {
        RiskEventInfraDataObj doObj = new RiskEventInfraDataObj();
        doObj.setId("e1");
        doObj.setScene("LOGIN");
        List<RiskEventInfraDataObj> list = List.of(doObj);

        TestIo.input("size", list.size());
        List<RiskEventDomainValueObj> result = RiskRecordInfraAssembler.toEventRecords(list);

        TestIo.output("resultSize", result.size());
        assertEquals(1, result.size());
        assertEquals("LOGIN", result.get(0).getScene());
    }

    @Test
    void toBlacklistRecords_shouldConvertList() {
        RiskBlacklistInfraDataObj doObj = new RiskBlacklistInfraDataObj();
        doObj.setId("b1");
        doObj.setType("IP");
        doObj.setDeleted(false);
        List<RiskBlacklistInfraDataObj> list = List.of(doObj);

        TestIo.input("size", list.size());
        List<RiskBlacklistDomainValueObj> result = RiskRecordInfraAssembler.toBlacklistRecords(list);

        TestIo.output("resultSize", result.size());
        assertEquals(1, result.size());
        assertEquals("IP", result.get(0).getType());
    }

    @Test
    void toWhitelistRecords_shouldConvertList() {
        RiskWhitelistInfraDataObj doObj = new RiskWhitelistInfraDataObj();
        doObj.setId("w1");
        doObj.setType("UID");
        doObj.setDeleted(false);
        List<RiskWhitelistInfraDataObj> list = List.of(doObj);

        TestIo.input("size", list.size());
        List<RiskWhitelistDomainValueObj> result = RiskRecordInfraAssembler.toWhitelistRecords(list);

        TestIo.output("resultSize", result.size());
        assertEquals(1, result.size());
        assertEquals("UID", result.get(0).getType());
    }

}
