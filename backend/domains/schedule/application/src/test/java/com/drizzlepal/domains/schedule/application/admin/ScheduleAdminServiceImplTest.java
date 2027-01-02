package com.drizzlepal.domains.schedule.application.admin;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.schedule.application.service.ScheduleAdminAppService;
import com.drizzlepal.domains.schedule.application.service.ScheduleAdminAppServiceImpl;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleNotBelongToUserExceptionDomainException;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleNotFoundExceptionDomainException;
import com.drizzlepal.domains.schedule.domain.model.aggregate.ScheduleDomainAggregate;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriorityDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatusDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleIdDomainValueObj;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.schedule.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepositoryDomainRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class ScheduleAdminServiceImplTest {

    private InMemoryScheduleRepository scheduleRepository;

    private ScheduleAdminAppService service;

    @BeforeEach
    void setUp() {
        scheduleRepository = new InMemoryScheduleRepository();
        Map<String, TagInfoDomainValueObj> tagStore = new HashMap<>();
        tagStore.put("tag-1", new TagInfoDomainValueObj("tag-1", "工作", List.of("cat-1"), "#ff0000", "工作类标签"));
        TagQueryPortDomainPort tagQueryPort = new TagQueryPortDomainPort() {
            @Override
            public List<TagInfoDomainValueObj> findByIds(List<String> ids) {
                return ids.stream().map(tagStore::get).filter(Objects::nonNull).toList();
            }

            @Override
            public List<TagCategoryNodeDomainValueObj> findTagTree() {
                return List.of();
            }
        };
        service = new ScheduleAdminAppServiceImpl(scheduleRepository, mock(DomainLogger.class), tagQueryPort);
    }

    @Test
    void page_shouldForceCurrentOperatorAsOwner() {
        scheduleRepository.save(schedule("sch-1", "user-1", "会议"));
        scheduleRepository.save(schedule("sch-2", "user-2", "培训"));

        var result = service.page(new Pageable(1, 10), null, "user-2", null, null, null, "user-1");

        TestIo.input("ownerId", "user-2");
        TestIo.output("total", result.getTotal());
        assertEquals(1, result.getTotal());
        assertEquals("会议", result.getRecords().get(0).getTitle());
    }

    @Test
    void page_shouldEnrichTags() {
        scheduleRepository.save(schedule("sch-1", "user-1", "会议", List.of("tag-1")));

        var result = service.page(new Pageable(1, 10), null, null, null, null, null, "user-1");

        TestIo.input("scheduleId", "sch-1");
        TestIo.output("tagName", result.getRecords().get(0).getTags().get(0).getName());
        assertEquals(1, result.getRecords().get(0).getTags().size());
        assertEquals("工作", result.getRecords().get(0).getTags().get(0).getName());
    }

    @Test
    void page_shouldFilterByTagIds() {
        scheduleRepository.save(schedule("sch-1", "user-1", "会议", List.of("tag-1")));
        scheduleRepository.save(schedule("sch-2", "user-1", "培训", List.of("tag-2")));

        var result = service.page(new Pageable(1, 10), null, null, null, null, List.of("tag-1"), "user-1");

        TestIo.input("tagId", "tag-1");
        TestIo.output("total", result.getTotal());
        assertEquals(1, result.getTotal());
        assertEquals("会议", result.getRecords().get(0).getTitle());
    }

    @Test
    void delete_shouldRemoveSchedule() {
        scheduleRepository.save(schedule("sch-1", "user-1", "会议"));

        service.delete("sch-1", "user-1");

        TestIo.input("scheduleId", "sch-1");
        TestIo.output("exists", scheduleRepository.findById(new ScheduleIdDomainValueObj("sch-1")).isPresent());
        assertTrue(scheduleRepository.findById(new ScheduleIdDomainValueObj("sch-1")).isEmpty());
    }

    @Test
    void delete_shouldThrowWhenNotOwner() {
        scheduleRepository.save(schedule("sch-1", "user-2", "会议"));

        TestIo.input("scheduleId", "sch-1");
        TestIo.output("exception", ScheduleNotBelongToUserExceptionDomainException.class.getSimpleName());
        assertThrows(ScheduleNotBelongToUserExceptionDomainException.class, () -> service.delete("sch-1", "user-1"));
        assertTrue(scheduleRepository.findById(new ScheduleIdDomainValueObj("sch-1")).isPresent());
    }

    @Test
    void delete_shouldThrowWhenNotFound() {
        TestIo.input("scheduleId", "missing");
        TestIo.output("exception", ScheduleNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(ScheduleNotFoundExceptionDomainException.class, () -> service.delete("missing", "user-1"));
    }

    @Test
    void findById_shouldReturnWhenOwner() {
        scheduleRepository.save(schedule("sch-1", "user-1", "会议"));

        TestIo.input("scheduleId", "sch-1");
        TestIo.output("title", service.findById("sch-1", "user-1").getTitle());
        assertEquals("会议", service.findById("sch-1", "user-1").getTitle());
    }

    @Test
    void findById_shouldThrowWhenNotOwner() {
        scheduleRepository.save(schedule("sch-1", "user-2", "会议"));

        TestIo.input("scheduleId", "sch-1");
        TestIo.output("exception", ScheduleNotBelongToUserExceptionDomainException.class.getSimpleName());
        assertThrows(ScheduleNotBelongToUserExceptionDomainException.class, () -> service.findById("sch-1", "user-1"));
    }

    private ScheduleDomainAggregate schedule(String id, String ownerId, String title) {
        return schedule(id, ownerId, title, List.of());
    }

    private ScheduleDomainAggregate schedule(String id, String ownerId, String title, List<String> tagIds) {
        return new ScheduleDomainAggregate(new ScheduleIdDomainValueObj(id), ownerId, title, null,
                LocalDateTime.of(2026, 8, 4, 9, 0), LocalDateTime.of(2026, 8, 4, 10, 0), false, null,
                SchedulePriorityDomainEnum.MEDIUM, ScheduleStatusDomainEnum.PENDING, tagIds);
    }

    private static class InMemoryScheduleRepository implements ScheduleRepositoryDomainRepository {

        private final List<ScheduleDomainAggregate> store = new ArrayList<>();

        @Override
        public ScheduleDomainAggregate save(ScheduleDomainAggregate schedule) {
            store.removeIf(it -> it.getId().equals(schedule.getId()));
            store.add(schedule);
            return schedule;
        }

        @Override
        public Optional<ScheduleDomainAggregate> findById(ScheduleIdDomainValueObj id) {
            return store.stream().filter(it -> it.getId().equals(id)).findFirst();
        }

        @Override
        public List<ScheduleDomainAggregate> findByOwnerIdAndTimeRange(String ownerId, LocalDateTime startTime,
                LocalDateTime endTime, List<String> tagIds) {
            return List.of();
        }

        @Override
        public void deleteById(ScheduleIdDomainValueObj id) {
            store.removeIf(it -> it.getId().equals(id));
        }

        @Override
        public PageResult<ScheduleDomainAggregate> findPage(int page, int size, String keyword, String ownerId,
                LocalDateTime startTime, LocalDateTime endTime, List<String> tagIds) {
            List<ScheduleDomainAggregate> filtered = store.stream()
                    .filter(it -> keyword == null || it.getTitle().contains(keyword))
                    .filter(it -> ownerId == null || it.getOwnerId().equals(ownerId))
                    .filter(it -> startTime == null || !it.getStartTime().isBefore(startTime))
                    .filter(it -> endTime == null || !it.getEndTime().isAfter(endTime)).filter(it -> tagIds == null
                            || tagIds.isEmpty() || it.getTagIds().stream().anyMatch(tagIds::contains))
                    .toList();
            int from = Math.min((page - 1) * size, filtered.size());
            int to = Math.min(from + size, filtered.size());
            return new PageResult<>(filtered.subList(from, to), filtered.size(), page, size);
        }

    }

}
