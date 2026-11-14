package com.drizzlepal.domains.tag.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.apache.dubbo.config.spring.ReferenceBean;

import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.AuthTagReferenceRpcApi;
import com.drizzlepal.domains.content.api.ContentTagReferenceRpcApi;
import com.drizzlepal.domains.schedule.api.ScheduleTagReferenceRpcApi;
import com.drizzlepal.domains.tool.api.ToolTagReferenceRpcApi;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagDubboInfraConfigTest {

    @Test
    void authApiService_shouldReturnReferenceBean() {
        TagDubboInfraConfig config = new TagDubboInfraConfig();
        ReferenceBean<AuthRpcApi> bean = config.authApiService();

        TestIo.input("beanName", "authApiService");
        TestIo.input("timeout", 1500);

        assertNotNull(bean);

        TestIo.output("referenceBeanCreated", true);
    }

    @Test
    void authTagReferenceApiService_shouldReturnReferenceBean() {
        TagDubboInfraConfig config = new TagDubboInfraConfig();
        ReferenceBean<AuthTagReferenceRpcApi> bean = config.authTagReferenceApiService();

        TestIo.input("beanName", "authTagReferenceApiService");
        TestIo.input("timeout", 2000);

        assertNotNull(bean);

        TestIo.output("referenceBeanCreated", true);
    }

    @Test
    void contentTagReferenceApiService_shouldReturnReferenceBean() {
        TagDubboInfraConfig config = new TagDubboInfraConfig();
        ReferenceBean<ContentTagReferenceRpcApi> bean = config.contentTagReferenceApiService();

        TestIo.input("beanName", "contentTagReferenceApiService");
        TestIo.input("timeout", 2000);

        assertNotNull(bean);

        TestIo.output("referenceBeanCreated", true);
    }

    @Test
    void scheduleTagReferenceApiService_shouldReturnReferenceBean() {
        TagDubboInfraConfig config = new TagDubboInfraConfig();
        ReferenceBean<ScheduleTagReferenceRpcApi> bean = config.scheduleTagReferenceApiService();

        TestIo.input("beanName", "scheduleTagReferenceApiService");
        TestIo.input("timeout", 2000);

        assertNotNull(bean);

        TestIo.output("referenceBeanCreated", true);
    }

    @Test
    void toolTagReferenceApiService_shouldReturnReferenceBean() {
        TagDubboInfraConfig config = new TagDubboInfraConfig();
        ReferenceBean<ToolTagReferenceRpcApi> bean = config.toolTagReferenceApiService();

        TestIo.input("beanName", "toolTagReferenceApiService");
        TestIo.input("timeout", 2000);

        assertNotNull(bean);

        TestIo.output("referenceBeanCreated", true);
    }
}
