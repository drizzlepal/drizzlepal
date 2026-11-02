package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

/**
 * 地域维度统计行：按（省, 市）聚合的操作/登录/独立 IP/错误计数。
 *
 * <p>loginCount 仅登录仓储填充、operationCount 及其余仅操作仓储填充，由应用层合并。</p>
 */
public record RegionStatDomainValueObj(String province, String city, long operationCount, long loginCount,
        long uniqueIpCount, long errorCount) implements DomainValueObject {}
