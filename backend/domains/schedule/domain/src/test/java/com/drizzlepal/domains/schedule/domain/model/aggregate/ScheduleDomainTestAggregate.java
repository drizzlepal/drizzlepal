package com.drizzlepal.domains.schedule.domain.model.aggregate;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;
import com.drizzlepal.domains.schedule.domain.exception.InvalidScheduleTimeRangeExceptionDomainException;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriorityDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatusDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.valueobject.ScheduleIdDomainValueObj;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleDomainTestAggregate implements DomainAggregate {

    private static final LocalDateTime START = LocalDateTime.of(2026, 1, 1, 10, 0);
    private static final LocalDateTime END = LocalDateTime.of(2026, 1, 1, 11, 0);

    @Test
    void shouldApplyDefaultsWhenPriorityAndStatusAreNull() {
        ScheduleDomainAggregate schedule = new ScheduleDomainAggregate(
                new ScheduleIdDomainValueObj("s-1"), "user-1", "标题", "描述", START, END, false, "地点",
                null, null);
        TestIo.input("id", "s-1");
        TestIo.output("priority", schedule.getPriority().name());
        TestIo.output("status", schedule.getStatus().name());
        assertEquals("user-1", schedule.getOwnerId());
        assertEquals("标题", schedule.getTitle());
        assertEquals("描述", schedule.getDescription());
        assertEquals(START, schedule.getStartTime());
        assertEquals(END, schedule.getEndTime());
        assertFalse(schedule.isAllDay());
        assertEquals("地点", schedule.getLocation());
        assertEquals(SchedulePriorityDomainEnum.MEDIUM, schedule.getPriority());
        assertEquals(ScheduleStatusDomainEnum.PENDING, schedule.getStatus());
        assertTrue(schedule.getTagIds().isEmpty());
    }

    @Test
    void shouldAcceptTagIdsAndNormalizeNullsAndDuplicates() {
        ScheduleDomainAggregate schedule = new ScheduleDomainAggregate(
                new ScheduleIdDomainValueObj("s-1"), "user-1", "标题", "描述", START, END, false, "地点",
                SchedulePriorityDomainEnum.HIGH, ScheduleStatusDomainEnum.COMPLETED,
                List.of("t1", "t1", "t2"));
        TestIo.input("tagIds", 3);
        TestIo.output("normalized", schedule.getTagIds());
        assertEquals(List.of("t1", "t2"), schedule.getTagIds());
    }

    @Test
    void shouldRejectBlankOwnerIdAndTitle() {
        TestIo.input("ownerId", "   ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("s-1"), "   ", "标题", "描述", START, END,
                        false, "地点", null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("s-1"), "user-1", "   ", "描述", START, END,
                        false, "地点", null, null));
    }

    @Test
    void shouldRejectNullStartAndEndTime() {
        TestIo.input("startTime", (Object) null);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("s-1"), "user-1", "标题", "描述", null, END,
                        false, "地点", null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("s-1"), "user-1", "标题", "描述", START, null,
                        false, "地点", null, null));
    }

    @Test
    void shouldRejectEndTimeBeforeStartTime() {
        TestIo.input("startTime", START);
        TestIo.input("endTime", LocalDateTime.of(2026, 1, 1, 9, 0));
        TestIo.output("exception",
                InvalidScheduleTimeRangeExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidScheduleTimeRangeExceptionDomainException.class,
                () -> new ScheduleDomainAggregate(new ScheduleIdDomainValueObj("s-1"), "user-1", "标题", "描述", START,
                        LocalDateTime.of(2026, 1, 1, 9, 0), false, "地点", null, null));
    }

    @Test
    void shouldRejectStartTimeChangeThatBreaksRange() {
        ScheduleDomainAggregate schedule = new ScheduleDomainAggregate(
                new ScheduleIdDomainValueObj("s-1"), "user-1", "标题", "描述", START, END, false, "地点", null, null);
        TestIo.input("startTime", END.plusHours(1));
        TestIo.output("exception",
                InvalidScheduleTimeRangeExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidScheduleTimeRangeExceptionDomainException.class,
                () -> schedule.setStartTime(END.plusHours(1)));
        assertEquals(START, schedule.getStartTime());
    }

    @Test
    void shouldRejectEndTimeChangeThatBreaksRange() {
        ScheduleDomainAggregate schedule = new ScheduleDomainAggregate(
                new ScheduleIdDomainValueObj("s-1"), "user-1", "标题", "描述", START, END, false, "地点", null, null);
        TestIo.input("endTime", START.minusHours(1));
        TestIo.output("exception",
                InvalidScheduleTimeRangeExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidScheduleTimeRangeExceptionDomainException.class,
                () -> schedule.setEndTime(START.minusHours(1)));
        assertEquals(END, schedule.getEndTime());
    }

    @Test
    void shouldNormalizePriorityAndStatusOnSetter() {
        ScheduleDomainAggregate schedule = new ScheduleDomainAggregate(
                new ScheduleIdDomainValueObj("s-1"), "user-1", "标题", "描述", START, END, false, "地点", null, null);
        schedule.setPriority(null);
        schedule.setStatus(null);
        TestIo.output("priority", schedule.getPriority().name());
        TestIo.output("status", schedule.getStatus().name());
        assertEquals(SchedulePriorityDomainEnum.MEDIUM, schedule.getPriority());
        assertEquals(ScheduleStatusDomainEnum.PENDING, schedule.getStatus());
    }

    @Test
    void shouldSetTagIdsAndNormalize() {
        ScheduleDomainAggregate schedule = new ScheduleDomainAggregate(
                new ScheduleIdDomainValueObj("s-1"), "user-1", "标题", "描述", START, END, false, "地点", null, null);
        schedule.setTagIds(null);
        assertTrue(schedule.getTagIds().isEmpty());
        schedule.setTagIds(List.of("a", "a", "b"));
        TestIo.input("tagIds", 3);
        TestIo.output("normalized", schedule.getTagIds());
        assertEquals(List.of("a", "b"), schedule.getTagIds());
    }

    @Test
    void shouldUpdateMutableFields() {
        ScheduleDomainAggregate schedule = new ScheduleDomainAggregate(
                new ScheduleIdDomainValueObj("s-1"), "user-1", "标题", "描述", START, END, false, "地点", null, null);
        schedule.setTitle("新标题");
        schedule.setDescription("新描述");
        schedule.setAllDay(true);
        schedule.setLocation("新地点");
        schedule.setPriority(SchedulePriorityDomainEnum.LOW);
        schedule.setStatus(ScheduleStatusDomainEnum.CANCELLED);
        TestIo.input("title", "新标题");
        TestIo.output("allDay", schedule.isAllDay());
        TestIo.output("status", schedule.getStatus().name());
        assertEquals("新标题", schedule.getTitle());
        assertEquals("新描述", schedule.getDescription());
        assertTrue(schedule.isAllDay());
        assertEquals("新地点", schedule.getLocation());
        assertEquals(SchedulePriorityDomainEnum.LOW, schedule.getPriority());
        assertEquals(ScheduleStatusDomainEnum.CANCELLED, schedule.getStatus());
    }

}
