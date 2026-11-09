package com.drizzlepal.combined.authshift.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import lombok.extern.slf4j.Slf4j;

/**
 * 组合微服务启动编排示例：auth 域 + medgo-shift 子域（号源排班）单进程部署。
 *
 * <p>
 * 扫描范围 {@code com.drizzlepal}：classpath 上只有这两个域的 infrastructure 模块，
 * 因此只会装配它们；两域各自注册 OpenAPI 分组、各自的 Mapper/控制器互不冲突。
 *
 * <p>
 * 跨域调用语义：auth 对 tag 的 Dubbo 消费、shift 对 staffing 的 Dubbo 消费在 microservice
 * profile 下照常经注册中心走远程调用（目标服务独立部署）； 两域之间不相干，无任何内部调用。
 */
@Slf4j
@EnableDubbo(scanBasePackages = "com.drizzlepal")
@SpringBootApplication(scanBasePackages = "com.drizzlepal")
public class AuthShiftBootstrap {

    /** 启动入口。 */
    public static void main(String[] args) {
        SpringApplication.run(AuthShiftBootstrap.class, args);
    }

}
