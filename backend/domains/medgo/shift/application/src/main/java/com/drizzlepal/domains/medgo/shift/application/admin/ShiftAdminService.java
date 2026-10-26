package com.drizzlepal.domains.medgo.shift.application.admin;

import java.time.LocalDate;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.shift.application.command.GenerateShiftCommand;
import com.drizzlepal.domains.medgo.shift.application.command.UpdateShiftCommand;
import com.drizzlepal.domains.medgo.shift.application.result.ShiftResult;

/** 号源排班管理服务（后台管理端）。 */
public interface ShiftAdminService {

    /** 生成排班，返回本次实际生成的号源排班数（与既有排班不重复占用）。 */
    int generate(GenerateShiftCommand command);

    /** 分页查询号源排班。 */
    PageResult<ShiftResult> page(String doctorId, String deptId, LocalDate dateFrom, LocalDate dateTo, int page,
            int size);

    ShiftResult update(UpdateShiftCommand command);

    ShiftResult close(String shiftId);

    ShiftResult open(String shiftId);

}