package com.drizzlepal.domains.content.infrastructure.config;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.infrastructure.config.DubboReferenceBeanBuilders;
import com.drizzlepal.domains.content.infrastructure.dubbo.mock.TagRpcApiMock;

import org.apache.dubbo.config.spring.ReferenceBean;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * ContentDubboInfraConfig 单元测试：直接实例化配置类并调用 @Bean 工厂方法，验证
 * ReferenceBean 已创建。
 */
class ContentDubboInfraConfigTest {

    @Test
    void authApiService_shouldBuildReference() {
        ContentDubboInfraConfig config = new ContentDubboInfraConfig();

        TestIo.input("interface", "AuthRpcApi");
        ReferenceBean<?> bean = config.authApiService();
        TestIo.output("notNull", bean != null);

        assertNotNull(bean);
    }

    @Test
    void tagApiService_shouldBuildReference() {
        ContentDubboInfraConfig config = new ContentDubboInfraConfig();

        TestIo.input("interface", "TagRpcApi");
        ReferenceBean<?> bean = config.tagApiService();
        TestIo.output("notNull", bean != null);

        assertNotNull(bean);
    }

    @Test
    void dubboReferenceBeanBuilders_ref_shouldBuildReference() {
        TestIo.input("timeoutMs", 1500);
        TestIo.input("retries", 1);
        TestIo.input("cluster", "failover");
        ReferenceBean<String> bean = DubboReferenceBeanBuilders.ref(String.class, 1500, 1, "failover");
        TestIo.output("notNull", bean != null);

        assertNotNull(bean);
    }

    @Test
    void dubboReferenceBeanBuilders_refWithMock_shouldBuildReference() {
        TestIo.input("mock", TagRpcApiMock.class.getName());
        ReferenceBean<String> bean = DubboReferenceBeanBuilders.ref(String.class, 1500, 2, "failover",
                TagRpcApiMock.class.getName());
        TestIo.output("notNull", bean != null);

        assertNotNull(bean);
    }
}
