package com.drizzlepal.domains.schedule.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.schedule.domain.model.aggregate.ScheduleDomainAggregate;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriorityDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatusDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleIdDomainValueObj;
import com.drizzlepal.domains.schedule.infrastructure.assembler.ScheduleInfraAssembler;
import com.drizzlepal.domains.schedule.infrastructure.persistence.dataobject.ScheduleInfraDataObj;
import com.drizzlepal.domains.schedule.infrastructure.persistence.mapper.ScheduleInfraMapper;
import com.drizzlepal.domains.schedule.infrastructure.persistence.mapper.ScheduleTagInfraMapper;

/** ScheduleInfraRepository 补充单元测试（缺失分支）。 */
class ScheduleInfraRepositoryExtendedTest {

    private ScheduleInfraMapper scheduleMapper;
    private ScheduleInfraAssembler scheduleAssembler;
    private ScheduleTagInfraMapper scheduleTagMapper;
    private TokenContextProvider tokenContextProvider;
    private ScheduleInfraRepository repository;

    @BeforeEach
    void setUp() {
        scheduleMapper = mock(ScheduleInfraMapper.class);
        scheduleAssembler = new ScheduleInfraAssembler();
        scheduleTagMapper = mock(ScheduleTagInfraMapper.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        repository = new ScheduleInfraRepository(scheduleMapper, scheduleAssembler, scheduleTagMapper,
                tokenContextProvider);
    }

    @Test
    void findByOwnerIdAndTimeRange_shouldReturnEmptyWhenTagIdsMatchNoSchedules() {
        when(scheduleTagMapper.selectScheduleIdsByTagIds(any())).thenReturn(List.of());

        TestIo.input("ownerId", "user-1");
        TestIo.input("tagIds", List.of("tag-nonexistent"));
        List<ScheduleDomainAggregate> result = repository.findByOwnerIdAndTimeRange("user-1", null, null,
                List.of("tag-nonexistent"));
        TestIo.output("resultSize", result.size());
        assertTrue(result.isEmpty());
    }

    @Test
    void deleteById_shouldDoNothingWhenScheduleNotFound() {
        when(scheduleMapper.selectById("sch-999")).thenReturn(null);

        TestIo.input("id", "sch-999");
        repository.deleteById(new ScheduleIdDomainValueObj("sch-999"));
        TestIo.output("deleteCalled", false);
        verify(scheduleMapper, org.mockito.Mockito.never()).updateById(org.mockito.ArgumentMatchers.<ScheduleInfraDataObj>any());
        assertTrue(true);
    }

    @Test
    void replaceTags_shouldHandleEmptyTagIds() {
        ScheduleDomainAggregate schedule = new ScheduleDomainAggregate(
                new ScheduleIdDomainValueObj("sch-1"), "user-1", "会议", null,
                LocalDateTime.of(2026, 8, 4, 9, 0), LocalDateTime.of(2026, 8, 4, 10, 0),
                false, null, SchedulePriorityDomainEnum.MEDIUM, ScheduleStatusDomainEnum.PENDING, List.of());
        schedule.setTagIds(List.of());

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));
        when(scheduleMapper.selectById("sch-1")).thenReturn(null);

        TestIo.input("scheduleId", "sch-1");
        TestIo.input("tagIds", List.of());
        repository.save(schedule);
        TestIo.output("deleteByScheduleIdCalled", true);
        verify(scheduleTagMapper).deleteByScheduleId("sch-1");
        assertTrue(true);
    }

    @Test
    void findPage_shouldReturnEmptyPageWhenNoTagMatch() {
        when(scheduleTagMapper.selectScheduleIdsByTagIds(any())).thenReturn(List.of());

        TestIo.input("page", 1);
        TestIo.input("size", 10);
        TestIo.input("tagIds", List.of("tag-none"));
        PageResult<ScheduleDomainAggregate> result = repository.findPage(1, 10, null, "user-1", null, null,
                List.of("tag-none"));
        TestIo.output("total", result.getTotal());
        assertEquals(0, result.getTotal());
        assertTrue(result.getRecords().isEmpty());
    }

}
