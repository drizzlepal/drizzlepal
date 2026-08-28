package com.drizzlepal.domains.content.api.command;

import com.drizzlepal.domains.common.api.command.AbstractApiCommand;

/** 按 id 查询内容的命令。 */
public class ApiGetContentByIdCommand extends AbstractApiCommand {

    private static final long serialVersionUID = 1L;

    private final String id;

    public ApiGetContentByIdCommand(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

}
