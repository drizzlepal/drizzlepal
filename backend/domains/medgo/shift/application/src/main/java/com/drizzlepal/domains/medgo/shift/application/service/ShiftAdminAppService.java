package com.drizzlepal.domains.medgo.shift.application.service;

import java.time.LocalDate;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.shift.application.dto.GenerateShiftAppDto;
import com.drizzlepal.domains.medgo.shift.application.dto.ShiftAppDto;
import com.drizzlepal.domains.medgo.shift.application.dto.UpdateShiftAppDto;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 号源排班管理服务（后台管理端）。 */
public interface ShiftAdminAppService extends ApplicationService {

    /** 生成排班，返回本次实际生成的号源排班数（与既有排班不重复占用）。 */
    int generate(GenerateShiftAppDto command);

    /** 分页查询号源排班。 */
    PageResult<ShiftAppDto> page(String doctorId, String deptId, LocalDate dateFrom, LocalDate dateTo, int page,
            int size);

    /** 更新排班。 */
    ShiftAppDto update(UpdateShiftAppDto command);

    /** 停诊排班。 */
    ShiftAppDto close(String shiftId);

    /** 开放排班。 */
    ShiftAppDto open(String shiftId);

}