package com.drizzlepal.domains.medgo.registration.application.service;

import java.time.LocalDate;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.registration.application.dto.RegistrationAppDto;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatusDomainEnum;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 挂号管理服务（后台管理端）。 */
public interface RegistrationAdminAppService extends ApplicationService {

    /** 分页查询挂号单。 */
    PageResult<RegistrationAppDto> page(String keyword, RegistrationStatusDomainEnum status, String deptId,
            LocalDate dateFrom, int page, int size);

    /** 完成挂号。 */
    RegistrationAppDto complete(String orderId);

    /** 停诊退号：把该排班下全部待支付/已支付挂号单退号，并释放对应号源。 */
    int refundByShift(String shiftId);

}