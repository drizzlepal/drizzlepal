package com.drizzlepal.domains.canvas.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** 写入共享画布内容请求。 */
public class CanvasSaveInfraRequest implements InfrastructureRequest {

    /** 场景 JSON。 */
    private String sceneJson;

    /** 期望版本号。 */
    @NotNull
    @Min(1)
    private Long expectedVersion;

    /** 获取场景 JSON。 */
    public String getSceneJson() {
        return sceneJson;
    }

    /** 设置场景 JSON。 */
    public void setSceneJson(String sceneJson) {
        this.sceneJson = sceneJson;
    }

    /** 获取期望版本号。 */
    public Long getExpectedVersion() {
        return expectedVersion;
    }

    /** 设置期望版本号。 */
    public void setExpectedVersion(Long expectedVersion) {
        this.expectedVersion = expectedVersion;
    }

}
