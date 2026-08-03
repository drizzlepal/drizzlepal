package com.drizzlepal.domains.tag.application.admin;

import com.drizzlepal.domains.tag.application.admin.command.CreateTagCommand;
import com.drizzlepal.domains.tag.application.admin.command.UpdateTagCommand;
import com.drizzlepal.domains.tag.application.admin.result.TagResult;
import com.drizzlepal.commons.structure.DomainApplicationPage;
import com.drizzlepal.commons.structure.Pageable;

public interface TagAdminService {

    TagResult create(CreateTagCommand command);

    TagResult update(UpdateTagCommand command);

    TagResult findById(String id);

    DomainApplicationPage<TagResult> page(Pageable pageable, String keyword, String categoryId);

    void delete(String id);

}
