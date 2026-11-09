package com.drizzlepal.domains.tag.api.command;

import java.util.List;

import com.drizzlepal.domains.common.api.command.RpcApiCommand;

/**
 * 获取类别+标签树命令：categoryIds 为空返回全量树，否则只保留指定类别及其祖先链下的节点。
 */
public class GetTagCategoryTagTreeRpcApiCommand implements RpcApiCommand {

    private static final long serialVersionUID = 1L;

    /** 类别标识列表（为空返回全量树）。 */
    private final List<String> categoryIds;

    /** 构造获取类别+标签树命令。 */
    public GetTagCategoryTagTreeRpcApiCommand(List<String> categoryIds) {
        this.categoryIds = categoryIds == null ? null : List.copyOf(categoryIds);
    }

    /** 获取类别标识列表。 */
    public List<String> getCategoryIds() {
        return categoryIds;
    }

}
