package com.drizzlepal.domains.common.infrastructure.spring;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.boot.web.server.WebServer;
import org.springframework.context.event.EventListener;
import org.springframework.context.annotation.Bean;
import org.springdoc.core.customizers.GlobalOpenApiCustomizer;

import lombok.extern.slf4j.Slf4j;

import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

/**
 * Springdoc OpenAPI 分组配置抽象基类：各业务域继承后仅需提供本域分组名与扫描包， 并注册自身的
 * {@code GroupedOpenApi} Bean，应用就绪后打印本域两份文档访问地址由基类统一处理。
 */
@Slf4j
public abstract class AbstractDomainSpringDocConfig extends AbstractInfrastructureConfig {

    private final String domainGroup;

    private final String basePackage;

    /** 网关监听端口（与 gateway 服务共用 {@code GATEWAY_SERVER_PORT} 环境变量）。 */
    @Value("${GATEWAY_SERVER_PORT:9000}")
    private int gatewayPort;

    /** springdoc OpenAPI JSON 基础路径（实际生效值，分组 JSON 为其下级 {@code /{group}}）。 */
    @Value("${springdoc.api-docs.path:/v3/api-docs}")
    private String apiDocsPath;

    /** springdoc Swagger UI 入口路径（实际生效值，访问后 302 到 index.html）。 */
    @Value("${springdoc.swagger-ui.path:/swagger-ui.html}")
    private String swaggerUiPath;

    /** 文档中用于 Try it out 的统一网关地址，可通过环境变量覆盖为局域网地址或生产域名。 */
    @Value("${DRIZZLEPAL_OPENAPI_SERVER_URL:http://localhost:${GATEWAY_SERVER_PORT:9000}}")
    private String openApiServerUrl;

    /**
     * 构造 Springdoc OpenAPI 分组配置。
     *
     * @param domainGroup
     *        本域 OpenAPI 分组名
     * @param basePackage
     *        本域扫描的包前缀
     */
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

    /**
     * 本域 OpenAPI 自定义器：填充标题与网关入口地址。
     *
     * @return 全局 OpenAPI 自定义器
     */
    @Bean
    public GlobalOpenApiCustomizer domainOpenApiCustomizer() {
        return openApi -> {
            if (openApi.getInfo() == null) {
                openApi.setInfo(new io.swagger.v3.oas.models.info.Info().title(domainGroup + " API").version("v1"));
            }
            openApi.setServers(java.util.List
                    .of(new io.swagger.v3.oas.models.servers.Server().url(openApiServerUrl).description("网关入口")));
        };
    }

    /**
     * 应用就绪后打印本域 OpenAPI 文档访问地址。地址一律由实际生效的 springdoc 配置推导：
     * JSON 为 {@code {springdoc.api-docs.path}/{group}}、UI 为 {@code {springdoc.swagger-ui.path}}，
     * 因此单体（默认路径）与微服务（{@code /docs/<域>} 前缀）两种形态下打印的都是真实可访问地址；
     * 网关入口仅在本服务端口与网关端口不同（即独立网关存在）时打印。
     *
     * @param event
     *        应用就绪事件
     */
    @EventListener
    public void printOpenApiUrls(ApplicationReadyEvent event) {
        if (!(event.getApplicationContext() instanceof WebServerApplicationContext context)) {
            return;
        }
        WebServer webServer = context.getWebServer();
        if (webServer == null) {
            return;
        }
        int serverPort = webServer.getPort();
        String baseUrl = "http://localhost:" + serverPort;
        String jsonPath = apiDocsPath + "/" + domainGroup;
        log.info("[{}] OpenAPI 文档已就绪：", domainGroup);
        log.info("[{}] Swagger UI（交互调试界面）：{}{}", domainGroup, baseUrl, swaggerUiPath);
        log.info("[{}] OpenAPI JSON（机器可读接口定义）：{}{}", domainGroup, baseUrl, jsonPath);
        if (gatewayPort != serverPort) {
            String gatewayBaseUrl = "http://localhost:" + gatewayPort;
            log.info("[{}] 网关入口 Swagger UI（经 gateway 代理）：{}{}", domainGroup, gatewayBaseUrl, swaggerUiPath);
            log.info("[{}] 网关入口 OpenAPI JSON（经 gateway 代理）：{}{}", domainGroup, gatewayBaseUrl, jsonPath);
        }
    }

}
