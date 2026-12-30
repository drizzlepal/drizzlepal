package com.drizzlepal.domains.canvas.infrastructure.controller.response;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 共享画布内容响应。 */
public class CanvasInfraResult implements InfrastructureResponse {

    /** 画布 ID。 */
    private final String id;

    /** 场景 JSON。 */
    private final String sceneJson;

    /** 乐观锁版本。 */
    private final long version;

    /** 创建时间。 */
    private final LocalDateTime createdAt;

    /** 更新时间。 */
    private final LocalDateTime updatedAt;

    /**
     * 构造共享画布内容响应。
     *
     * @param id        画布 ID
     * @param sceneJson 场景 JSON
     * @param version   乐观锁版本
     * @param createdAt 创建时间
     * @param updatedAt 更新时间
     */
    public CanvasInfraResult(String id, String sceneJson, long version, LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        this.id = id;
        this.sceneJson = sceneJson;
        this.version = version;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /** 获取画布 ID。 */
    public String getId() {
        return id;
    }

    /** 获取场景 JSON。 */
    public String getSceneJson() {
        return sceneJson;
    }

    /** 获取乐观锁版本。 */
    public long getVersion() {
        return version;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 获取更新时间。 */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

}
