package com.drizzlepal.domains.tag.infrastructure.config;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.application.service.TagAppService;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TagUsageRecalcSchedulerInfraConfigTest {

    @Test
    void shouldRecalcWithoutOperator() {
        TagAppService tagAppService = mock(TagAppService.class);
        when(tagAppService.recalcUsageCounts(null)).thenReturn(4);
        TagUsageRecalcSchedulerInfraConfig scheduler = new TagUsageRecalcSchedulerInfraConfig(tagAppService);

        TestIo.input("corrected", 4);
        scheduler.recalcUsageCounts();
        TestIo.output("invoked", true);
        verify(tagAppService).recalcUsageCounts(null);
    }

    @Test
    void shouldSwallowExceptionSoScheduleKeepsRunning() {
        TagAppService tagAppService = mock(TagAppService.class);
        when(tagAppService.recalcUsageCounts(null)).thenThrow(new IllegalStateException("引用域不可用"));
        TagUsageRecalcSchedulerInfraConfig scheduler = new TagUsageRecalcSchedulerInfraConfig(tagAppService);

        TestIo.input("exception", "IllegalStateException");
        scheduler.recalcUsageCounts();
        TestIo.output("swallowed", true);
        verify(tagAppService).recalcUsageCounts(null);
    }

}
