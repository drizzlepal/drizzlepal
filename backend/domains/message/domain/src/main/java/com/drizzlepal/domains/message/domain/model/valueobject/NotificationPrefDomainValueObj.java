package com.drizzlepal.domains.message.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

/** 通知偏好领域值对象。 */
public class NotificationPrefDomainValueObj implements DomainValueObject {

    /** 偏好记录 ID。 */
    private String id;

    /** 用户 ID。 */
    private String userId;

    /** 偏好类型。 */
    private String prefType;

    /** 是否启用。 */
    private Boolean enabled;

    /**
     * 构造通知偏好领域值对象。
     */
    public NotificationPrefDomainValueObj() {
    }

    /**
     * 构造通知偏好领域值对象。
     *
     * @param id       偏好记录 ID
     * @param userId   用户 ID
     * @param prefType 偏好类型
     * @param enabled  是否启用
     */
    public NotificationPrefDomainValueObj(String id, String userId, String prefType, Boolean enabled) {
        this.id = id;
        this.userId = userId;
        this.prefType = prefType;
        this.enabled = enabled;
    }

    /**
     * 获取偏好记录 ID。
     *
     * @return 偏好记录 ID
     */
    public String getId() {
        return id;
    }

    /**
     * 设置偏好记录 ID。
     *
     * @param id 偏好记录 ID
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * 获取用户 ID。
     *
     * @return 用户 ID
     */
    public String getUserId() {
        return userId;
    }

    /**
     * 设置用户 ID。
     *
     * @param userId 用户 ID
     */
    public void setUserId(String userId) {
        this.userId = userId;
    }

    /**
     * 获取偏好类型。
     *
     * @return 偏好类型
     */
    public String getPrefType() {
        return prefType;
    }

    /**
     * 设置偏好类型。
     *
     * @param prefType 偏好类型
     */
    public void setPrefType(String prefType) {
        this.prefType = prefType;
    }

    /**
     * 获取是否启用。
     *
     * @return 是否启用
     */
    public Boolean getEnabled() {
        return enabled;
    }

    /**
     * 设置是否启用。
     *
     * @param enabled 是否启用
     */
    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

}
