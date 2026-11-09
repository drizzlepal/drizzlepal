package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "创建资源请求")
public class ResourceCreateInfraRequest implements InfrastructureRequest {

    /** 资源编码。 */
    @NotBlank(message = "资源编码不能为空")
    @Schema(description = "资源编码", requiredMode = Schema.RequiredMode.REQUIRED)
    private String id;

    /** 资源类型（API/MENU/PAGE/BUTTON）。 */
    @NotBlank(message = "资源类型不能为空")
    @Schema(description = "资源类型: API, MENU, PAGE, BUTTON", requiredMode = Schema.RequiredMode.REQUIRED)
    private String type;

    /** 资源名称。 */
    @NotBlank(message = "资源名称不能为空")
    @Schema(description = "资源名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    /** 唯一标签ID（可选，最多一个）。 */
    @Schema(description = "唯一标签ID（可选，最多一个）")
    private String tagId;

    /** 获取资源编码。 */
    public String getId() {
        return id;
    }

    /** 设置资源编码。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取资源类型（API/MENU/PAGE/BUTTON）。 */
    public String getType() {
        return type;
    }

    /** 设置资源类型（API/MENU/PAGE/BUTTON）。 */
    public void setType(String type) {
        this.type = type;
    }

    /** 获取资源名称。 */
    public String getName() {
        return name;
    }

    /** 设置资源名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取唯一标签ID（可选，最多一个）。 */
    public String getTagId() {
        return tagId;
    }

    /** 设置唯一标签ID（可选，最多一个）。 */
    public void setTagId(String tagId) {
        this.tagId = tagId;
    }

}
