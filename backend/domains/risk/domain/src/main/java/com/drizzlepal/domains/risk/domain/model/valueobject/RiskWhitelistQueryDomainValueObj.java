package com.drizzlepal.domains.risk.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 白名单分页查询条件：全字段可空，为空即不过滤。
 */
@AllArgsConstructor
@Data
public class RiskWhitelistQueryDomainValueObj implements DomainValueObject {

    /** 分页页码，从 1 开始 */
    int page;

    /** 每页显示条数 */
    int size;

    /** 白名单类型（如 IP、用户、设备、设备指纹） */
    String type;

    /** 白名单值（如具体 IP 地址或用户标识） */
    String value;

    /** 关键字搜索词，用于模糊匹配 */
    String keyword;

}
