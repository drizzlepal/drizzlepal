package com.drizzlepal.domains.tag.application.admin;

import java.util.List;

import com.drizzlepal.domains.tag.application.admin.command.CreateTagCategoryCommand;
import com.drizzlepal.domains.tag.application.admin.command.UpdateTagCategoryCommand;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryResult;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryTagTreeNode;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryTreeNode;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;

public interface TagCategoryAdminService {

    TagCategoryResult create(CreateTagCategoryCommand command);

    TagCategoryResult update(UpdateTagCategoryCommand command);

    TagCategoryResult findById(String id);

    List<TagCategoryTreeNode> findTree();

    List<TagCategoryTagTreeNode> findTagTree();

    PageResult<TagCategoryResult> page(Pageable pageable, String keyword);

    void delete(String id);

}
