package com.drizzlepal.domains.risk.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/**
 * 白名单持久化对象。
 */
@TableName("risk_whitelist")
public class RiskWhitelistInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /**
     * 名单类型。
     */
    private String type;

    /**
     * 名单值（如 IP、用户 ID、设备 ID）。
     */
    private String value;

    /**
     * 加入原因。
     */
    private String reason;

    /**
     * 过期时间。
     */
    private LocalDateTime expiredAt;

    /** 获取名单类型。 */
    public String getType() {
        return type;
    }

    /** 设置名单类型。 */
    public void setType(String type) {
        this.type = type;
    }

    /** 获取名单值（如 IP、用户 ID、设备 ID）。 */
    public String getValue() {
        return value;
    }

    /** 设置名单值（如 IP、用户 ID、设备 ID）。 */
    public void setValue(String value) {
        this.value = value;
    }

    /** 获取加入原因。 */
    public String getReason() {
        return reason;
    }

    /** 设置加入原因。 */
    public void setReason(String reason) {
        this.reason = reason;
    }

    /** 获取过期时间。 */
    public LocalDateTime getExpiredAt() {
        return expiredAt;
    }

    /** 设置过期时间。 */
    public void setExpiredAt(LocalDateTime expiredAt) {
        this.expiredAt = expiredAt;
    }

}
