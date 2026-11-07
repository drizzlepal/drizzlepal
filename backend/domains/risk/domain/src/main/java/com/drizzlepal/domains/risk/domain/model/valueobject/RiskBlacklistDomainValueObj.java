package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.time.LocalDateTime;

/**
 * 黑名单：IP/用户/设备/设备指纹四类，命中即直接拒绝，优先于白名单。
 */
public class RiskBlacklistDomainValueObj implements DomainValueObject {

    /** 黑名单记录 ID。 */
    private String id;

    /** 黑名单类型：IP/USER/DEVICE/FINGERPRINT。 */
    private String type;

    /** 黑名单条目值。 */
    private String value;

    /** 拉黑原因。 */
    private String reason;

    /** 过期时间。 */
    private LocalDateTime expiredAt;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 创建人。 */
    private String createdBy;

    /** 是否已逻辑删除。 */
    private boolean deleted;

    /**
     * 构造黑名单值对象。
     *
     * @param id         黑名单记录 ID
     * @param type       黑名单类型：IP/USER/DEVICE/FINGERPRINT
     * @param value      黑名单条目值
     * @param reason     拉黑原因
     * @param expiredAt  过期时间
     * @param createdAt  创建时间
     * @param createdBy  创建人
     * @param deleted    是否已逻辑删除
     */
    public RiskBlacklistDomainValueObj(String id, String type, String value, String reason,
            LocalDateTime expiredAt, LocalDateTime createdAt, String createdBy, boolean deleted) {
        this.id = id;
        this.type = type;
        this.value = value;
        this.reason = reason;
        this.expiredAt = expiredAt;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
        this.deleted = deleted;
    }



    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public LocalDateTime getExpiredAt() {
        return expiredAt;
    }

    public void setExpiredAt(LocalDateTime expiredAt) {
        this.expiredAt = expiredAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        RiskBlacklistDomainValueObj that = (RiskBlacklistDomainValueObj) o;
        return deleted == that.deleted && id.equals(that.id) && type.equals(that.type)
                && value.equals(that.value) && reason.equals(that.reason)
                && expiredAt.equals(that.expiredAt) && createdAt.equals(that.createdAt)
                && createdBy.equals(that.createdBy);
    }

    @Override
    public int hashCode() {
        int result = id.hashCode();
        result = 31 * result + type.hashCode();
        result = 31 * result + value.hashCode();
        result = 31 * result + reason.hashCode();
        result = 31 * result + expiredAt.hashCode();
        result = 31 * result + createdAt.hashCode();
        result = 31 * result + createdBy.hashCode();
        result = 31 * result + Boolean.hashCode(deleted);
        return result;
    }

    @Override
    public String toString() {
        return "RiskBlacklistDomainValueObj{id='" + id + "', type='" + type + "', value='" + value
                + "', reason='" + reason + "', expiredAt=" + expiredAt + ", createdAt=" + createdAt
                + ", createdBy='" + createdBy + "', deleted=" + deleted + "}";
    }

}
