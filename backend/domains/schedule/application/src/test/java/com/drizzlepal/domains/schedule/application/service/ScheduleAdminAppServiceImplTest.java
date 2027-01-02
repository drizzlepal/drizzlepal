package com.drizzlepal.domains.schedule.application.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.schedule.application.dto.ScheduleAppDto;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleNotBelongToUserExceptionDomainException;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleNotFoundExceptionDomainException;
import com.drizzlepal.domains.schedule.domain.model.aggregate.ScheduleDomainAggregate;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriorityDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatusDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleIdDomainValueObj;
import com.drizzlepal.domains.schedule.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepositoryDomainRepository;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ScheduleAdminAppServiceImplTest {

    private static class FakeScheduleRepository implements ScheduleRepositoryDomainRepository {
        private Optional<ScheduleDomainAggregate> found = Optional.empty();
        private int deleteCount;
        private String lastPageOwnerId;

        @Override
        public ScheduleDomainAggregate save(ScheduleDomainAggregate schedule) {
            return schedule;
        }

        @Override
        public Optional<ScheduleDomainAggregate> findById(ScheduleIdDomainValueObj id) {
            return found;
        }

        @Override
        public void deleteById(ScheduleIdDomainValueObj id) {
            deleteCount++;
        }

        @Override
        public List<ScheduleDomainAggregate> findByOwnerIdAndTimeRange(String ownerId, LocalDateTime startTime,
                LocalDateTime endTime, List<String> tagIds) {
            return List.of();
        }

        @Override
        public PageResult<ScheduleDomainAggregate> findPage(int page, int size, String keyword, String ownerId,
                LocalDateTime startTime, LocalDateTime endTime, List<String> tagIds) {
            lastPageOwnerId = ownerId;
            return new PageResult<>(List.of(), 0, 1, 10);
        }

        void setFound(Optional<ScheduleDomainAggregate> found) {
            this.found = found;
        }
    }

    @Test
    void shouldFindByIdAndPageAndDelete() {
        FakeScheduleRepository repo = new FakeScheduleRepository();
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ScheduleAdminAppServiceImpl service = new ScheduleAdminAppServiceImpl(repo, logger, tagQuery);
        ScheduleDomainAggregate schedule = new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("s-1"), "u1",
                "标题", "描", LocalDateTime.of(2026, 1, 1, 10, 0), LocalDateTime.of(2026, 1, 1, 11, 0), false, "地点",
                SchedulePriorityDomainEnum.MEDIUM, ScheduleStatusDomainEnum.PENDING, List.of());
        repo.setFound(Optional.of(schedule));
        TestIo.input("id", "s-1");
        TestIo.output("title", service.findById("s-1", "u1").getTitle());
        assertEquals("标题", service.findById("s-1", "u1").getTitle());
        assertEquals(0, service.page(mock(Pageable.class), "k", "u2", LocalDateTime.of(2026, 1, 1, 0, 0),
                LocalDateTime.of(2026, 1, 2, 0, 0), null, "u1").getTotal());
        assertEquals("u1", repo.lastPageOwnerId);
        service.delete("s-1", "u1");
        assertEquals(1, repo.deleteCount);
    }

    @Test
    void shouldThrowWhenNotFound() {
        FakeScheduleRepository repo = new FakeScheduleRepository();
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ScheduleAdminAppServiceImpl service = new ScheduleAdminAppServiceImpl(repo, logger, tagQuery);
        repo.setFound(Optional.empty());
        TestIo.input("id", "x-1");
        TestIo.output("exception", ScheduleNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(ScheduleNotFoundExceptionDomainException.class, () -> service.findById("x-1", "u1"));
        assertThrows(ScheduleNotFoundExceptionDomainException.class, () -> service.delete("x-1", "u1"));
    }

    @Test
    void shouldThrowWhenNotOwner() {
        FakeScheduleRepository repo = new FakeScheduleRepository();
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ScheduleAdminAppServiceImpl service = new ScheduleAdminAppServiceImpl(repo, logger, tagQuery);
        ScheduleDomainAggregate schedule = new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("s-1"), "u2",
                "标题", "描", LocalDateTime.of(2026, 1, 1, 10, 0), LocalDateTime.of(2026, 1, 1, 11, 0), false, "地点",
                SchedulePriorityDomainEnum.MEDIUM, ScheduleStatusDomainEnum.PENDING, List.of());
        repo.setFound(Optional.of(schedule));
        TestIo.input("id", "s-1");
        TestIo.output("exception", ScheduleNotBelongToUserExceptionDomainException.class.getSimpleName());
        assertThrows(ScheduleNotBelongToUserExceptionDomainException.class, () -> service.findById("s-1", "u1"));
        assertThrows(ScheduleNotBelongToUserExceptionDomainException.class, () -> service.delete("s-1", "u1"));
        assertEquals(0, repo.deleteCount);
    }

    @Test
    void shouldReturnScheduleForOwner() {
        FakeScheduleRepository repo = new FakeScheduleRepository();
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ScheduleAdminAppServiceImpl service = new ScheduleAdminAppServiceImpl(repo, logger, tagQuery);
        ScheduleDomainAggregate schedule = new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("s-1"), "u1",
                "标题", "描", LocalDateTime.of(2026, 1, 1, 10, 0), LocalDateTime.of(2026, 1, 1, 11, 0), false, "地点",
                SchedulePriorityDomainEnum.MEDIUM, ScheduleStatusDomainEnum.PENDING, List.of());
        repo.setFound(Optional.of(schedule));
        ScheduleAppDto result = service.findById("s-1", "u1");
        TestIo.output("id", result.getId());
        assertEquals("s-1", result.getId());
    }

}
