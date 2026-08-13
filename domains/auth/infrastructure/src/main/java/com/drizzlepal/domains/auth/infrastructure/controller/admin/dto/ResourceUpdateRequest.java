package com.drizzlepal.domains.auth.infrastructure.controller.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "更新资源请求")
public class ResourceUpdateRequest {

    @NotBlank(message = "资源类型不能为空")
    @Schema(description = "资源类型: API, MENU, PAGE, BUTTON", requiredMode = Schema.RequiredMode.REQUIRED)
    private String type;

    @NotBlank(message = "资源名称不能为空")
    @Schema(description = "资源名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

}
