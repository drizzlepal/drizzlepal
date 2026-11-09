package com.drizzlepal.domains.tag.application.service;

import java.util.List;

import com.drizzlepal.domains.tag.application.dto.CreateTagCategoryAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryTagNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.UpdateTagCategoryAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.repository.Pageable;

public interface TagCategoryAppService extends ApplicationService {

    /** 创建标签类别。 */
    TagCategoryAppDto create(CreateTagCategoryAppDto command, String operatorId);

    /** 更新标签类别。 */
    TagCategoryAppDto update(UpdateTagCategoryAppDto command, String operatorId);

    /** 按 ID 查找标签类别。 */
    TagCategoryAppDto findById(String id, String operatorId);

    /** 查找标签类别树。 */
    List<TagCategoryNodeAppDto> findTree(String operatorId);

    /** 查找类别+标签树。 */
    List<TagCategoryTagNodeAppDto> findTagTree(String operatorId);

    /** 查找类别+标签树，可按类别集合过滤：仅保留指定类别及其祖先链下的节点，标签仍按所属类别挂载。
     *
     * @param operatorId
     *        操作者 ID
     * @param categoryIds
     *        保留的类别 ID 集合；为空表示不过滤（全量树）
     * @return 过滤后的类别+标签树
     */
    List<TagCategoryTagNodeAppDto> findTagTree(String operatorId, List<String> categoryIds);

    /** 分页查询标签类别。 */
    PageResult<TagCategoryAppDto> page(Pageable pageable, String keyword, String operatorId);

    /** 按 ID 删除标签类别。 */
    void delete(String id, String operatorId);

}
