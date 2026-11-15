package com.drizzlepal.domains.message.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 用户通知偏好数据对象，映射 message.notification_prefs 表。 */
@TableName("message.notification_prefs")
public class NotificationPrefInfraDataObj extends BaseAuditDO {

    /** 用户 ID。 */
    private String userId;

    /** 偏好类型（system/notice/mention/like/comment_reply）。 */
    private String prefType;

    /** 是否启用。 */
    private Boolean enabled;

    /** 获取用户 ID。 */
    public String getUserId() {
        return userId;
    }

    /** 设置用户 ID。 */
    public void setUserId(String userId) {
        this.userId = userId;
    }

    /** 获取偏好类型。 */
    public String getPrefType() {
        return prefType;
    }

    /** 设置偏好类型。 */
    public void setPrefType(String prefType) {
        this.prefType = prefType;
    }

    /** 获取是否启用。 */
    public Boolean getEnabled() {
        return enabled;
    }

    /** 设置是否启用。 */
    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

}
