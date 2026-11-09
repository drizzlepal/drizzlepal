package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.auth.application.dto.CreateUserAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateUserAppDto;
import com.drizzlepal.domains.auth.application.dto.UserAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

public interface UserAppService extends ApplicationService {

    /** 创建用户。 */
    UserAppDto create(CreateUserAppDto command, String operatorId);

    /** 更新用户。 */
    UserAppDto update(UpdateUserAppDto command, String operatorId);

    /** 按ID查询用户。 */
    UserAppDto findById(String id, String operatorId);

    /** 分页查询用户。 */
    PageResult<UserAppDto> page(Pageable pageable, String keyword, String operatorId);

    /** 删除用户。 */
    void delete(String id, String operatorId);

    /** 启用用户。 */
    UserAppDto activate(String id, String operatorId);

    /** 禁用用户。 */
    UserAppDto deactivate(String id, String operatorId);

    /** 锁定用户。 */
    UserAppDto lock(String id, String operatorId);

    /** 解锁用户。 */
    UserAppDto unlock(String id, String operatorId);

}
