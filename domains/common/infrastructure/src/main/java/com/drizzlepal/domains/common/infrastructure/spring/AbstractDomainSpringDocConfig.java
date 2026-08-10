package com.drizzlepal.domains.common.infrastructure.spring;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.boot.web.server.WebServer;
import org.springframework.context.event.EventListener;

import lombok.extern.slf4j.Slf4j;

/**
 * Springdoc OpenAPI 分组配置抽象基类：各业务域继承后仅需提供本域分组名与扫描包， 并注册自身的
 * {@code GroupedOpenApi} Bean，应用就绪后打印本域两份文档访问地址由基类统一处理。
 */
@Slf4j
public abstract class AbstractDomainSpringDocConfig {

    private final String domainGroup;

    private final String basePackage;

    /** 网关监听端口（与 gateway 服务共用 {@code GATEWAY_SERVER_PORT} 环境变量）。 */
    @Value("${GATEWAY_SERVER_PORT:8088}")
    private int gatewayPort;

    protected AbstractDomainSpringDocConfig(String domainGroup, String basePackage) {
        this.domainGroup = domainGroup;
        this.basePackage = basePackage;
    }

    /** 本域 OpenAPI 分组名（Swagger UI 分组标识，同时用于 JSON 路径）。 */
    protected String domainGroup() {
        return domainGroup;
    }

    /** 本域 OpenAPI 扫描的包前缀。 */
    protected String basePackage() {
        return basePackage;
    }

    @EventListener
    public void printOpenApiUrls(ApplicationReadyEvent event) {
        if (!(event.getApplicationContext() instanceof WebServerApplicationContext context)) {
            return;
        }
        WebServer webServer = context.getWebServer();
        if (webServer == null) {
            return;
        }
        String baseUrl = "http://localhost:" + webServer.getPort();
        String gatewayBaseUrl = "http://localhost:" + gatewayPort;
        String docsPrefix = "/docs/" + domainGroup;
        log.info("[{}] OpenAPI 文档已就绪：", domainGroup);
        log.info("[{}] Swagger UI（交互调试界面）：{}{}/swagger-ui/index.html", domainGroup, baseUrl, docsPrefix);
        log.info("[{}] OpenAPI JSON（机器可读接口定义）：{}{}/v3/api-docs/{}", domainGroup, baseUrl, docsPrefix, domainGroup);
        log.info("[{}] 网关入口 Swagger UI（经 gateway 代理）：{}{}/swagger-ui/index.html", domainGroup, gatewayBaseUrl,
                docsPrefix);
        log.info("[{}] 网关入口 OpenAPI JSON（经 gateway 代理）：{}{}/v3/api-docs/{}", domainGroup, gatewayBaseUrl, docsPrefix,
                domainGroup);
    }

}
