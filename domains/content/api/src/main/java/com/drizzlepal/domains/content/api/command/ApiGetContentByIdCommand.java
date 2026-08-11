package com.drizzlepal.domains.content.api.command;

import java.io.Serializable;

/** 按 id 查询内容的命令。 */
public class ApiGetContentByIdCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;

    public ApiGetContentByIdCommand(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

}
