package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 白名单：IP/用户/设备/设备指纹四类，命中即直接放行，优先于黑名单。
 */
@AllArgsConstructor
@Data
public class RiskWhitelistDomainValueObj implements DomainValueObject {

    /** 白名单 ID（主键） */
    String id;

    /** 白名单类型（如 IP、用户、设备、设备指纹） */
    String type;

    /** 白名单值（如具体 IP 地址或用户标识） */
    String value;

    /** 放行原因 */
    String reason;

    /** 过期时间 */
    LocalDateTime expiredAt;

    /** 创建时间 */
    LocalDateTime createdAt;

    /** 创建人 */
    String createdBy;

    /** 是否已软删除 */
    boolean deleted;

}
