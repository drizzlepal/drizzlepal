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

    /**
     * 查找类别+标签树，可按类别集合过滤：仅保留指定类别及其祖先链下的节点，标签仍按所属类别挂载。
     *
     * @param operatorId
     *        操作者 ID
     * @param categoryIds
     *        保留的类别 ID 集合；为空表示不过滤（全量树）
     * @return 过滤后的类别+标签树
     */
    List<TagCategoryTagTreeNode> findTagTree(String operatorId, List<String> categoryIds);

    PageResult<TagCategoryResult> page(Pageable pageable, String keyword, String operatorId);

    void delete(String id, String operatorId);

}
