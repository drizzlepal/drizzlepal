package com.drizzlepal.domains.canvas.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.springdoc.core.models.GroupedOpenApi;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.canvas.application.service.CanvasAppService;
import com.drizzlepal.domains.canvas.domain.port.CanvasStoragePortDomainPort;
import com.drizzlepal.domains.canvas.domain.repository.CanvasAssetRepositoryDomainRepository;
import com.drizzlepal.domains.canvas.domain.repository.CanvasRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

/** 画布基础设施配置单测：覆盖应用装配、Mapper 扫描与 OpenAPI 分组配置。 */
class CanvasInfraConfigTest {

    @Test
    void appConfig_shouldCreateCanvasAppService() {
        CanvasAppInfraConfig config = new CanvasAppInfraConfig();

        TestIo.input("config", "CanvasAppInfraConfig");
        CanvasAppService service = config.canvasAppService(mock(CanvasRepositoryDomainRepository.class),
                mock(CanvasAssetRepositoryDomainRepository.class), mock(CanvasStoragePortDomainPort.class),
                mock(DomainLogger.class));
        TestIo.output("serviceNotNull", service != null);
        assertNotNull(service);
    }

    @Test
    void mybatisPlusConfig_shouldInstantiate() {
        TestIo.input("class", "CanvasMybatisPlusInfraConfig");
        CanvasMybatisPlusInfraConfig config = new CanvasMybatisPlusInfraConfig();
        TestIo.output("configNotNull", config != null);
        assertNotNull(config);
    }

    @Test
    void springDocConfig_shouldCreateGroupedOpenApi() {
        TestIo.input("group", "canvas");
        CanvasSpringDocInfraConfig config = new CanvasSpringDocInfraConfig();
        TestIo.output("configNotNull", config != null);
        GroupedOpenApi groupedOpenApi = config.canvasGroupedOpenApi();
        TestIo.output("groupedOpenApiNotNull", groupedOpenApi != null);
        assertNotNull(config);
        assertNotNull(groupedOpenApi);
    }

}
