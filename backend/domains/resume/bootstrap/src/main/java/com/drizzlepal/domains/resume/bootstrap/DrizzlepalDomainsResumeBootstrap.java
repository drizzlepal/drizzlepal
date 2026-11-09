package com.drizzlepal.domains.resume.bootstrap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 个人简历域独立启动入口（单体形态经根 bootstrap 合并，不注册 CI/Docker/Jenkins）。 */
@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.resume")
public class DrizzlepalDomainsResumeBootstrap {

    /** 启动入口。 */
    public static void main(String[] args) {
        SpringApplication.run(DrizzlepalDomainsResumeBootstrap.class, args);
    }

}
