package com.drizzlepal.domains.schedule.api.command;

import com.drizzlepal.domains.common.api.command.RpcApiCommand;

public class GetScheduleByIdRpcApiCommand implements RpcApiCommand {

    private static final long serialVersionUID = 1L;

    /**
     * 日程标识。
     */
    private final String id;

    /**
     * 构造按 ID 查询日程命令。
     *
     * @param id 日程 ID
     */
    public GetScheduleByIdRpcApiCommand(String id) {
        this.id = id;
    }

    /** 获取日程 ID。 */
    public String getId() {
        return id;
    }

}
