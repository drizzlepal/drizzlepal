package com.drizzlepal.domains.auth.application.admin;

import java.util.List;

import com.drizzlepal.domains.auth.application.admin.command.CreateResourceCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateResourceCommand;
import com.drizzlepal.domains.auth.application.admin.result.ResourceResult;
import com.drizzlepal.domains.auth.application.model.DomainApplicationPage;
import com.drizzlepal.domains.auth.application.model.Pageable;

public interface ResourceAdminService {

    ResourceResult create(CreateResourceCommand command);

    ResourceResult update(UpdateResourceCommand command);

    ResourceResult findById(String id);

    List<ResourceResult> findAll();

    DomainApplicationPage<ResourceResult> page(Pageable pageable, String keyword);

    void delete(String id);

}
