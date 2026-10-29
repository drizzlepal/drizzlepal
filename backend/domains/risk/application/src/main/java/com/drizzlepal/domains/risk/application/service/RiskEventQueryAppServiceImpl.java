package com.drizzlepal.domains.risk.application.service;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEvent;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventQuery;
import com.drizzlepal.domains.risk.domain.repository.RiskEventRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 风险事件查询服务实现。
 */
public class RiskEventQueryAppServiceImpl implements RiskEventQueryAppService, ApplicationService {

    private final RiskEventRepository eventRepository;

    public RiskEventQueryAppServiceImpl(RiskEventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Override
    public PageResult<RiskEvent> pageEvents(RiskEventQuery query) {
        return eventRepository.page(query);
    }
}
