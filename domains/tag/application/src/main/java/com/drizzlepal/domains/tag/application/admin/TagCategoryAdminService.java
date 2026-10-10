package com.drizzlepal.domains.tag.application.admin;

import java.util.List;

import com.drizzlepal.domains.tag.application.admin.command.CreateTagCategoryCommand;
import com.drizzlepal.domains.tag.application.admin.command.UpdateTagCategoryCommand;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryResult;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryTagTreeNode;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryTreeNode;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.structure.Pageable;

public interface TagCategoryAdminService extends ApplicationService {

    TagCategoryResult create(CreateTagCategoryCommand command, String operatorId);

    TagCategoryResult update(UpdateTagCategoryCommand command, String operatorId);

    TagCategoryResult findById(String id, String operatorId);

    List<TagCategoryTreeNode> findTree(String operatorId);

    List<TagCategoryTagTreeNode> findTagTree(String operatorId);

    PageResult<TagCategoryResult> page(Pageable pageable, String keyword, String operatorId);

    void delete(String id, String operatorId);

}
