package com.drizzlepal.domains.risk.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.risk.application.admin.RiskAdminService;
import com.drizzlepal.domains.risk.application.admin.RiskAdminServiceImpl;
import com.drizzlepal.domains.risk.application.admin.RiskEventQueryService;
import com.drizzlepal.domains.risk.application.admin.RiskEventQueryServiceImpl;
import com.drizzlepal.domains.risk.domain.repository.RiskEventRepository;
import com.drizzlepal.domains.risk.domain.repository.RiskRuleRepository;
import com.drizzlepal.domains.risk.infrastructure.persistence.repository.RiskRuleRepositoryImpl;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

/**
 * 风控域应用装配：风控规则管理服务等。
 */
@Configuration
public class RiskApplicationConfig extends AbstractInfrastructureConfig {

    /**
     * 风控规则管理服务。
     *
     * @param ruleRepository 风控规则仓储
     * @return 规则管理服务
     */
    @Bean
    public RiskAdminService riskAdminService(RiskRuleRepository ruleRepository) {
        return new RiskAdminServiceImpl(ruleRepository);
    }

    /**
     * 风险事件查询服务。
     *
     * @param eventRepository 风险事件仓储
     * @return 事件查询服务
     */
    @Bean
    public RiskEventQueryService riskEventQueryService(RiskEventRepository eventRepository) {
        return new RiskEventQueryServiceImpl(eventRepository);
    }
}
