package com.drizzlepal.domains.risk.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** 白名单 DO 单元测试：覆盖所有 getter/setter。 */
class RiskWhitelistInfraDataObjTest {

    @Test
    void gettersAndSetters_shouldRoundTrip() {
        RiskWhitelistInfraDataObj doObj = new RiskWhitelistInfraDataObj();
        String id = "wl-1";
        String type = "UID";
        String value = "user-1";
        String reason = "白名单用户";
        LocalDateTime expiredAt = LocalDateTime.of(2026, 12, 31, 23, 59);
        LocalDateTime createdAt = LocalDateTime.of(2026, 10, 1, 0, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2026, 10, 2, 0, 0);
        String createdBy = "admin";
        String updatedBy = "admin";
        Boolean deleted = false;

        TestIo.input("id", id);
        TestIo.input("type", type);
        TestIo.input("value", value);
        TestIo.input("reason", reason);
        TestIo.input("expiredAt", expiredAt);
        TestIo.input("createdAt", createdAt);
        TestIo.input("updatedAt", updatedAt);
        TestIo.input("createdBy", createdBy);
        TestIo.input("updatedBy", updatedBy);
        TestIo.input("deleted", deleted);

        doObj.setId(id);
        doObj.setType(type);
        doObj.setValue(value);
        doObj.setReason(reason);
        doObj.setExpiredAt(expiredAt);
        doObj.setCreatedAt(createdAt);
        doObj.setUpdatedAt(updatedAt);
        doObj.setCreatedBy(createdBy);
        doObj.setUpdatedBy(updatedBy);
        doObj.setDeleted(deleted);

        TestIo.output("getId", doObj.getId());
        TestIo.output("getType", doObj.getType());
        TestIo.output("getValue", doObj.getValue());
        TestIo.output("getReason", doObj.getReason());
        TestIo.output("getExpiredAt", doObj.getExpiredAt());
        TestIo.output("getCreatedAt", doObj.getCreatedAt());
        TestIo.output("getUpdatedAt", doObj.getUpdatedAt());
        TestIo.output("getCreatedBy", doObj.getCreatedBy());
        TestIo.output("getUpdatedBy", doObj.getUpdatedBy());
        TestIo.output("getDeleted", doObj.getDeleted());

        assertEqual(id, doObj.getId());
        assertEqual(type, doObj.getType());
        assertEqual(value, doObj.getValue());
        assertEqual(reason, doObj.getReason());
        assertEqual(expiredAt, doObj.getExpiredAt());
        assertEqual(createdAt, doObj.getCreatedAt());
        assertEqual(updatedAt, doObj.getUpdatedAt());
        assertEqual(createdBy, doObj.getCreatedBy());
        assertEqual(updatedBy, doObj.getUpdatedBy());
        assertEqual(deleted, doObj.getDeleted());
    }

    private static void assertEqual(Object expected, Object actual) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError("expected=" + expected + " actual=" + actual);
        }
    }

}
