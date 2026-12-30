package com.drizzlepal.domains.canvas.domain.model.aggregate;

import java.util.Objects;

import com.drizzlepal.domains.canvas.domain.exception.CanvasVersionConflictExceptionDomainException;
import com.drizzlepal.domains.canvas.domain.model.valueobject.CanvasIdDomainValueObj;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

/** 共享画布聚合：保存全局唯一的画布内容与乐观锁版本。 */
public class CanvasDomainAggregate extends AbstractAuditableAggregate {

    /** 共享画布固定标识。 */
    public static final String SHARED_ID = "shared";

    /** 空画布场景 JSON。 */
    public static final String EMPTY_SCENE_JSON = "{}";

    /**
     * 画布标识
     */
    private final CanvasIdDomainValueObj id;

    /**
     * 场景 JSON 字符串
     */
    private String sceneJson;

    /**
     * 乐观锁版本号
     */
    private long version;

    /**
     * 构造画布聚合。
     *
     * @param id       画布标识
     * @param sceneJson 场景 JSON 字符串
     * @param version  乐观锁版本号
     */
    public CanvasDomainAggregate(CanvasIdDomainValueObj id, String sceneJson, long version) {
        this.id = Objects.requireNonNull(id, "画布标识不能为空");
        this.sceneJson = sceneJson == null ? EMPTY_SCENE_JSON : sceneJson;
        this.version = Math.max(version, 1L);
    }

    /**
     * 更新场景 JSON，并递增乐观锁版本。
     *
     * @param sceneJson       新场景 JSON
     * @param expectedVersion 期望版本号
     */
    public void updateScene(String sceneJson, long expectedVersion) {
        if (version != expectedVersion) {
            throw new CanvasVersionConflictExceptionDomainException(id.getValue(), expectedVersion, version);
        }
        this.sceneJson = sceneJson == null ? EMPTY_SCENE_JSON : sceneJson;
        this.version = expectedVersion + 1;
    }

    /** 获取画布标识。 */
    public CanvasIdDomainValueObj getId() {
        return id;
    }

    /** 获取场景 JSON 字符串。 */
    public String getSceneJson() {
        return sceneJson;
    }

    /** 获取乐观锁版本号。 */
    public long getVersion() {
        return version;
    }

}
