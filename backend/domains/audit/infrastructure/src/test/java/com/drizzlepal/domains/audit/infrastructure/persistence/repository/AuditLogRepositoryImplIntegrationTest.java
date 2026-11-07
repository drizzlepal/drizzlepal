package com.drizzlepal.domains.audit.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.audit.application.dto.LoginAuditAppDto;
import com.drizzlepal.domains.audit.application.dto.OperationAuditAppDto;
import com.drizzlepal.domains.audit.application.dto.RuntimeLogAppDto;
import com.drizzlepal.domains.audit.application.service.AuditIngestAppService;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginAuditEventTypeDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.LoginLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RegionStatDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.repository.LoginAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.OperationAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.RuntimeLogRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.infrastructure.AbstractAuditIntegrationTest;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.LoginLogInfraDataObj;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.OperationLogInfraDataObj;
import com.drizzlepal.domains.audit.infrastructure.persistence.mapper.LoginLogInfraMapper;
import com.drizzlepal.domains.audit.infrastructure.persistence.mapper.OperationLogInfraMapper;
import com.drizzlepal.domains.audit.infrastructure.persistence.mapper.RuntimeLogInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 审计事件采集与三类日志仓储集成测试：入队缓冲 → 批量落库 → 分页/统计/删除往返。
 */
class TraceLogRepositoryImplIntegrationTest extends AbstractAuditIntegrationTest {

    private static final String TRACE_ID = "tr-integration";

    private static final LocalDateTime NOW = LocalDateTime.now();

    @Autowired
    private OperationLogInfraMapper operationLogMapper;

    @Autowired
    private LoginLogInfraMapper loginLogMapper;

    @Autowired
    private RuntimeLogInfraMapper runtimeLogMapper;

    @Autowired
    private AuditIngestAppService auditIngestService;

    @Autowired
    private OperationAuditRecordRepositoryDomainRepository operationRepository;

    @Autowired
    private LoginAuditRecordRepositoryDomainRepository loginRepository;

    @Autowired
    private RuntimeLogRecordRepositoryDomainRepository runtimeRepository;

    @BeforeEach
    void cleanUp() {
        operationLogMapper.delete(null);
        loginLogMapper.delete(null);
        runtimeLogMapper.delete(null);
    }

    @Test
    void flushPending_shouldPersistOperationEventAndPageIt() {
        TestIo.input("event.userId", "u1");
        auditIngestService.enqueueOperation(
                operationAuditAppDto(null, TRACE_ID, NOW, "u1", "tester", "tool", "create", "POST", "/api/admin/tools",
                        "tool", "tool-1", "{\"name\":\"demo\"}", "SUCCESS", null, "127.0.0.1", "ua", null, 120));
        int flushed = auditIngestService.flushPending();
        PageResult<OperationAuditRecordDomainValueObj> page = operationRepository
                .page(new OperationLogQueryDomainValueObj(1, 20, null, null, "u1", null, null, null, null, null));

        TestIo.output("flushed", flushed);
        TestIo.output("page.total", page.getTotal());
        assertEquals(1, flushed);
        assertEquals(1, page.getTotal());
        OperationAuditRecordDomainValueObj saved = page.getRecords().get(0);
        assertEquals("tool", saved.getModule());
        assertEquals("create", saved.getAction());
        assertTrue(saved.getId() != null && !saved.getId().isBlank());
    }

