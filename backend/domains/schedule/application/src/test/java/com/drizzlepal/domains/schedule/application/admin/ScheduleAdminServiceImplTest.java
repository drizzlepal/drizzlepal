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
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.schedule.application.authorization.ScheduleAuthorizationPort;
import com.drizzlepal.domains.schedule.application.query.ScheduleQuery;
import com.drizzlepal.domains.schedule.domain.model.aggregate.Schedule;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriority;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatus;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleId;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagCategoryNode;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagInfo;
import com.drizzlepal.domains.schedule.domain.port.TagQueryPort;
import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class ScheduleAdminServiceImplTest {

    private InMemoryScheduleRepository scheduleRepository;

    private ScheduleAdminService service;

    @BeforeEach
    void setUp() {
        scheduleRepository = new InMemoryScheduleRepository();
        Map<String, TagInfo> tagStore = new HashMap<>();
        tagStore.put("tag-1", new TagInfo("tag-1", "工作", List.of("cat-1"), "#ff0000", "工作类标签"));
        TagQueryPort tagQueryPort = new TagQueryPort() {
            @Override
            public List<TagInfo> findByIds(List<String> ids) {
                return ids.stream().map(tagStore::get).filter(Objects::nonNull).toList();
            }

            @Override
            public List<TagCategoryNode> findTagTree() {
                return List.of();
            }
        };
        service = new ScheduleAdminServiceImpl(scheduleRepository, new ScheduleQuery() {
            @Override
            public Schedule findById(ScheduleId id) {
                return scheduleRepository.findById(id).orElse(null);
            }

            @Override
            public PageResult<Schedule> findPage(int page, int size, String keyword, String ownerId,
                    LocalDateTime startTime, LocalDateTime endTime, List<String> tagIds) {
                List<Schedule> filtered = scheduleRepository.store.stream()
                        .filter(it -> keyword == null || keyword.isBlank() || it.getTitle().contains(keyword))
                        .filter(it -> ownerId == null || ownerId.isBlank() || ownerId.equals(it.getOwnerId()))
                        .filter(it -> endTime == null || !it.getStartTime().isAfter(endTime))
                        .filter(it -> startTime == null || !it.getEndTime().isBefore(startTime))
                        .filter(it -> tagIds == null || tagIds.isEmpty()
                                || it.getTagIds().stream().anyMatch(tagIds::contains))
                        .toList();
                return new PageResult<>(filtered, filtered.size(), page, size);
            }
        }, mock(DomainLogger.class), tagQueryPort, new ScheduleAuthorizationPort() {
            @Override
            public void ensureResourceGranted(String userId, String resourceId) {
                if (!"op-granted".equals(userId)) {
                    throw new AccessDeniedException("无权访问资源: " + resourceId);
                }
            }
        });
    }

    @Test
    void page_shouldFilterByOwnerId() {
        scheduleRepository.save(schedule("sch-1", "user-1", "会议"));
        scheduleRepository.save(schedule("sch-2", "user-2", "培训"));

        var result = service.page(new Pageable(1, 10), null, "user-1", null, null, null, "op-granted");

        TestIo.input("ownerId", "user-1");
        TestIo.output("total", result.getTotal());
        assertEquals(1, result.getTotal());
        assertEquals("会议", result.getRecords().get(0).getTitle());
    }

    @Test
    void page_shouldEnrichTags() {
        scheduleRepository.save(schedule("sch-1", "user-1", "会议", List.of("tag-1")));

        var result = service.page(new Pageable(1, 10), null, null, null, null, null, "op-granted");

        TestIo.input("scheduleId", "sch-1");
        TestIo.output("tagName", result.getRecords().get(0).getTags().get(0).getName());
        assertEquals(1, result.getRecords().get(0).getTags().size());
        assertEquals("工作", result.getRecords().get(0).getTags().get(0).getName());
    }

    @Test
    void page_shouldFilterByTagIds() {
        scheduleRepository.save(schedule("sch-1", "user-1", "会议", List.of("tag-1")));
        scheduleRepository.save(schedule("sch-2", "user-1", "培训", List.of("tag-2")));

        var result = service.page(new Pageable(1, 10), null, null, null, null, List.of("tag-1"), "op-granted");

        TestIo.input("tagId", "tag-1");
        TestIo.output("total", result.getTotal());
        assertEquals(1, result.getTotal());
        assertEquals("会议", result.getRecords().get(0).getTitle());
    }

    @Test
    void delete_shouldRemoveSchedule() {
        scheduleRepository.save(schedule("sch-1", "user-1", "会议"));

        service.delete("sch-1", "op-granted");

        TestIo.input("scheduleId", "sch-1");
        TestIo.output("exists", scheduleRepository.findById(new ScheduleId("sch-1")).isPresent());
        assertTrue(scheduleRepository.findById(new ScheduleId("sch-1")).isEmpty());
    }

    @Test
    void page_shouldRejectWithoutResourcePermission() {
        scheduleRepository.save(schedule("sch-1", "user-1", "会议"));

        TestIo.input("operatorId", "op-denied");
        TestIo.input("resourceId", "api.admin.schedules.page");
        assertThrows(AccessDeniedException.class,
                () -> service.page(new Pageable(1, 10), null, null, null, null, null, "op-denied"));
    }

    @Test
    void delete_shouldRejectWithoutResourcePermission() {
        scheduleRepository.save(schedule("sch-1", "user-1", "会议"));

        TestIo.input("operatorId", "op-denied");
        TestIo.input("resourceId", "api.admin.schedules.delete");
        assertThrows(AccessDeniedException.class, () -> service.delete("sch-1", "op-denied"));
    }

    private Schedule schedule(String id, String ownerId, String title) {
        return schedule(id, ownerId, title, List.of());
    }

    private Schedule schedule(String id, String ownerId, String title, List<String> tagIds) {
        return new Schedule(new ScheduleId(id), ownerId, title, null, LocalDateTime.of(2026, 8, 4, 9, 0),
                LocalDateTime.of(2026, 8, 4, 10, 0), false, null, SchedulePriority.MEDIUM, ScheduleStatus.PENDING,
                tagIds);
    }

    private static class InMemoryScheduleRepository implements ScheduleRepository {

        private final List<Schedule> store = new ArrayList<>();

        @Override
        public Schedule save(Schedule schedule) {
            store.removeIf(it -> it.getId().equals(schedule.getId()));
            store.add(schedule);
            return schedule;
        }

        @Override
        public Optional<Schedule> findById(ScheduleId id) {
            return store.stream().filter(it -> it.getId().equals(id)).findFirst();
        }

        @Override
        public List<Schedule> findByOwnerIdAndTimeRange(String ownerId, LocalDateTime startTime, LocalDateTime endTime,
                List<String> tagIds) {
            return List.of();
        }

        @Override
        public void deleteById(ScheduleId id) {
            store.removeIf(it -> it.getId().equals(id));
        }

    }

}
