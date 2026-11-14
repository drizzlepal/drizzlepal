package com.drizzlepal.domains.schedule.infrastructure.api;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.schedule.api.command.CreateScheduleRpcApiCommand;
import com.drizzlepal.domains.schedule.api.command.GetScheduleByIdRpcApiCommand;
import com.drizzlepal.domains.schedule.application.dto.ScheduleAppDto;
import com.drizzlepal.domains.schedule.application.service.ScheduleAdminAppService;
import com.drizzlepal.domains.schedule.application.service.ScheduleAppService;
import com.drizzlepal.domains.schedule.domain.model.enums.SchedulePriorityDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.enums.ScheduleStatusDomainEnum;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagInfoDomainValueObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** ScheduleApiServiceFacadeInfraApi 补充测试（create/parseEnum/currentOperatorId 分支）。 */
class ScheduleApiServiceFacadeInfraApiExtendedTest {

    @Test
    void createSchedule_shouldDelegateAndMap() {
        ScheduleAdminAppService adminService = mock(ScheduleAdminAppService.class);
        ScheduleAppService appService = mock(ScheduleAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("op-1"));
        when(appService.create(any(), anyString()))
                .thenReturn(new ScheduleAppDto("sch-1", "user-1", "标题", "描述",
                        LocalDateTime.of(2026, 8, 4, 9, 0), LocalDateTime.of(2026, 8, 4, 10, 0),
                        false, "地点", "HIGH", "PENDING", List.of()));

        ScheduleApiServiceFacadeInfraApi facade =
                new ScheduleApiServiceFacadeInfraApi(adminService, appService, tokenContextProvider);

        CreateScheduleRpcApiCommand command = new CreateScheduleRpcApiCommand(
                "user-1", "标题", "描述", LocalDateTime.of(2026, 8, 4, 9, 0),
                LocalDateTime.of(2026, 8, 4, 10, 0), false, "地点", "HIGH", "PENDING", List.of());

        TestIo.input("command", command);
        var result = facade.createSchedule(command);
        TestIo.output("resultId", result.getId());
        assertEquals("sch-1", result.getId());
    }

    @Test
    void parseEnum_shouldReturnNullForNull() {
        ScheduleApiServiceFacadeInfraApi facade = new ScheduleApiServiceFacadeInfraApi(
                mock(ScheduleAdminAppService.class), mock(ScheduleAppService.class),
                mock(TokenContextProvider.class));

        TestIo.input("value", null);
        SchedulePriorityDomainEnum result = parseEnum(facade, SchedulePriorityDomainEnum.class, null);
        TestIo.output("result", result);
        assertNull(result);
    }

    @Test
    void parseEnum_shouldReturnNullForBlank() {
        ScheduleApiServiceFacadeInfraApi facade = new ScheduleApiServiceFacadeInfraApi(
                mock(ScheduleAdminAppService.class), mock(ScheduleAppService.class),
                mock(TokenContextProvider.class));

        TestIo.input("value", "   ");
        ScheduleStatusDomainEnum result = parseEnum(facade, ScheduleStatusDomainEnum.class, "   ");
        TestIo.output("result", result);
        assertNull(result);
    }

    @Test
    void parseEnum_shouldReturnEnumForValidValue() {
        ScheduleApiServiceFacadeInfraApi facade = new ScheduleApiServiceFacadeInfraApi(
                mock(ScheduleAdminAppService.class), mock(ScheduleAppService.class),
                mock(TokenContextProvider.class));

        TestIo.input("value", "high");
        SchedulePriorityDomainEnum result = parseEnum(facade, SchedulePriorityDomainEnum.class, "high");
        TestIo.output("result", result);
        assertEquals(SchedulePriorityDomainEnum.HIGH, result);
    }

    @Test
    void currentOperatorId_shouldThrowWhenEmpty() {
        ScheduleAdminAppService adminService = mock(ScheduleAdminAppService.class);
        ScheduleAppService appService = mock(ScheduleAppService.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.empty());

        ScheduleApiServiceFacadeInfraApi facade =
                new ScheduleApiServiceFacadeInfraApi(adminService, appService, tokenContextProvider);

        TestIo.input("method", "currentOperatorId");
        assertThrows(AccessDeniedException.class,
                () -> facade.getScheduleById(new GetScheduleByIdRpcApiCommand("sch-1")));
        TestIo.output("exceptionThrown", true);
    }

    // 通过反射访问私有方法 parseEnum
    @SuppressWarnings("unchecked")
    private static <E extends Enum<E>> E parseEnum(ScheduleApiServiceFacadeInfraApi facade, Class<E> enumType,
            String value) {
        try {
            java.lang.reflect.Method method =
                    ScheduleApiServiceFacadeInfraApi.class.getDeclaredMethod("parseEnum", Class.class, String.class);
            method.setAccessible(true);
            return (E) method.invoke(facade, enumType, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

}
