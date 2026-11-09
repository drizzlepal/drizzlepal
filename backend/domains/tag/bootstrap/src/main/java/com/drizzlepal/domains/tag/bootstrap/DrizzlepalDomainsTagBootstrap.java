package com.drizzlepal.domains.tag.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.tag")
@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.tag")
public class DrizzlepalDomainsTagBootstrap {

    /** 启动入口。 */
    public static void main(String[] args) {
        SpringApplication.run(DrizzlepalDomainsTagBootstrap.class, args);
    }

}
