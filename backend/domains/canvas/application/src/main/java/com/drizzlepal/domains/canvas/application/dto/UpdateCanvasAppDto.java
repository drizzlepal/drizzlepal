package com.drizzlepal.domains.canvas.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 写入共享画布内容命令。 */
public class UpdateCanvasAppDto implements ApplicationDto {

    /** 场景 JSON。 */
    private final String sceneJson;

    /** 期望版本号。 */
    private final long expectedVersion;

    /**
     * 构造写入共享画布内容命令。
     *
     * @param sceneJson       场景 JSON
     * @param expectedVersion 期望版本号
     */
    public UpdateCanvasAppDto(String sceneJson, long expectedVersion) {
        this.sceneJson = sceneJson;
        this.expectedVersion = expectedVersion;
    }

    /** 获取场景 JSON。 */
    public String getSceneJson() {
        return sceneJson;
    }

    /** 获取期望版本号。 */
    public long getExpectedVersion() {
        return expectedVersion;
    }

}
