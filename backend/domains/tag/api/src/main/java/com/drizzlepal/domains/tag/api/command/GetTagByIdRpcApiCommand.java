package com.drizzlepal.domains.tag.api.command;

import com.drizzlepal.domains.common.api.command.RpcApiCommand;

public class GetTagByIdRpcApiCommand implements RpcApiCommand {

    private static final long serialVersionUID = 1L;

    /** 标签标识。 */
    private final String id;

    /** 构造按 ID 查找标签命令。 */
    public GetTagByIdRpcApiCommand(String id) {
        this.id = id;
    }

    /** 获取标签标识。 */
    public String getId() {
        return id;
    }

}
