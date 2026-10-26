package com.drizzlepal.domains.medgo.registration.application.admin;

import java.time.LocalDate;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.registration.application.result.RegistrationResult;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatus;

/** 挂号管理服务（后台管理端）。 */
public interface RegistrationAdminService {

    PageResult<RegistrationResult> page(String keyword, RegistrationStatus status, String deptId, LocalDate dateFrom,
            int page, int size);

    RegistrationResult complete(String orderId);

    /** 停诊退号：把该排班下全部待支付/已支付挂号单退号，并释放对应号源。 */
    int refundByShift(String shiftId);

}