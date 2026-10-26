package com.drizzlepal.domains.medgo.registration.application;

import java.time.LocalDate;
import java.util.Set;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.registration.application.result.RegistrationResult;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatus;

/** 挂号单查询服务（小程序端与管理端共用）。 */
public interface RegistrationQueryService {

    /** 分页查询用户挂号单。 */
    PageResult<RegistrationResult> listBySession(String sessionId, Set<RegistrationStatus> statuses, LocalDate dateFrom,
            int page, int size);

    /** 管理端分页查询挂号单。 */
    PageResult<RegistrationResult> page(String keyword, RegistrationStatus status, String deptId, LocalDate dateFrom,
            int page, int size);

}