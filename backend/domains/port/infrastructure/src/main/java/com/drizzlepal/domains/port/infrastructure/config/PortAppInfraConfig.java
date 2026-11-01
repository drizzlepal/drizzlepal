package com.drizzlepal.domains.port.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.application.port.TransactionPort;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.port.application.port.PortTypeRegistryAppPort;
import com.drizzlepal.domains.port.application.service.PortAppService;
import com.drizzlepal.domains.port.application.service.PortAppServiceImpl;
import com.drizzlepal.domains.port.domain.repository.PortRepositoryDomainRepository;

/** 端口应用装配配置。 */
@Configuration
public class PortAppInfraConfig implements InfrastructureConfig {

    /**
     * 装配端口应用服务（供 Controller 注入）。
     *
     * @param portRepository
     *        端口仓储
     * @param portTypeRegistry
     *        端口类型注册表端口
     * @param transactionPort
     *        事务端口
     * @return 端口应用服务
     */
    @Bean
    public PortAppService portAppService(PortRepositoryDomainRepository portRepository,
            PortTypeRegistryAppPort portTypeRegistry, TransactionPort transactionPort) {
        return new PortAppServiceImpl(portRepository, portTypeRegistry, transactionPort);
    }

}
