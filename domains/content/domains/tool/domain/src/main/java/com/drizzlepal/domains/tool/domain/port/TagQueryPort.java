package com.drizzlepal.domains.tool.domain.port;

import java.util.List;

import com.drizzlepal.domains.tool.domain.model.valueobject.TagCategoryNode;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagInfo;

/** 标签查询端口：跨域经 tag 域获取标签数据（由基础设施层适配实现）。 */
public interface TagQueryPort {

    /**
     * 按标识批量查询标签。
     *
     * @param tagIds
     *        标签标识列表
     * @return 标签信息列表
     */
    List<TagInfo> findByIds(List<String> tagIds);

    /**
     * 查询工具标签树（限定「工具相关」类别子树）。
     *
     * @return 标签类别树
     */
    List<TagCategoryNode> findTagTree();

}
