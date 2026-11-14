package com.drizzlepal.domains.schedule.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.apache.dubbo.config.spring.ReferenceBean;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.tag.api.TagRpcApi;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/** ScheduleDubboInfraConfig 单元测试。 */
class ScheduleDubboInfraConfigTest {

    @Test
    void authApiService_shouldReturnReferenceBean() {
        ScheduleDubboInfraConfig config = new ScheduleDubboInfraConfig();
        TestIo.input("configClass", ScheduleDubboInfraConfig.class.getName());
        ReferenceBean<AuthRpcApi> bean = config.authApiService();
        TestIo.output("beanNotNull", bean != null);
        assertNotNull(bean);
    }

    @Test
    void tagApiService_shouldReturnReferenceBean() {
        ScheduleDubboInfraConfig config = new ScheduleDubboInfraConfig();
        TestIo.input("configClass", ScheduleDubboInfraConfig.class.getName());
        ReferenceBean<TagRpcApi> bean = config.tagApiService();
        TestIo.output("beanNotNull", bean != null);
        assertNotNull(bean);
    }

}
