package com.drizzlepal.domains.auth.api.command;

import com.drizzlepal.domains.common.api.command.AbstractApiCommand;

import java.util.List;

/** 按 ID 批量获取用户简要信息的 API 命令。 */
public class ApiGetUsersByIdsCommand extends AbstractApiCommand {

    private static final long serialVersionUID = 1L;

    private final List<String> userIds;

    /**
     * 构造按 ID 批量获取用户简要信息命令。
     *
     * @param userIds
     *        用户 ID 列表
     */
    public ApiGetUsersByIdsCommand(List<String> userIds) {
        this.userIds = userIds;
    }

    /**
     * 获取用户 ID 列表。
     *
     * @return 用户 ID 列表
     */
    public List<String> getUserIds() {
        return userIds;
    }

}
