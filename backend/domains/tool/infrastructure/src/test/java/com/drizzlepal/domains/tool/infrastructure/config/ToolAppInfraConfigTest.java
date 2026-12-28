package com.drizzlepal.domains.tool.infrastructure.config;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.application.port.BuiltInEntityDeleteGuardAppPort;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.tool.application.port.ToolAuthorizationAppPort;
import com.drizzlepal.domains.tool.application.port.ToolExecutionAppPort;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.tool.domain.repository.ToolRepositoryDomainRepository;

/** ToolAppInfraConfig @Bean 装配测试。 */
class ToolAppInfraConfigTest {

    @Test
    void toolService_and_toolAdminService_beans_created() {
        ToolAppInfraConfig config = new ToolAppInfraConfig();

        ToolRepositoryDomainRepository toolRepository = Mockito.mock(ToolRepositoryDomainRepository.class);
        ToolExecutionAppPort toolExecutionPort = Mockito.mock(ToolExecutionAppPort.class);
        TagQueryPortDomainPortStub tagQueryPort = new TagQueryPortDomainPortStub();
        ToolAuthorizationAppPort toolAuthorizationPort = Mockito.mock(ToolAuthorizationAppPort.class);
        DomainLogger domainLogger = Mockito.mock(DomainLogger.class);

        TestIo.input("bean", "toolService");
        Object toolService = config.toolService(toolRepository, toolExecutionPort, tagQueryPort);
        TestIo.output("toolService", toolService);
        Assertions.assertNotNull(toolService);

        TestIo.input("bean", "toolAdminService");
        Object toolAdminService = config.toolAdminService(toolRepository, domainLogger, tagQueryPort,
                toolAuthorizationPort, Mockito.mock(BuiltInEntityDeleteGuardAppPort.class));
        TestIo.output("toolAdminService", toolAdminService);
        Assertions.assertNotNull(toolAdminService);
    }

    /** TagQueryPortDomainPort 是接口，Mockito 也可，这里用 Stub 避免泛型干扰。 */
    static class TagQueryPortDomainPortStub
            implements com.drizzlepal.domains.tool.domain.port.TagQueryPortDomainPort {

        @Override
        public List<TagInfoDomainValueObj> findByIds(List<String> tagIds) {
            return List.of();
        }

        @Override
        public List<TagCategoryNodeDomainValueObj> findTagTree() {
            return List.of();
        }
    }
}
