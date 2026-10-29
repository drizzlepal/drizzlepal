package com.drizzlepal.domains.agentic.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 更新会话命令。 */
public class UpdateSessionCommand implements ApplicationDto {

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