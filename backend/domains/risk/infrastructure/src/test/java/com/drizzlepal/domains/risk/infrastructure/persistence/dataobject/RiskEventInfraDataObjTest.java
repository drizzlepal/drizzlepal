package com.drizzlepal.domains.risk.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** 风险事件 DO 单元测试：覆盖所有 getter/setter。 */
class RiskEventInfraDataObjTest {

    @Test
    void gettersAndSetters_shouldRoundTrip() {
        RiskEventInfraDataObj doObj = new RiskEventInfraDataObj();
        String id = "e1";
        String scene = "LOGIN";
        String traceId = "trace-1";
        String userId = "u1";
        String identifier = "id1";
        String ip = "127.0.0.1";
        String deviceId = "dev1";
        int riskScore = 85;
        String riskLevel = "HIGH";
        String decision = "BLOCK";
        String hitRuleCodesJson = "[\"R1\"]";
        String message = "命中规则";
        LocalDateTime occurredAt = LocalDateTime.of(2026, 10, 1, 10, 0);
        LocalDateTime createdAt = LocalDateTime.of(2026, 10, 1, 10, 0);
        String createdBy = "admin";

        TestIo.input("id", id);
        TestIo.input("scene", scene);
        TestIo.input("traceId", traceId);
        TestIo.input("userId", userId);
        TestIo.input("identifier", identifier);
        TestIo.input("ip", ip);
        TestIo.input("deviceId", deviceId);
        TestIo.input("riskScore", riskScore);
        TestIo.input("riskLevel", riskLevel);
        TestIo.input("decision", decision);
        TestIo.input("hitRuleCodesJson", hitRuleCodesJson);
        TestIo.input("message", message);
        TestIo.input("occurredAt", occurredAt);
        TestIo.input("createdAt", createdAt);
        TestIo.input("createdBy", createdBy);

        doObj.setId(id);
        doObj.setScene(scene);
        doObj.setTraceId(traceId);
        doObj.setUserId(userId);
        doObj.setIdentifier(identifier);
        doObj.setIp(ip);
        doObj.setDeviceId(deviceId);
        doObj.setRiskScore(riskScore);
        doObj.setRiskLevel(riskLevel);
        doObj.setDecision(decision);
        doObj.setHitRuleCodesJson(hitRuleCodesJson);
        doObj.setMessage(message);
        doObj.setOccurredAt(occurredAt);
        doObj.setCreatedAt(createdAt);
        doObj.setCreatedBy(createdBy);

        TestIo.output("getId", doObj.getId());
        TestIo.output("getScene", doObj.getScene());
        TestIo.output("getTraceId", doObj.getTraceId());
        TestIo.output("getUserId", doObj.getUserId());
        TestIo.output("getIdentifier", doObj.getIdentifier());
        TestIo.output("getIp", doObj.getIp());
        TestIo.output("getDeviceId", doObj.getDeviceId());
        TestIo.output("getRiskScore", doObj.getRiskScore());
        TestIo.output("getRiskLevel", doObj.getRiskLevel());
        TestIo.output("getDecision", doObj.getDecision());
        TestIo.output("getHitRuleCodesJson", doObj.getHitRuleCodesJson());
        TestIo.output("getMessage", doObj.getMessage());
        TestIo.output("getOccurredAt", doObj.getOccurredAt());
        TestIo.output("getCreatedAt", doObj.getCreatedAt());
        TestIo.output("getCreatedBy", doObj.getCreatedBy());

        assertEqual(id, doObj.getId());
        assertEqual(scene, doObj.getScene());
        assertEqual(traceId, doObj.getTraceId());
        assertEqual(userId, doObj.getUserId());
        assertEqual(identifier, doObj.getIdentifier());
        assertEqual(ip, doObj.getIp());
        assertEqual(deviceId, doObj.getDeviceId());
        assertEqual(Integer.valueOf(riskScore), Integer.valueOf(doObj.getRiskScore()));
        assertEqual(riskLevel, doObj.getRiskLevel());
        assertEqual(decision, doObj.getDecision());
        assertEqual(hitRuleCodesJson, doObj.getHitRuleCodesJson());
        assertEqual(message, doObj.getMessage());
        assertEqual(occurredAt, doObj.getOccurredAt());
        assertEqual(createdAt, doObj.getCreatedAt());
        assertEqual(createdBy, doObj.getCreatedBy());
    }

    private static void assertEqual(Object expected, Object actual) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError("expected=" + expected + " actual=" + actual);
        }
    }

}
