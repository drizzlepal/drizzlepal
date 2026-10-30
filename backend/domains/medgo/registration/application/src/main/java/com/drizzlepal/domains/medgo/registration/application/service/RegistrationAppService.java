package com.drizzlepal.domains.medgo.registration.application.service;

import java.time.LocalDate;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.registration.application.dto.CreateRegistrationAppDto;
import com.drizzlepal.domains.medgo.registration.application.dto.RegistrationAppDto;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatusDomainEnum;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 挂号服务（小程序端）。 */
public interface RegistrationAppService extends ApplicationService {

    /** 创建挂号单（原子锁定号源）。 */
    RegistrationAppDto create(CreateRegistrationAppDto command);

    /** 模拟支付。 */
    RegistrationAppDto pay(String orderId, String sessionId, String channel);

    /** 取消挂号并释放号源。 */
    RegistrationAppDto cancel(String orderId, String sessionId);

    /** 查询挂号单详情（校验归属）。 */
    RegistrationAppDto findById(String orderId, String sessionId);

    /** 分页查询用户挂号单。 */
    PageResult<RegistrationAppDto> listBySession(String sessionId, java.util.Set<RegistrationStatusDomainEnum> statuses,
            LocalDate dateFrom, int page, int size);

}