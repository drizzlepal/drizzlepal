package com.drizzlepal.domains.message.bootstrap;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 消息与评论微服务启动入口。 */
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.message")
@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.message")
public class MessageBootstrap {

    /** 启动消息与评论微服务。 */
    public static void main(String[] args) {
        SpringApplication.run(MessageBootstrap.class, args);
    }

}
