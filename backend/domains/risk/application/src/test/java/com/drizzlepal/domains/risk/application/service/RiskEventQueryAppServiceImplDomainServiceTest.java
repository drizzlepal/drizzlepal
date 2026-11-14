package com.drizzlepal.domains.risk.application.service;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventQueryDomainValueObj;
import com.drizzlepal.domains.risk.domain.repository.RiskEventRepositoryDomainRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** 风险事件查询服务单测：分页查询。 */
class RiskEventQueryAppServiceImplDomainServiceTest implements com.drizzlepal.domains.common.domain.service.DomainService {

    private RiskEventRepositoryDomainRepository eventRepository;

    private RiskEventQueryAppService service;

    @BeforeEach
    void setUp() {
        eventRepository = mock(RiskEventRepositoryDomainRepository.class);
        service = new RiskEventQueryAppServiceImpl(eventRepository);
    }

    @Test
    void pageEvents_shouldReturnPageResult() {
        RiskEventDomainValueObj event = new RiskEventDomainValueObj("event-1", "LOGIN", "trace-1", "user-1",
                "id-1", "1.1.1.1", "device-1", 10, "LOW", "PASS", "[]", "放行", LocalDateTime.now(),
                LocalDateTime.now(), "user-1");
        PageResult<RiskEventDomainValueObj> page = new PageResult<>(List.of(event), 1, 1, 10);
        when(eventRepository.page(any(RiskEventQueryDomainValueObj.class))).thenReturn(page);

        RiskEventQueryDomainValueObj query = new RiskEventQueryDomainValueObj(1, 10, null, null, "LOGIN", null, null,
                null, null, null, null);

        TestIo.input("page", 1);
        TestIo.input("size", 10);
        TestIo.output("total", page.getTotal());
        PageResult<RiskEventDomainValueObj> result = service.pageEvents(query);

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
        assertNotNull(result.getRecords().get(0).getId());
        Mockito.verify(eventRepository).page(any(RiskEventQueryDomainValueObj.class));
    }

}
