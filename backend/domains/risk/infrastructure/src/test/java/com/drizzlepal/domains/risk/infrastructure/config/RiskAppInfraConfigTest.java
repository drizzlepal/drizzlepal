package com.drizzlepal.domains.risk.infrastructure.config;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.risk.application.service.RiskAppService;
import com.drizzlepal.domains.risk.application.service.RiskCaptchaAppService;
import com.drizzlepal.domains.risk.application.service.RiskEventQueryAppService;
import com.drizzlepal.domains.risk.application.service.RiskJudgeAppService;
import com.drizzlepal.domains.risk.domain.repository.RiskEventRepositoryDomainRepository;
import com.drizzlepal.domains.risk.domain.repository.RiskRuleRepositoryDomainRepository;
import com.drizzlepal.domains.risk.domain.service.RiskEngineDomainService;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

/** RiskAppInfraConfig 单元测试：覆盖四个 @Bean 方法。 */
class RiskAppInfraConfigTest {

    @Test
    void beans_shouldCreate() {
        RiskAppInfraConfig config = new RiskAppInfraConfig();

        RiskRuleRepositoryDomainRepository ruleRepository = mock(RiskRuleRepositoryDomainRepository.class);
        RiskEventRepositoryDomainRepository eventRepository = mock(RiskEventRepositoryDomainRepository.class);
        RiskEngineDomainService riskEngine = mock(RiskEngineDomainService.class);

        TestIo.input("config", "RiskAppInfraConfig");

        RiskAppService appService = config.riskAdminService(ruleRepository);
        TestIo.output("riskAppServiceNotNull", appService != null);
        assertNotNull(appService);

        RiskEventQueryAppService eventQueryService = config.riskEventQueryService(eventRepository);
        TestIo.output("riskEventQueryServiceNotNull", eventQueryService != null);
        assertNotNull(eventQueryService);

        RiskJudgeAppService judgeService = config.riskJudgeService(riskEngine, eventRepository);
        TestIo.output("riskJudgeServiceNotNull", judgeService != null);
        assertNotNull(judgeService);

        RiskCaptchaAppService captchaService = config.riskCaptchaService();
        TestIo.output("riskCaptchaServiceNotNull", captchaService != null);
        assertNotNull(captchaService);
    }

}
