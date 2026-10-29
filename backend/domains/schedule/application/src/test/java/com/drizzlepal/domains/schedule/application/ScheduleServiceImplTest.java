package com.drizzlepal.domains.schedule.application;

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
import com.drizzlepal.domains.schedule.application.dto.CreateScheduleAppDto;
import com.drizzlepal.domains.schedule.application.dto.UpdateScheduleAppDto;
import com.drizzlepal.domains.schedule.application.service.ScheduleAppService;
import com.drizzlepal.domains.schedule.application.service.ScheduleAppServiceImpl;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleNotBelongToUserException;
import com.drizzlepal.domains.schedule.domain.exception.ScheduleTagNotFoundException;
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

class ScheduleServiceImplTest {

    private InMemoryScheduleRepository scheduleRepository;

    private TagQueryPort tagQueryPort;

    private ScheduleAppService service;

    @BeforeEach
    void setUp() {
        scheduleRepository = new InMemoryScheduleRepository();
        Map<String, TagInfo> tagStore = new HashMap<>();
        tagStore.put("tag-1", new TagInfo("tag-1", "工作", List.of("cat-1"), "#ff0000", "工作类标签"));
        tagStore.put("tag-2", new TagInfo("tag-2", "生活", List.of("cat-1"), "#00ff00", "生活类标签"));
        tagQueryPort = new TagQueryPort() {
            @Override
            public List<TagInfo> findByIds(List<String> ids) {
                return ids.stream().map(tagStore::get).filter(Objects::nonNull).toList();
            }

            @Override
            public List<TagCategoryNode> findTagTree() {
                return List.of(
                        new TagCategoryNode("cat-1", "生活类别", null, 1, null, List.of(), List.of(tagStore.get("tag-1"))));
            }
        };
        service = new ScheduleAppServiceImpl(scheduleRepository, mock(DomainLogger.class), tagQueryPort);
    }

    @Test
    void create_shouldCreateSchedule() {
        LocalDateTime startTime = LocalDateTime.of(2026, 8, 4, 9, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 8, 4, 10, 0);

        var result = service.create(new CreateScheduleAppDto("评审会议", "讨论排期", startTime, endTime, false, "会议室 A",
                SchedulePriority.HIGH, ScheduleStatus.PENDING, List.of("tag-1", "tag-2")), "user-1");

        TestIo.input("ownerId", "user-1");
        TestIo.output("title", result.getTitle());
        TestIo.output("tagCount", result.getTags().size());
        assertEquals("user-1", result.getOwnerId());
        assertEquals("评审会议", result.getTitle());
        assertEquals(2, result.getTags().size());
        assertEquals("工作", result.getTags().get(0).getName());
    }

    @Test
    void create_shouldRejectMissingTag() {
        LocalDateTime startTime = LocalDateTime.of(2026, 8, 4, 9, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 8, 4, 10, 0);

        TestIo.input("tagId", "missing-tag");
        TestIo.output("exception", ScheduleTagNotFoundException.class.getSimpleName());
        assertThrows(ScheduleTagNotFoundException.class,
                () -> service.create(new CreateScheduleAppDto("评审会议", null, startTime, endTime, false, null,
                        SchedulePriority.MEDIUM, ScheduleStatus.PENDING, List.of("missing-tag")), "user-1"));
    }

    @Test
    void update_shouldModifyOwnedSchedule() {
        scheduleRepository.save(schedule("sch-1", "user-1", "旧标题", 9, 10));

        var result = service.update(new UpdateScheduleAppDto("sch-1", "新标题", "更新描述",
                LocalDateTime.of(2026, 8, 4, 10, 0), LocalDateTime.of(2026, 8, 4, 11, 0), false, "线上",
                SchedulePriority.MEDIUM, ScheduleStatus.IN_PROGRESS, List.of("tag-1")), "user-1");

        TestIo.input("scheduleId", "sch-1");
        TestIo.output("title", result.getTitle());
        TestIo.output("tagCount", result.getTags().size());
        assertEquals("新标题", result.getTitle());
        assertEquals("IN_PROGRESS", result.getStatus());
        assertEquals(1, result.getTags().size());
    }

    @Test
    void findRange_shouldReturnOnlyOwnerSchedules() {
        scheduleRepository.save(schedule("sch-1", "user-1", "我的日程", 9, 10));
        scheduleRepository.save(schedule("sch-2", "user-2", "别人的日程", 9, 10));

        var result = service.findRange("user-1", LocalDateTime.of(2026, 8, 4, 8, 0),
                LocalDateTime.of(2026, 8, 4, 12, 0), null);

        TestIo.input("ownerId", "user-1");
        TestIo.output("count", result.size());
        assertEquals(1, result.size());
        assertEquals("我的日程", result.get(0).getTitle());
    }

    @Test
    void findRange_shouldFilterByTagIds() {
        scheduleRepository.save(schedule("sch-1", "user-1", "评审会议", 9, 10, List.of("tag-1")));
        scheduleRepository.save(schedule("sch-2", "user-1", "培训", 9, 10, List.of("tag-2")));

        var result = service.findRange("user-1", null, null, List.of("tag-1"));

        TestIo.input("tagId", "tag-1");
        TestIo.output("count", result.size());
        assertEquals(1, result.size());
        assertEquals("评审会议", result.get(0).getTitle());
    }

    @Test
    void delete_shouldRejectOtherOwner() {
        scheduleRepository.save(schedule("sch-1", "user-1", "我的日程", 9, 10));

        TestIo.input("scheduleId", "sch-1");
        TestIo.input("ownerId", "user-2");
        TestIo.output("exception", ScheduleNotBelongToUserException.class.getSimpleName());
        assertThrows(ScheduleNotBelongToUserException.class, () -> service.delete("sch-1", "user-2"));
    }

    @Test
    void getTagTree_shouldReturnTreeWithTags() {
        var tree = service.getTagTree();

        TestIo.input("port", "stub");
        TestIo.output("rootCount", tree.size());
        TestIo.output("tagName", tree.get(0).getTags().get(0).getName());
        assertEquals(1, tree.size());
        assertEquals("cat-1", tree.get(0).getId());
        assertEquals("工作", tree.get(0).getTags().get(0).getName());
    }

    private Schedule schedule(String id, String ownerId, String title, int startHour, int endHour) {
        return schedule(id, ownerId, title, startHour, endHour, List.of());
    }

    private Schedule schedule(String id, String ownerId, String title, int startHour, int endHour,
            List<String> tagIds) {
        return new Schedule(new ScheduleId(id), ownerId, title, null, LocalDateTime.of(2026, 8, 4, startHour, 0),
                LocalDateTime.of(2026, 8, 4, endHour, 0), false, null, SchedulePriority.MEDIUM, ScheduleStatus.PENDING,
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
            return store.stream().filter(it -> it.getOwnerId().equals(ownerId))
                    .filter(it -> endTime == null || !it.getStartTime().isAfter(endTime))
                    .filter(it -> startTime == null || !it.getEndTime().isBefore(startTime)).filter(it -> tagIds == null
                            || tagIds.isEmpty() || it.getTagIds().stream().anyMatch(tagIds::contains))
                    .toList();
        }

        @Override
        public void deleteById(ScheduleId id) {
            store.removeIf(it -> it.getId().equals(id));
        }

        @Override
        public PageResult<Schedule> findPage(int page, int size, String keyword, String ownerId,
                LocalDateTime startTime, LocalDateTime endTime, List<String> tagIds) {
            // TODO Auto-generated method stub
            throw new UnsupportedOperationException("Unimplemented method 'findPage'");
        }

    }

}