    @Test
    void flushPending_shouldPersistLoginEventWithEventType() {
        TestIo.input("event.eventType", LoginAuditEventTypeDomainValueObj.LOGIN_FAIL);
        auditIngestService
                .enqueueLogin(new LoginAuditAppDto("tr-login", NOW, LoginAuditEventTypeDomainValueObj.LOGIN_FAIL,
                        "admin", "super.admin.user", "admin", "sess-1", "mobile", "d1", "127.0.0.1", "ua", "账号密码错误"));
        auditIngestService.flushPending();
        PageResult<LoginAuditRecordDomainValueObj> page = loginRepository.page(new LoginLogQueryDomainValueObj(1, 20,
                null, null, LoginAuditEventTypeDomainValueObj.LOGIN_FAIL, null, null, null, null));

        TestIo.output("page.total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("sess-1", page.getRecords().get(0).getSessionId());
        assertEquals("tr-login", page.getRecords().get(0).getTraceId());
    }

    @Test
    void countByResultSince_shouldAggregateOperationResult() {
        TestIo.input("operation.results", "SUCCESS,FAIL");
        enqueueOperationDirect("op-1", "SUCCESS", NOW);
        enqueueOperationDirect("op-2", "FAIL", NOW);
        auditIngestService.flushPending();
        Map<String, Long> counts = operationRepository.countByResultSince(NOW.minusHours(1));

        TestIo.output("counts.SUCCESS", counts.get("SUCCESS"));
        TestIo.output("counts.FAIL", counts.get("FAIL"));
        assertEquals(1, counts.get("SUCCESS"));
        assertEquals(1, counts.get("FAIL"));
    }

    @Test
    void countErrorSince_shouldCountErrorLevelOnly() {
        TestIo.input("runtime.levels", "ERROR,WARN");
        auditIngestService.enqueueRuntime(runtimeLogAppDto(NOW, "ERROR", TRACE_ID, "audit-test", "com.example.Demo",
                "main", "boom", "RuntimeException: boom", null));
        auditIngestService.enqueueRuntime(runtimeLogAppDto(NOW, "WARN", TRACE_ID, "audit-test", "com.example.Demo2",
                "main", "careful", null, null));
        auditIngestService.flushPending();
        PageResult<RuntimeLogRecordDomainValueObj> errorPage = runtimeRepository
                .page(new RuntimeLogQueryDomainValueObj(1, 20, null, null, "ERROR", null, null, null, null));
        long errorCount = runtimeRepository.countErrorSince(NOW.minusHours(1));

        TestIo.output("errorPage.total", errorPage.getTotal());
        TestIo.output("countError", errorCount);
        assertEquals(1, errorPage.getTotal());
        assertEquals(1, errorCount);
    }

    @Test
    void deleteOccurredBefore_shouldRemoveExpiredOperationRows() {
        TestIo.input("expired.rows", 1);
        enqueueOperationDirect("op-old", "SUCCESS", LocalDateTime.now().minusDays(120));
        auditIngestService.flushPending();
        long deleted = operationRepository.deleteOccurredBefore(LocalDateTime.now().minusDays(100));

        TestIo.output("deleted", deleted);
        assertEquals(1, deleted);
        assertTrue(operationRepository
                .page(new OperationLogQueryDomainValueObj(1, 20, null, null, null, null, null, null, null, null))
                .getTotal() == 0);
    }

    @Test
    void saveAll_shouldBatchInsertLoginLogs() {
        TestIo.input("batch.size", 250);
        for (int i = 0; i < 250; i++) {
            auditIngestService.enqueueLogin(
                    new LoginAuditAppDto("tr-batch-" + i, NOW, LoginAuditEventTypeDomainValueObj.LOGIN_SUCCESS, "admin",
                            "super.admin.user", "admin", "s-" + i, "mobile", null, "127.0.0.1", "ua", null));
        }
        auditIngestService.flushPending();
        PageResult<LoginAuditRecordDomainValueObj> page = loginRepository
                .page(new LoginLogQueryDomainValueObj(1, 20, null, null, null, null, null, null, null));

        TestIo.output("page.total", page.getTotal());
        assertEquals(250, page.getTotal());
    }

    @Test
    void regionStatsSince_shouldAggregateOperationAndLoginByRegion() {
        TestIo.input("region.rows", "浙江省/杭州市 ×2 op, 操作记录含内网 IP 不出省, 登录记录 ×1 同省市");
        operationLogMapper.insert(operationDo("op-r1", "SUCCESS", NOW, "浙江省", "杭州市", "1.1.1.1"));
        operationLogMapper.insert(operationDo("op-r2", "FAIL", NOW, "浙江省", "杭州市", "1.1.1.2"));
        operationLogMapper.insert(operationDo("op-r3", "SUCCESS", NOW, null, null, "127.0.0.1"));
        loginLogMapper.insert(loginDo("lg-r1", NOW, "浙江省", "杭州市"));

        List<RegionStatDomainValueObj> operationStats = operationRepository.regionStatsSince(NOW.minusHours(1));
        List<RegionStatDomainValueObj> loginStats = loginRepository.regionStatsSince(NOW.minusHours(1));

        TestIo.output("operationStats.size", operationStats.size());
        TestIo.output("loginStats.size", loginStats.size());
        assertEquals(1, operationStats.size());
        RegionStatDomainValueObj province = operationStats.get(0);
        assertEquals("浙江省", province.getProvince());
        assertEquals("杭州市", province.getCity());
        assertEquals(2L, province.getOperationCount());
        assertEquals(1L, province.getErrorCount());
        assertEquals(2L, province.getUniqueIpCount());
        assertEquals(0L, province.getLoginCount());
        assertEquals(1, loginStats.size());
        assertEquals(1L, loginStats.get(0).getLoginCount());
        assertEquals("浙江省", loginStats.get(0).getProvince());
    }

    private void enqueueOperationDirect(String id, String result, LocalDateTime occurredAt) {
        auditIngestService.enqueueOperation(operationAuditAppDto(id, TRACE_ID, occurredAt, "u1", "tester", "tool",
                "create", "POST", "/api/admin/tools", null, null, null, result, null, "127.0.0.1", "ua", null, 80));
    }

    /**
     * OperationAuditAppDto 为无构造器的 JavaBean（@Data），测试内用 setter 组装入参。
     */
    private static OperationAuditAppDto operationAuditAppDto(String id, String traceId, LocalDateTime occurredAt,
            String userId, String username, String module, String action, String method, String path, String targetType,
            String targetId, String paramsDigest, String result, String errorCode, String clientIp, String userAgent,
            String deviceId, int costMs) {
        OperationAuditAppDto dto = new OperationAuditAppDto();
        dto.setId(id);
        dto.setTraceId(traceId);
        dto.setOccurredAt(occurredAt);
        dto.setUserId(userId);
        dto.setUsername(username);
        dto.setModule(module);
        dto.setAction(action);
        dto.setMethod(method);
        dto.setPath(path);
        dto.setTargetType(targetType);
        dto.setTargetId(targetId);
        dto.setParamsDigest(paramsDigest);
        dto.setResult(result);
        dto.setErrorCode(errorCode);
        dto.setClientIp(clientIp);
        dto.setUserAgent(userAgent);
        dto.setDeviceId(deviceId);
        dto.setCostMs(costMs);
        return dto;
    }

    /**
     * RuntimeLogAppDto 为无构造器的 JavaBean（@Data），测试内用 setter 组装入参。
     */
    private static RuntimeLogAppDto runtimeLogAppDto(LocalDateTime occurredAt, String level, String traceId,
            String service, String logger, String thread, String message, String exception, String deviceId) {
        RuntimeLogAppDto dto = new RuntimeLogAppDto();
        dto.setOccurredAt(occurredAt);
        dto.setLevel(level);
        dto.setTraceId(traceId);
        dto.setService(service);
        dto.setLogger(logger);
        dto.setThread(thread);
        dto.setMessage(message);
        dto.setException(exception);
        dto.setDeviceId(deviceId);
        return dto;
    }

    /** 直插操作日志 DO（绕过解析器，直接携带地域字段）。 */
    private OperationLogInfraDataObj operationDo(String id, String result, LocalDateTime occurredAt, String province,
            String city, String clientIp) {
        OperationLogInfraDataObj dataObject = new OperationLogInfraDataObj();
        dataObject.setId(id);
        dataObject.setTraceId(TRACE_ID);
        dataObject.setOccurredAt(occurredAt);
        dataObject.setModule("tool");
        dataObject.setAction("create");
        dataObject.setMethod("POST");
        dataObject.setResult(result);
        dataObject.setClientIp(clientIp);
        dataObject.setCostMs(80);
        dataObject.setProvince(province);
        dataObject.setCity(city);
        dataObject.setCreatedAt(occurredAt);
        return dataObject;
    }

    /** 直插登录日志 DO（绕过解析器，直接携带地域字段）。 */
    private LoginLogInfraDataObj loginDo(String id, LocalDateTime occurredAt, String province, String city) {
        LoginLogInfraDataObj dataObject = new LoginLogInfraDataObj();
        dataObject.setId(id);
        dataObject.setTraceId(TRACE_ID);
        dataObject.setOccurredAt(occurredAt);
        dataObject.setEvent(LoginAuditEventTypeDomainValueObj.LOGIN_SUCCESS);
        dataObject.setClientIp("1.1.1.1");
        dataObject.setProvince(province);
        dataObject.setCity(city);
        dataObject.setCreatedAt(occurredAt);
        return dataObject;
    }

}
