package com.drizzlepal.domains.risk.infrastructure.config;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.risk.domain.repository.RiskBlacklistRepositoryDomainRepository;
import com.drizzlepal.domains.risk.domain.repository.RiskRuleRepositoryDomainRepository;
import com.drizzlepal.domains.risk.domain.repository.RiskWhitelistRepositoryDomainRepository;
import com.drizzlepal.domains.risk.domain.service.RiskEngineDomainService;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistQueryDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleQueryDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistQueryDomainValueObj;

/** RiskEngineInfraConfig 单元测试：覆盖 riskEngine @Bean 方法。 */
class RiskEngineInfraConfigTest {

    @Test
    void riskEngine_shouldCreate() {
        RiskEngineInfraConfig config = new RiskEngineInfraConfig();

        RiskRuleRepositoryDomainRepository ruleRepository = mock(RiskRuleRepositoryDomainRepository.class);
        RiskWhitelistRepositoryDomainRepository whitelistRepository = mock(RiskWhitelistRepositoryDomainRepository.class);
        RiskBlacklistRepositoryDomainRepository blacklistRepository = mock(RiskBlacklistRepositoryDomainRepository.class);

        PageResult<RiskRuleDomainValueObj> rulePage = new PageResult<>(java.util.List.of(), 0, 1, 10000);
        PageResult<RiskWhitelistDomainValueObj> wlPage = new PageResult<>(java.util.List.of(), 0, 1, 10000);
        PageResult<RiskBlacklistDomainValueObj> blPage = new PageResult<>(java.util.List.of(), 0, 1, 10000);
        when(ruleRepository.page(any(RiskRuleQueryDomainValueObj.class))).thenReturn(rulePage);
        when(whitelistRepository.page(any(RiskWhitelistQueryDomainValueObj.class))).thenReturn(wlPage);
        when(blacklistRepository.page(any(RiskBlacklistQueryDomainValueObj.class))).thenReturn(blPage);

        TestIo.input("config", "RiskEngineInfraConfig");

        RiskEngineDomainService engine = config.riskEngine(ruleRepository, whitelistRepository, blacklistRepository);
        TestIo.output("riskEngineNotNull", engine != null);
        assertNotNull(engine);
    }

}
