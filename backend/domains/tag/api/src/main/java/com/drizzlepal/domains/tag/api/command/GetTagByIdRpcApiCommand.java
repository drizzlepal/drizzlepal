package com.drizzlepal.domains.tag.api.command;

import com.drizzlepal.domains.common.api.command.RpcApiCommand;

public class GetTagByIdRpcApiCommand implements RpcApiCommand {

    private static final long serialVersionUID = 1L;

    /** 标签标识。 */
    private final String id;

    public GetTagByIdRpcApiCommand(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

}
