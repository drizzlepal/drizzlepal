package com.drizzlepal.domains.schedule.application.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.schedule.application.dto.CreateScheduleAppDto;
import com.drizzlepal.domains.schedule.application.dto.ScheduleAppDto;
import com.drizzlepal.domains.schedule.application.dto.UpdateScheduleAppDto;
import com.drizzlepal.domains.schedule.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleNotBelongToUserExceptionDomainException;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleNotFoundExceptionDomainException;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleTagNotFoundExceptionDomainException;
import com.drizzlepal.domains.schedule.domain.model.aggregate.ScheduleDomainAggregate;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriorityDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatusDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleIdDomainValueObj;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.schedule.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepositoryDomainRepository;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ScheduleAppServiceImplTest {

    private static class FakeScheduleRepository implements ScheduleRepositoryDomainRepository {
        private ScheduleDomainAggregate saved;
        private Optional<ScheduleDomainAggregate> found = Optional.empty();

        @Override
        public ScheduleDomainAggregate save(ScheduleDomainAggregate schedule) {
            this.saved = schedule;
            return schedule;
        }

        @Override
        public Optional<ScheduleDomainAggregate> findById(ScheduleIdDomainValueObj id) {
            return found;
        }

        @Override
        public void deleteById(ScheduleIdDomainValueObj id) {
        }

        @Override
        public List<ScheduleDomainAggregate> findByOwnerIdAndTimeRange(String ownerId, LocalDateTime startTime,
                LocalDateTime endTime, List<String> tagIds) {
            return List.of();
        }

        @Override
        public PageResult<ScheduleDomainAggregate> findPage(int page, int size, String keyword, String ownerId,
                LocalDateTime startTime, LocalDateTime endTime, List<String> tagIds) {
            return new PageResult<>(List.of(), 0, 1, 10);
        }

        void setFound(Optional<ScheduleDomainAggregate> found) {
            this.found = found;
        }
    }

    @Test
    void shouldCreateAndFindAndDelete() {
        FakeScheduleRepository repo = new FakeScheduleRepository();
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ScheduleAppServiceImpl service = new ScheduleAppServiceImpl(repo, logger, tagQuery);
        when(tagQuery.findByIds(anyList())).thenReturn(List.of());
        CreateScheduleAppDto cmd = new CreateScheduleAppDto("标题", "描", LocalDateTime.of(2026, 1, 1, 10, 0),
                LocalDateTime.of(2026, 1, 1, 11, 0), false, "地点", SchedulePriorityDomainEnum.HIGH,
                ScheduleStatusDomainEnum.PENDING, null);
        ScheduleAppDto dto = service.create(cmd, "u1");
        TestIo.input("ownerId", "u1");
        TestIo.output("title", dto.getTitle());
        assertEquals("标题", dto.getTitle());
        assertEquals("u1", dto.getOwnerId());
        assertNotNull(repo.saved.getId());
        repo.setFound(Optional.of(repo.saved));
        ScheduleAppDto foundDto = service.findById(repo.saved.getId().getValue(), "u1");
        assertEquals("标题", foundDto.getTitle());
        service.delete(repo.saved.getId().getValue(), "u1");
    }

    @Test
    void shouldThrowWhenNotFoundOrNotOwned() {
        FakeScheduleRepository repo = new FakeScheduleRepository();
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ScheduleAppServiceImpl service = new ScheduleAppServiceImpl(repo, logger, tagQuery);
        repo.setFound(Optional.empty());
        TestIo.input("id", "x-1");
        TestIo.output("exception", ScheduleNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(ScheduleNotFoundExceptionDomainException.class, () -> service.findById("x-1", "u1"));
        ScheduleDomainAggregate owned = new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("s-1"), "owner-1",
                "标题", "描", LocalDateTime.of(2026, 1, 1, 10, 0), LocalDateTime.of(2026, 1, 1, 11, 0), false, "地点",
                SchedulePriorityDomainEnum.MEDIUM, ScheduleStatusDomainEnum.PENDING, List.of());
        repo.setFound(Optional.of(owned));
        TestIo.input("ownerId", "u2");
        TestIo.output("exception", ScheduleNotBelongToUserExceptionDomainException.class.getSimpleName());
        assertThrows(ScheduleNotBelongToUserExceptionDomainException.class, () -> service.findById("s-1", "u2"));
    }

    @Test
    void shouldThrowWhenTagNotFound() {
        FakeScheduleRepository repo = new FakeScheduleRepository();
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ScheduleAppServiceImpl service = new ScheduleAppServiceImpl(repo, logger, tagQuery);
        when(tagQuery.findByIds(anyList())).thenReturn(List.of());
        CreateScheduleAppDto cmd = new CreateScheduleAppDto("标题", "描", LocalDateTime.of(2026, 1, 1, 10, 0),
                LocalDateTime.of(2026, 1, 1, 11, 0), false, "地点", SchedulePriorityDomainEnum.HIGH,
                ScheduleStatusDomainEnum.PENDING, List.of("missing-tag"));
        TestIo.input("tagId", "missing-tag");
        TestIo.output("exception", ScheduleTagNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(ScheduleTagNotFoundExceptionDomainException.class,
                () -> service.create(cmd, "u1"));
    }

    @Test
    void shouldUpdateAndFindRangeAndTagTree() {
        FakeScheduleRepository repo = new FakeScheduleRepository();
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ScheduleAppServiceImpl service = new ScheduleAppServiceImpl(repo, logger, tagQuery);
        when(tagQuery.findByIds(anyList())).thenReturn(List.of());
        when(tagQuery.findTagTree()).thenReturn(List.of());
        ScheduleDomainAggregate owned = new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("s-1"), "u1",
                "标题", "描", LocalDateTime.of(2026, 1, 1, 10, 0), LocalDateTime.of(2026, 1, 1, 11, 0), false, "地点",
                SchedulePriorityDomainEnum.MEDIUM, ScheduleStatusDomainEnum.PENDING, List.of());
        repo.setFound(Optional.of(owned));
        UpdateScheduleAppDto cmd = new UpdateScheduleAppDto("s-1", "新标题", "新描",
                LocalDateTime.of(2026, 1, 1, 10, 0), LocalDateTime.of(2026, 1, 1, 11, 0), true, "新地点",
                SchedulePriorityDomainEnum.LOW, ScheduleStatusDomainEnum.PENDING, List.of());
        ScheduleAppDto dto = service.update(cmd, "u1");
        TestIo.input("title", "新标题");
        TestIo.output("allDay", dto.isAllDay());
        assertEquals("新标题", dto.getTitle());
        assertTrue(dto.isAllDay());
        assertEquals(0, service.findRange("u1", LocalDateTime.of(2026, 1, 1, 0, 0),
                LocalDateTime.of(2026, 1, 2, 0, 0), null).size());
        assertEquals(0, service.getTagTree().size());
    }

}
