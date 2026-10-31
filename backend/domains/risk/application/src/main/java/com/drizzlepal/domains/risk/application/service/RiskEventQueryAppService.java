package com.drizzlepal.domains.risk.application.service;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventQueryDomainValueObj;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 风险事件查询服务。
 */
public interface RiskEventQueryAppService extends ApplicationService {

    /**
     * 分页查询风险事件。
     *
     * @param query
     *        查询条件
     * @return 分页结果
     */
    PageResult<RiskEventDomainValueObj> pageEvents(RiskEventQueryDomainValueObj query);
}
