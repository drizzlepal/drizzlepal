package com.drizzlepal.domains.risk.infrastructure.config;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import org.springdoc.core.models.GroupedOpenApi;

/** RiskSpringDocInfraConfig 单元测试：覆盖构造函数与分组 OpenAPI Bean 方法。 */
class RiskSpringDocInfraConfigTest {

    @Test
    void config_andGroupedOpenApi_shouldCreate() {
        TestIo.input("group", "risk");
        TestIo.input("basePackage", "com.drizzlepal.domains.risk");

        RiskSpringDocInfraConfig config = new RiskSpringDocInfraConfig();
        TestIo.output("configNotNull", config != null);

        GroupedOpenApi groupedOpenApi = config.riskGroupedOpenApi();
        TestIo.output("groupedOpenApiNotNull", groupedOpenApi != null);

        org.junit.jupiter.api.Assertions.assertNotNull(config);
        org.junit.jupiter.api.Assertions.assertNotNull(groupedOpenApi);
    }

}
