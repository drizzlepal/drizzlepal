package com.drizzlepal.domains.tag.application.admin;

import com.drizzlepal.domains.tag.application.admin.command.CreateTagCommand;
import com.drizzlepal.domains.tag.application.admin.command.UpdateTagCommand;
import com.drizzlepal.domains.tag.application.admin.result.TagResult;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;

public interface TagAdminService {

    TagResult create(CreateTagCommand command);

    TagResult update(UpdateTagCommand command);

    TagResult findById(String id);

    PageResult<TagResult> page(Pageable pageable, String keyword, String categoryId);

    void delete(String id);

}
