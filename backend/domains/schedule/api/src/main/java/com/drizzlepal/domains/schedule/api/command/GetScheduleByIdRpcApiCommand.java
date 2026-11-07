package com.drizzlepal.domains.schedule.api.command;

import com.drizzlepal.domains.common.api.command.RpcApiCommand;

public class GetScheduleByIdRpcApiCommand implements RpcApiCommand {

    private static final long serialVersionUID = 1L;

    /**
     * 日程标识。
     */
    private final String id;

    public GetScheduleByIdRpcApiCommand(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

}
