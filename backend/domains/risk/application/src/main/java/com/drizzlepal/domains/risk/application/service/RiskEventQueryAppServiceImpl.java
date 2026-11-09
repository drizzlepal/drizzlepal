package com.drizzlepal.domains.risk.application.service;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventQueryDomainValueObj;
import com.drizzlepal.domains.risk.domain.repository.RiskEventRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 风险事件查询服务实现。
 */
public class RiskEventQueryAppServiceImpl implements RiskEventQueryAppService, ApplicationService {

    /**
     * 风险事件仓储
     */
    private final RiskEventRepositoryDomainRepository eventRepository;

    /** 构造风险事件查询服务实现。 */
    public RiskEventQueryAppServiceImpl(RiskEventRepositoryDomainRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Override
    public PageResult<RiskEventDomainValueObj> pageEvents(RiskEventQueryDomainValueObj query) {
        return eventRepository.page(query);
    }
}
