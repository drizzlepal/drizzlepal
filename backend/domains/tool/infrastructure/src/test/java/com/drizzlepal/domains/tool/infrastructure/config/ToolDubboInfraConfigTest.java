package com.drizzlepal.domains.tool.infrastructure.config;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** ToolDubboInfraConfig Dubbo ReferenceBean 构建测试。 */
class ToolDubboInfraConfigTest {

    @Test
    void authAndTagReferenceBeans_built() {
        ToolDubboInfraConfig config = new ToolDubboInfraConfig();

        TestIo.input("bean", "authApiService");
        Object auth = config.authApiService();
        TestIo.output("auth", auth);
        Assertions.assertNotNull(auth);

        TestIo.input("bean", "tagApiService");
        Object tag = config.tagApiService();
        TestIo.output("tag", tag);
        Assertions.assertNotNull(tag);
    }
}
