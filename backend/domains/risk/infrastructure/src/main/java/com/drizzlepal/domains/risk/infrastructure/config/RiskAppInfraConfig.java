package com.drizzlepal.domains.risk.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.risk.application.service.RiskAppService;
import com.drizzlepal.domains.risk.application.service.RiskAppServiceImpl;
import com.drizzlepal.domains.risk.application.service.RiskCaptchaAppService;
import com.drizzlepal.domains.risk.application.service.RiskCaptchaAppServiceImpl;
import com.drizzlepal.domains.risk.application.service.RiskEventQueryAppService;
import com.drizzlepal.domains.risk.application.service.RiskEventQueryAppServiceImpl;
import com.drizzlepal.domains.risk.application.service.RiskJudgeAppService;
import com.drizzlepal.domains.risk.application.service.RiskJudgeAppServiceImpl;
import com.drizzlepal.domains.risk.domain.repository.RiskEventRepositoryDomainRepository;
import com.drizzlepal.domains.risk.domain.repository.RiskRuleRepositoryDomainRepository;
import com.drizzlepal.domains.risk.domain.service.RiskEngineDomainService;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/**
 * 风控域应用装配：风控规则管理服务等。
 */
@Configuration
public class RiskAppInfraConfig implements InfrastructureConfig {

    /**
     * 风控规则管理服务。
     *
     * @param ruleRepository
     *        风控规则仓储
     * @return 规则管理服务
     */
    @Bean
    public RiskAppService riskAdminService(RiskRuleRepositoryDomainRepository ruleRepository) {
        return new RiskAppServiceImpl(ruleRepository);
    }

    /**
     * 风险事件查询服务。
     *
     * @param eventRepository
     *        风险事件仓储
     * @return 事件查询服务
     */
    @Bean
    public RiskEventQueryAppService riskEventQueryService(RiskEventRepositoryDomainRepository eventRepository) {
        return new RiskEventQueryAppServiceImpl(eventRepository);
    }

    /**
     * 风险判定服务。
     *
     * @param riskEngine
     *        风险判定引擎
     * @param eventRepository
     *        风险事件仓储
     * @return 风险判定服务
     */
    @Bean
    public RiskJudgeAppService riskJudgeService(RiskEngineDomainService riskEngine,
            RiskEventRepositoryDomainRepository eventRepository) {
        return new RiskJudgeAppServiceImpl(riskEngine, eventRepository);
    }

    /**
     * 验证码服务（占位实现）。
     *
     * @return 验证码服务
     */
    @Bean
    public RiskCaptchaAppService riskCaptchaService() {
        return new RiskCaptchaAppServiceImpl();
    }
}
