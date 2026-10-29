package com.drizzlepal.domains.medgo.registration.application.service;

import java.time.LocalDate;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.registration.application.dto.CreateRegistrationCommand;
import com.drizzlepal.domains.medgo.registration.application.dto.RegistrationResult;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatus;

/** 挂号服务（小程序端）。 */
public interface RegistrationService {

    /** 创建挂号单（原子锁定号源）。 */
    RegistrationResult create(CreateRegistrationCommand command);

    /** 模拟支付。 */
    RegistrationResult pay(String orderId, String sessionId, String channel);

    /** 取消挂号并释放号源。 */
    RegistrationResult cancel(String orderId, String sessionId);

    /** 查询挂号单详情（校验归属）。 */
    RegistrationResult findById(String orderId, String sessionId);

    /** 分页查询用户挂号单。 */
    PageResult<RegistrationResult> listBySession(String sessionId, java.util.Set<RegistrationStatus> statuses,
            LocalDate dateFrom, int page, int size);

}