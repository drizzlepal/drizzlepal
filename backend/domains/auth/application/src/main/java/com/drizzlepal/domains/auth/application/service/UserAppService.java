package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.auth.application.dto.CreateUserAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateUserAppDto;
import com.drizzlepal.domains.auth.application.dto.UserAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

public interface UserAppService extends ApplicationService {

    UserAppDto create(CreateUserAppDto command, String operatorId);

    UserAppDto update(UpdateUserAppDto command, String operatorId);

    UserAppDto findById(String id, String operatorId);

    PageResult<UserAppDto> page(Pageable pageable, String keyword, String operatorId);

    void delete(String id, String operatorId);

    UserAppDto activate(String id, String operatorId);

    UserAppDto deactivate(String id, String operatorId);

    UserAppDto lock(String id, String operatorId);

    UserAppDto unlock(String id, String operatorId);

}
