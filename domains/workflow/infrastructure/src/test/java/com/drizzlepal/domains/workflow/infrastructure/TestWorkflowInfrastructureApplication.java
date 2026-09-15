package com.drizzlepal.domains.workflow.infrastructure;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;

/**
 * @SpringBootTest 集成测试配置：启动全部自动配置（MyBatis-Plus / Liquibase / Web / 安全），
 *                 通过 @ComponentScan 发现 workflow infrastructure 下所有
 *                 bean（执行器、仓储、控制器等）。
 */
@SpringBootConfiguration
@ComponentScan(basePackages = "com.drizzlepal.domains.workflow.infrastructure")
@EnableAutoConfiguration
public class TestWorkflowInfrastructureApplication {

}