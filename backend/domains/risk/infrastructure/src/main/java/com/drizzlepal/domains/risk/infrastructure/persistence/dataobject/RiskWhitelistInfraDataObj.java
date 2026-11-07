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

}
