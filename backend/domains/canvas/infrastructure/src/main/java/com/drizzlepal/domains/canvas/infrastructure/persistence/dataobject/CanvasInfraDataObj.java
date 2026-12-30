package com.drizzlepal.domains.canvas.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 共享画布数据对象。 */
@TableName("canvas.canvas")
public class CanvasInfraDataObj extends BaseAuditDO {

    /** 场景 JSON。 */
    private String sceneJson;

    /** 乐观锁版本。 */
    private long version;

    /** 获取场景 JSON。 */
    public String getSceneJson() {
        return sceneJson;
    }

    /** 设置场景 JSON。 */
    public void setSceneJson(String sceneJson) {
        this.sceneJson = sceneJson;
    }

    /** 获取乐观锁版本。 */
    public long getVersion() {
        return version;
    }

    /** 设置乐观锁版本。 */
    public void setVersion(long version) {
        this.version = version;
    }

}
