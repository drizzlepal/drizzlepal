package com.drizzlepal.domains.risk.application.service;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEvent;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventQuery;
import com.drizzlepal.domains.risk.domain.repository.RiskEventRepository;

/**
 * 风险事件查询服务实现。
 */
public class RiskEventQueryServiceImpl implements RiskEventQueryService {

    private final RiskEventRepository eventRepository;

    public RiskEventQueryServiceImpl(RiskEventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Override
    public PageResult<RiskEvent> pageEvents(RiskEventQuery query) {
        return eventRepository.page(query);
    }
}
