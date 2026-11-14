package com.drizzlepal.domains.medgo.registration.infrastructure.controller;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;

/** 挂号基础设施 Web 切片测试的最小 Spring 上下文：扫描本域控制器包，两个控制器的缺失依赖由各测试类的
 * {@code @MockitoBean} 提供。 */
@SpringBootConfiguration
@ComponentScan(basePackages = "com.drizzlepal.domains.medgo.registration.infrastructure.controller")
@EnableAutoConfiguration
public class TestRegistrationInfraApplication {

}
