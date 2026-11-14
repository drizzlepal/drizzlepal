package com.drizzlepal.domains.schedule.domain.model.aggregate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;
import com.drizzlepal.domains.schedule.domain.exception.InvalidScheduleTimeRangeExceptionDomainException;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriorityDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatusDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleIdDomainValueObj;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ScheduleDomainAggregateTest implements DomainAggregate {

    private static final LocalDateTime START = LocalDateTime.of(2026, 11, 12, 9, 0);
    private static final LocalDateTime END = LocalDateTime.of(2026, 11, 12, 10, 0);

    private ScheduleDomainAggregate newSchedule() {
        return new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("sch-1"), "user-1", "周会", "每周例会", START, END,
                false, "会议室A", SchedulePriorityDomainEnum.HIGH, ScheduleStatusDomainEnum.IN_PROGRESS,
                Arrays.asList("tag-1", "tag-2", "tag-1"));
    }

    @Test
    void shouldConstructWithTagsAndExposeGetters() {
        TestIo.input("id", "sch-1");
        ScheduleDomainAggregate schedule = newSchedule();
        TestIo.output("title", schedule.getTitle());
        assertEquals("sch-1", schedule.getId().getValue());
        assertEquals("user-1", schedule.getOwnerId());
        assertEquals("周会", schedule.getTitle());
        assertEquals("每周例会", schedule.getDescription());
        assertEquals(START, schedule.getStartTime());
        assertEquals(END, schedule.getEndTime());
        assertFalse(schedule.isAllDay());
        assertEquals("会议室A", schedule.getLocation());
        assertEquals(SchedulePriorityDomainEnum.HIGH, schedule.getPriority());
        assertEquals(ScheduleStatusDomainEnum.IN_PROGRESS, schedule.getStatus());
        assertEquals(List.of("tag-1", "tag-2"), schedule.getTagIds());
    }

    @Test
    void shouldDefaultTagIdsToEmptyWhenConstructedWithoutTags() {
        TestIo.input("tagIds", (Object) null);
        ScheduleDomainAggregate schedule = new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("sch-2"), "user-1",
                "周会", null, START, END, true, null, null, null);
        TestIo.output("tagIdsSize", schedule.getTagIds().size());
        assertTrue(schedule.getTagIds().isEmpty());
        assertTrue(schedule.isAllDay());
        assertNull(schedule.getDescription());
        assertNull(schedule.getLocation());
        assertEquals(SchedulePriorityDomainEnum.MEDIUM, schedule.getPriority());
        assertEquals(ScheduleStatusDomainEnum.PENDING, schedule.getStatus());
    }

    @Test
    void shouldThrowWhenTitleIsBlank() {
        TestIo.input("title", "   ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("sch-3"), "user-1", "   ", null, START,
                        END, false, null, null, null));
    }

    @Test
    void shouldThrowWhenTitleIsNull() {
        TestIo.input("title", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("sch-4"), "user-1", null, null, START,
                        END, false, null, null, null));
    }

    @Test
    void shouldThrowWhenOwnerIdIsBlank() {
        TestIo.input("ownerId", "  ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("sch-5"), "  ", "周会", null, START, END,
                        false, null, null, null));
    }

    @Test
    void shouldThrowWhenStartTimeIsNull() {
        TestIo.input("startTime", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("sch-6"), "user-1", "周会", null, null,
                        END, false, null, null, null));
    }

    @Test
    void shouldThrowWhenEndTimeIsNull() {
        TestIo.input("endTime", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("sch-7"), "user-1", "周会", null, START,
                        null, false, null, null, null));
    }

    @Test
    void shouldThrowWhenEndTimeIsBeforeStartTime() {
        TestIo.input("startTime", START.toString());
        TestIo.input("endTime", START.minusHours(1).toString());
        TestIo.output("exceptionClass", InvalidScheduleTimeRangeExceptionDomainException.class.getSimpleName());
        InvalidScheduleTimeRangeExceptionDomainException exception = assertThrows(
                InvalidScheduleTimeRangeExceptionDomainException.class,
                () -> new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("sch-8"), "user-1", "周会", null, START,
                        START.minusHours(1), false, null, null, null));
        assertEquals("日程结束时间不能早于开始时间", exception.getMessage());
    }

    @Test
    void shouldAllowEndTimeEqualToStartTime() {
        TestIo.input("endTime", START.toString());
        ScheduleDomainAggregate schedule = new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("sch-9"), "user-1",
                "周会", null, START, START, false, null, null, null);
        TestIo.output("endTime", schedule.getEndTime().toString());
        assertEquals(START, schedule.getEndTime());
    }

    @Test
    void shouldFilterNullAndDuplicateTagIds() {
        List<String> raw = new ArrayList<>();
        raw.add("tag-1");
        raw.add(null);
        raw.add("tag-1");
        raw.add("tag-2");
        TestIo.input("tagIds", "tag-1,null,tag-1,tag-2");
        ScheduleDomainAggregate schedule = new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("sch-10"),
                "user-1", "周会", null, START, END, false, null, null, null, raw);
        TestIo.output("tagIds", schedule.getTagIds().toString());
        assertEquals(List.of("tag-1", "tag-2"), schedule.getTagIds());
    }

    @Test
    void shouldUpdateMutableFieldsViaSetters() {
        TestIo.input("title", "评审会");
        ScheduleDomainAggregate schedule = newSchedule();
        schedule.setTitle("评审会");
        schedule.setDescription("评审描述");
        schedule.setAllDay(true);
        schedule.setLocation("线上");
        schedule.setPriority(null);
        schedule.setStatus(null);
        schedule.setTagIds(Arrays.asList("tag-9", "tag-9", null));
        TestIo.output("title", schedule.getTitle());
        assertEquals("评审会", schedule.getTitle());
        assertEquals("评审描述", schedule.getDescription());
        assertTrue(schedule.isAllDay());
        assertEquals("线上", schedule.getLocation());
        assertEquals(SchedulePriorityDomainEnum.MEDIUM, schedule.getPriority());
        assertEquals(ScheduleStatusDomainEnum.PENDING, schedule.getStatus());
        assertEquals(List.of("tag-9"), schedule.getTagIds());
    }

    @Test
    void shouldThrowWhenSettingBlankTitle() {
        TestIo.input("title", (Object) null);
        ScheduleDomainAggregate schedule = newSchedule();
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> schedule.setTitle(null));
        assertThrows(IllegalArgumentException.class, () -> schedule.setTitle(" "));
    }

    @Test
    void shouldValidateTimeRangeWhenSettingStartTime() {
        TestIo.input("startTime", END.plusHours(1).toString());
        ScheduleDomainAggregate schedule = newSchedule();
        TestIo.output("exceptionClass", InvalidScheduleTimeRangeExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidScheduleTimeRangeExceptionDomainException.class, () -> schedule.setStartTime(END.plusHours(1)));
    }

    @Test
    void shouldAcceptValidNewStartTime() {
        TestIo.input("startTime", START.minusHours(2).toString());
        ScheduleDomainAggregate schedule = newSchedule();
        schedule.setStartTime(START.minusHours(2));
        TestIo.output("startTime", schedule.getStartTime().toString());
        assertEquals(START.minusHours(2), schedule.getStartTime());
    }

    @Test
    void shouldThrowWhenSettingNullStartTime() {
        TestIo.input("startTime", (Object) null);
        ScheduleDomainAggregate schedule = newSchedule();
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> schedule.setStartTime(null));
    }

    @Test
    void shouldValidateTimeRangeWhenSettingEndTime() {
        TestIo.input("endTime", START.minusMinutes(30).toString());
        ScheduleDomainAggregate schedule = newSchedule();
        TestIo.output("exceptionClass", InvalidScheduleTimeRangeExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidScheduleTimeRangeExceptionDomainException.class,
                () -> schedule.setEndTime(START.minusMinutes(30)));
    }

    @Test
    void shouldAcceptValidNewEndTime() {
        TestIo.input("endTime", END.plusHours(3).toString());
        ScheduleDomainAggregate schedule = newSchedule();
        schedule.setEndTime(END.plusHours(3));
        TestIo.output("endTime", schedule.getEndTime().toString());
        assertEquals(END.plusHours(3), schedule.getEndTime());
    }

    @Test
    void shouldThrowWhenSettingNullEndTime() {
        TestIo.input("endTime", (Object) null);
        ScheduleDomainAggregate schedule = newSchedule();
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> schedule.setEndTime(null));
    }

    @Test
    void shouldNormalizeNullTagIdsOnSetter() {
        TestIo.input("tagIds", (Object) null);
        ScheduleDomainAggregate schedule = newSchedule();
        schedule.setTagIds(null);
        TestIo.output("tagIdsSize", schedule.getTagIds().size());
        assertTrue(schedule.getTagIds().isEmpty());
    }

}
