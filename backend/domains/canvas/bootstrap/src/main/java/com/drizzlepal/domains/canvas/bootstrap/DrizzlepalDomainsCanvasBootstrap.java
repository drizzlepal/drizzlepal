package com.drizzlepal.domains.canvas.bootstrap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 无限画布域独立启动入口（单体形态经根 bootstrap 合并）。 */
@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.canvas")
public class DrizzlepalDomainsCanvasBootstrap {

    /**
     * 启动入口。
     *
     * @param args 启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(DrizzlepalDomainsCanvasBootstrap.class, args);
    }

}
