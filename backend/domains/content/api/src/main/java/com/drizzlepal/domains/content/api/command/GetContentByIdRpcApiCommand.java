package com.drizzlepal.domains.content.api.command;

import com.drizzlepal.domains.common.api.command.RpcApiCommand;

/** 按 id 查询内容的命令。 */
public class GetContentByIdRpcApiCommand implements RpcApiCommand {

    private static final long serialVersionUID = 1L;

    /**
     * 内容标识
     */
    private final String id;

    /**
     * 构造按 ID 查询内容命令。
     *
     * @param id 内容标识
     */
    public GetContentByIdRpcApiCommand(String id) {
        this.id = id;
    }

    /** 获取内容标识。 */
    public String getId() {
        return id;
    }

}
