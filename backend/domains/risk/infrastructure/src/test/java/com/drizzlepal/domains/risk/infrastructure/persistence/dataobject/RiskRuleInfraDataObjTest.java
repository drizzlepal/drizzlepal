package com.drizzlepal.domains.risk.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** 风控规则 DO 单元测试：覆盖所有 getter/setter。 */
class RiskRuleInfraDataObjTest {

    @Test
    void gettersAndSetters_shouldRoundTrip() {
        RiskRuleInfraDataObj doObj = new RiskRuleInfraDataObj();
        String id = "r1";
        String code = "R101";
        String name = "规则名";
        String scene = "LOGIN";
        int priority = 1;
        String conditionsJson = "[]";
        String action = "BLOCK";
        String message = "消息";
        String status = "ACTIVE";
        LocalDateTime createdAt = LocalDateTime.of(2026, 10, 1, 10, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2026, 10, 2, 10, 0);
        String createdBy = "admin";
        String updatedBy = "admin";
        Boolean deleted = false;

        TestIo.input("id", id);
        TestIo.input("code", code);
        TestIo.input("name", name);
        TestIo.input("scene", scene);
        TestIo.input("priority", priority);
        TestIo.input("conditionsJson", conditionsJson);
        TestIo.input("action", action);
        TestIo.input("message", message);
        TestIo.input("status", status);
        TestIo.input("createdAt", createdAt);
        TestIo.input("updatedAt", updatedAt);
        TestIo.input("createdBy", createdBy);
        TestIo.input("updatedBy", updatedBy);
        TestIo.input("deleted", deleted);

        doObj.setId(id);
        doObj.setCode(code);
        doObj.setName(name);
        doObj.setScene(scene);
        doObj.setPriority(priority);
        doObj.setConditionsJson(conditionsJson);
        doObj.setAction(action);
        doObj.setMessage(message);
        doObj.setStatus(status);
        doObj.setCreatedAt(createdAt);
        doObj.setUpdatedAt(updatedAt);
        doObj.setCreatedBy(createdBy);
        doObj.setUpdatedBy(updatedBy);
        doObj.setDeleted(deleted);

        TestIo.output("getId", doObj.getId());
        TestIo.output("getCode", doObj.getCode());
        TestIo.output("getName", doObj.getName());
        TestIo.output("getScene", doObj.getScene());
        TestIo.output("getPriority", doObj.getPriority());
        TestIo.output("getConditionsJson", doObj.getConditionsJson());
        TestIo.output("getAction", doObj.getAction());
        TestIo.output("getMessage", doObj.getMessage());
        TestIo.output("getStatus", doObj.getStatus());
        TestIo.output("getCreatedAt", doObj.getCreatedAt());
        TestIo.output("getUpdatedAt", doObj.getUpdatedAt());
        TestIo.output("getCreatedBy", doObj.getCreatedBy());
        TestIo.output("getUpdatedBy", doObj.getUpdatedBy());
        TestIo.output("getDeleted", doObj.getDeleted());

        assertEqual(id, doObj.getId());
        assertEqual(code, doObj.getCode());
        assertEqual(name, doObj.getName());
        assertEqual(scene, doObj.getScene());
        assertEqual(Integer.valueOf(priority), Integer.valueOf(doObj.getPriority()));
        assertEqual(conditionsJson, doObj.getConditionsJson());
        assertEqual(action, doObj.getAction());
        assertEqual(message, doObj.getMessage());
        assertEqual(status, doObj.getStatus());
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
