package com.drizzlepal.domains.agentic.application.admin.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

/** 更新会话命令。 */
public class UpdateSessionCommand extends AbstractApplicationCommand {

    private final String id;
    private final String title;
    private final String model;

    /**
     * 构造更新会话命令。
     */
    public UpdateSessionCommand(String id, String title, String model) {
        this.id = id;
        this.title = title;
        this.model = model;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getModel() {
        return model;
    }
}