package com.drizzlepal.domains.agentic.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 更新会话命令。 */
public class UpdateSessionAppDto implements ApplicationDto {

    /**
     * 会话ID
     */
    private final String id;
    /**
     * 会话标题
     */
    private final String title;
    /**
     * 模型
     */
    private final String model;

    /**
     * 构造更新会话命令。
     */
    public UpdateSessionAppDto(String id, String title, String model) {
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