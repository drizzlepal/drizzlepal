package com.drizzlepal.domains.auth.application.admin;

import java.util.List;

import com.drizzlepal.domains.auth.application.admin.command.CreateResourceCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateResourceCommand;
import com.drizzlepal.domains.auth.application.admin.result.ResourceResult;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;

public interface ResourceAdminService {

    ResourceResult create(CreateResourceCommand command, String operatorId);

    ResourceResult update(UpdateResourceCommand command, String operatorId);

    ResourceResult findById(String id, String operatorId);

    List<ResourceResult> findAll(String operatorId);

    PageResult<ResourceResult> page(Pageable pageable, String keyword, String operatorId);

    void delete(String id, String operatorId);

}
