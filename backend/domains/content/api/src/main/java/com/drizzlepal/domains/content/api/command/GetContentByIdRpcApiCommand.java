package com.drizzlepal.domains.content.api.command;

import com.drizzlepal.domains.common.api.command.RpcApiCommand;

/** 按 id 查询内容的命令。 */
public class GetContentByIdRpcApiCommand implements RpcApiCommand {

    private static final long serialVersionUID = 1L;

    /**
     * 内容标识
     */
    private final String id;

    public GetContentByIdRpcApiCommand(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

}
