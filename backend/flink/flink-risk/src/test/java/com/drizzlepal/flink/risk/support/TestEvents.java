package com.drizzlepal.flink.risk.support;

import com.drizzlepal.flink.risk.model.RiskEvent;

/**
 * 测试事件工厂：集中构造各类型风控事件，避免测试里散落大量 setter 调用。
 */
public final class TestEvents {

    /** 测试用户标识。 */
    public static final String USER = "u-1001";

    /** 测试设备标识。 */
    public static final String DEVICE = "device-a";

    /** 测试会话标识。 */
    public static final String SESSION = "session-a";

    /** 测试 IP。 */
    public static final String IP = "10.1.1.1";

    /** 窗口对齐用基准时间戳（整分钟边界，避免跨分钟分桶影响断言）。 */
    public static final long BASE_TS = 1_700_000_040_000L;

    private TestEvents() {
    }

    /**
     * 构造登录事件。
     *
     * @param type     事件类型（LOGIN_SUCCESS / LOGIN_FAIL）
     * @param userId   用户标识
     * @param ip       IP
     * @param deviceId 设备标识
     * @param tsMs     事件时间戳
     * @return 风控事件
     */
    public static RiskEvent login(String type, String userId, String ip, String deviceId, long tsMs) {
        RiskEvent event = new RiskEvent();
        event.setEventId(type + "-" + ip + "-" + tsMs);
        event.setEventType(type);
        event.setUserId(userId);
        event.setDeviceId(deviceId);
        event.setSessionId(SESSION);
        event.setIp(ip);
        event.setCountry("CN");
        event.setCity("Hangzhou");
        event.setAction("login");
        event.setTsMs(tsMs);
        return event;
    }

    /**
     * 构造交易事件。
     *
     * @param userId 用户标识
     * @param amount 交易金额
     * @param tsMs   事件时间戳
     * @return 风控事件
     */
    public static RiskEvent transaction(String userId, double amount, long tsMs) {
        RiskEvent event = new RiskEvent();
        event.setEventId("tx-" + userId + "-" + tsMs);
        event.setEventType(RiskEvent.TYPE_TRANSACTION);
        event.setUserId(userId);
        event.setDeviceId(DEVICE);
        event.setSessionId(SESSION);
        event.setIp(IP);
        event.setAmount(amount);
        event.setResourceId("order-1");
        event.setAction("pay");
        event.setTsMs(tsMs);
        return event;
    }

    /**
     * 构造会话类事件。
     *
     * @param type      事件类型（SESSION_CREATE / IP_CHANGE）
     * @param userId    用户标识
     * @param sessionId 会话标识
     * @param ip        IP
     * @param tsMs      事件时间戳
     * @return 风控事件
     */
    public static RiskEvent session(String type, String userId, String sessionId, String ip, long tsMs) {
        RiskEvent event = new RiskEvent();
        event.setEventId(type + "-" + sessionId + "-" + tsMs);
        event.setEventType(type);
        event.setUserId(userId);
        event.setSessionId(sessionId);
        event.setIp(ip);
        event.setDeviceId(DEVICE);
        event.setTsMs(tsMs);
        return event;
    }

    /**
     * 构造带告警的登录事件。
     *
     * @param alert 告警类型
     * @return 风控事件
     */
    public static RiskEvent alertEvent(String alert) {
        RiskEvent event = login(RiskEvent.TYPE_LOGIN_FAIL, USER, IP, DEVICE, BASE_TS);
        event.addAlert(alert);
        return event;
    }
}
