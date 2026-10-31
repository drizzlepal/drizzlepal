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

/** 日程仓储单元测试（Mockito，不依赖数据库）。 */
class ScheduleInfraRepositoryTest {

    private ScheduleInfraMapper scheduleMapper;
    private ScheduleInfraAssembler scheduleAssembler;
    private ScheduleTagInfraMapper scheduleTagMapper;
    private TokenContextProvider tokenContextProvider;
    private ScheduleInfraRepository repository;

    private static final String ID = "schedule-1";
    private static final String OWNER_ID = "user-1";
    private static final String TITLE = "会议";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 8, 12, 10, 0, 0);
    private static final LocalDateTime START = LocalDateTime.of(2026, 8, 12, 10, 0, 0);
    private static final LocalDateTime END = LocalDateTime.of(2026, 8, 12, 11, 0, 0);

    @BeforeEach
    void setUp() {
        scheduleMapper = mock(ScheduleInfraMapper.class);
        scheduleAssembler = new ScheduleInfraAssembler();
        scheduleTagMapper = mock(ScheduleTagInfraMapper.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        repository = new ScheduleInfraRepository(scheduleMapper, scheduleAssembler, scheduleTagMapper,
                tokenContextProvider);
    }

    private ScheduleInfraDataObj newDataObject() {
        ScheduleInfraDataObj dataObject = new ScheduleInfraDataObj();
        dataObject.setId(ID);
        dataObject.setOwnerId(OWNER_ID);
        dataObject.setTitle(TITLE);
        dataObject.setDescription("描述");
        dataObject.setStartTime(START);
        dataObject.setEndTime(END);
        dataObject.setAllDay(false);
        dataObject.setLocation("会议室A");
        dataObject.setPriority(SchedulePriorityDomainEnum.MEDIUM.name());
        dataObject.setStatus(ScheduleStatusDomainEnum.COMPLETED.name());
        dataObject.setDeleted(false);
        return dataObject;
    }

    @Test
    void save_shouldSaveScheduleAndReplaceTags() {
        ScheduleDomainAggregate schedule = new ScheduleDomainAggregate(new ScheduleIdDomainValueObj(ID), OWNER_ID,
                TITLE, "描述", START, END, false, "会议室A", SchedulePriorityDomainEnum.MEDIUM,
                ScheduleStatusDomainEnum.COMPLETED);
        schedule.setTagIds(List.of("tag-1"));

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));
        when(scheduleMapper.selectById(ID)).thenReturn(null);

        TestIo.input("scheduleId", schedule.getId().getValue());
        TestIo.input("ownerId", schedule.getOwnerId());
        repository.save(schedule);

        verify(scheduleMapper).insert(any(ScheduleInfraDataObj.class));
        verify(scheduleTagMapper).deleteByScheduleId(ID);
        TestIo.output("insertCalled", true);
        TestIo.output("tagsReplaced", true);
        assertTrue(true);
    }

    @Test
    void findById_shouldReturnScheduleWhenExists() {
        ScheduleInfraDataObj dataObject = newDataObject();
        when(scheduleMapper.selectById(ID)).thenReturn(dataObject);
        when(scheduleTagMapper.selectTagIdsByScheduleId(ID)).thenReturn(List.of());

        TestIo.input("id", ID);
        Optional<ScheduleDomainAggregate> result = repository.findById(new ScheduleIdDomainValueObj(ID));

        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId().getValue());
        assertEquals(TITLE, result.get().getTitle());
        TestIo.output("found", true);
        TestIo.output("title", result.get().getTitle());
    }

    @Test
    void findById_shouldReturnEmptyWhenNotExists() {
        when(scheduleMapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", ID);
        Optional<ScheduleDomainAggregate> result = repository.findById(new ScheduleIdDomainValueObj(ID));

        assertFalse(result.isPresent());
        TestIo.output("found", false);
    }

    @Test
    void findByOwnerIdAndTimeRange_shouldReturnSchedules() {
        ScheduleInfraDataObj dataObject = newDataObject();
        when(scheduleMapper.selectList(any())).thenReturn(List.of(dataObject));
        when(scheduleTagMapper.selectScheduleIdsByTagIds(any())).thenReturn(List.of(ID));
        when(scheduleTagMapper.selectTagIdsByScheduleId(ID)).thenReturn(List.of());

        TestIo.input("ownerId", OWNER_ID);
        List<ScheduleDomainAggregate> result = repository.findByOwnerIdAndTimeRange(OWNER_ID, START, END, List.of());

        assertEquals(1, result.size());
        TestIo.output("resultSize", result.size());
    }

    @Test
    void deleteById_shouldSoftDelete() {
        ScheduleInfraDataObj dataObject = newDataObject();
        when(scheduleMapper.selectById(ID)).thenReturn(dataObject);
        when(scheduleTagMapper.selectTagIdsByScheduleId(ID)).thenReturn(List.of());
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));

        TestIo.input("id", ID);
        repository.deleteById(new ScheduleIdDomainValueObj(ID));

        verify(scheduleMapper).updateById(any(ScheduleInfraDataObj.class));
        TestIo.output("softDeleteCalled", true);
        assertTrue(true);
    }

    @Test
    void findPage_shouldReturnPagedResult() {
        ScheduleInfraDataObj dataObject = newDataObject();

        Page<ScheduleInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(dataObject));
        pageResult.setTotal(1L);
        when(scheduleMapper.selectPage(any(Page.class), any())).thenReturn(pageResult);
        when(scheduleTagMapper.selectTagIdsByScheduleId(ID)).thenReturn(List.of());

        TestIo.input("page", 1);
        TestIo.input("size", 10);
        PageResult<ScheduleDomainAggregate> result = repository.findPage(1, 10, null, OWNER_ID, START, END, List.of());

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
        TestIo.output("total", result.getTotal());
        TestIo.output("recordsSize", result.getRecords().size());
    }

}
