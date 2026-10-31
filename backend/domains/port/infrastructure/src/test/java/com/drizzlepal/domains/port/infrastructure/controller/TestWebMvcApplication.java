package com.drizzlepal.domains.port.infrastructure.controller;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;

import com.drizzlepal.domains.port.application.service.PortAppService;

/** @WebMvcTest Web 层切片测试配置：扫描控制器包并提供 mock 应用服务 Bean。 */
@SpringBootConfiguration
@ComponentScan(basePackages = { "com.drizzlepal.domains.port.infrastructure.controller" })
@EnableAutoConfiguration
public class TestWebMvcApplication {

    /** 手动 @ComponentScan 不会注册 TypeExcludeFilter，控制器依赖需提供 mock Bean。 */
    @Bean
    public PortAppService portAppService() {
        return org.mockito.Mockito.mock(PortAppService.class);
    }

}
