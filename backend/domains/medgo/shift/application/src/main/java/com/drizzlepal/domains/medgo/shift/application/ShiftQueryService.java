package com.drizzlepal.domains.medgo.shift.application;

import java.time.LocalDate;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.shift.application.result.ShiftResult;

/** 号源排班查询服务（小程序端与管理端共用）。 */
public interface ShiftQueryService {

    /** 按区间分页查询号源排班；dateFrom 与 dateTo 为空时忽略对应边界。 */
    PageResult<ShiftResult> page(String doctorId, String deptId, LocalDate dateFrom, LocalDate dateTo, int page,
            int size);

}