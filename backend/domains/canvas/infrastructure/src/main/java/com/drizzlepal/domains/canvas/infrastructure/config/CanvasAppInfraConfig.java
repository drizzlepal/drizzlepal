package com.drizzlepal.domains.canvas.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.canvas.application.service.CanvasAppService;
import com.drizzlepal.domains.canvas.application.service.CanvasAppServiceImpl;
import com.drizzlepal.domains.canvas.domain.port.CanvasStoragePortDomainPort;
import com.drizzlepal.domains.canvas.domain.repository.CanvasAssetRepositoryDomainRepository;
import com.drizzlepal.domains.canvas.domain.repository.CanvasRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/** 画布应用装配配置。 */
@Configuration
public class CanvasAppInfraConfig implements InfrastructureConfig {

    /**
     * 装配画布应用服务。
     *
     * @param canvasRepository 画布仓储
     * @param assetRepository  画布资产仓储
     * @param storagePort      画布对象存储端口
     * @param domainLogger     领域日志
     * @return 画布应用服务
     */
    @Bean
    public CanvasAppService canvasAppService(CanvasRepositoryDomainRepository canvasRepository,
            CanvasAssetRepositoryDomainRepository assetRepository, CanvasStoragePortDomainPort storagePort,
            DomainLogger domainLogger) {
        return new CanvasAppServiceImpl(canvasRepository, assetRepository, storagePort, domainLogger);
    }

}
