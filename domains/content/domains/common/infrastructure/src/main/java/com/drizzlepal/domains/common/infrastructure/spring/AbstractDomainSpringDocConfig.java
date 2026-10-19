package com.drizzlepal.domains.common.infrastructure.spring;

import java.util.List;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.boot.web.server.WebServer;
import org.springframework.context.event.EventListener;
import org.springframework.util.AntPathMatcher;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

import lombok.extern.slf4j.Slf4j;

import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

/**
 * Springdoc OpenAPI 分组配置抽象基类：各业务域继承后仅需提供本域分组名与扫描包， 并注册自身的
 * {@code GroupedOpenApi} Bean，应用就绪后打印本域两份文档访问地址由基类统一处理。
 */
@Slf4j
public abstract class AbstractDomainSpringDocConfig extends AbstractInfrastructureConfig {

    /** OpenAPI 安全方案名称（HTTP Bearer JWT），Swagger UI 的 Authorize 按钮对应此方案。 */
    private static final String BEARER_SECURITY_SCHEME = "bearerAuth";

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

    /** 是否暴露 OpenAPI JSON（{@code springdoc.api-docs.enabled}，false 时 JSON 端点关闭且不打印其地址日志）。 */
    @Value("${springdoc.api-docs.enabled:true}")
    private boolean apiDocsEnabled;

    /** 是否暴露 Swagger UI（{@code springdoc.swagger-ui.enabled}，false 时 UI 端点关闭且不打印其地址日志）。 */
    @Value("${springdoc.swagger-ui.enabled:true}")
    private boolean swaggerUiEnabled;

    /**
     * 分组直达文档路由前缀（如 {@code /drizzlepal/apidoc}，bootstrap 单体经 MonolithDocsRouteController
     * 提供并设置；非空时启动日志额外打印 {@code {prefix}/{group}/swagger} 分组直达地址）。
     * 该命名空间与 springdoc 原生 {@code /swagger-ui}、{@code /v3/api-docs} 完全隔离，互不干扰。
     */
    @Value("${drizzlepal.openapi.group-docs-prefix:}")
    private String groupDocsPrefix;

    /** 文档中用于 Try it out 的统一网关地址，可通过环境变量覆盖为局域网地址或生产域名。 */
    @Value("${DRIZZLEPAL_OPENAPI_SERVER_URL:http://localhost:${GATEWAY_SERVER_PORT:9000}}")
    private String openApiServerUrl;

    /**
     * 匿名访问路径（Ant 风格，逗号分隔）：这些接口不要求认证头，文档中不标记安全要求（如登录、刷新令牌）。
     */
    @Value("${drizzlepal.openapi.anonymous-paths:/api/auth/login,/api/auth/refresh}")
    private List<String> anonymousPaths;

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
     * 本域 OpenAPI 自定义器：填充标题、网关入口地址与 Bearer JWT 安全方案（UI 出现 Authorize 按钮，
     * Try it out 自动携带 {@code Authorization: Bearer <accessToken>}）。仅供各域以
     * {@code GroupedOpenApi.Builder#addOpenApiCustomizer} 挂到**本域分组**上，不得注册为全局 Bean——
     * 多域整合（单体）时若各域声明同名全局 Bean 会因 bean 覆盖只剩一个，导致分组信息无法区分。
     *
     * @return 本域分组的 OpenAPI 自定义器
     */
    protected OpenApiCustomizer domainOpenApiCustomizer() {
        return openApi -> {
            io.swagger.v3.oas.models.info.Info info = openApi.getInfo();
            if (info == null) {
                info = new io.swagger.v3.oas.models.info.Info();
                openApi.setInfo(info);
            }
            // 标题确定性设置为 "<分组> API"：springdoc 会预填默认 Info（title=OpenAPI definition），
            // 只在 info==null 时设置会导致多分组标题无法区分
            info.setTitle(domainGroup + " API");
            if (info.getVersion() == null) {
                info.setVersion("v1");
            }
            openApi.setServers(List
                    .of(new io.swagger.v3.oas.models.servers.Server().url(openApiServerUrl).description("网关入口")));

            // 认证方案：HTTP Bearer（Swagger UI Authorize 按钮填 accessToken，请求自动带 Authorization 头）
            if (openApi.getComponents() == null) {
                openApi.setComponents(new Components());
            }
            openApi.getComponents().addSecuritySchemes(BEARER_SECURITY_SCHEME,
                    new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                            .description("填入登录接口返回的 accessToken，无需手动添加 Bearer 前缀"));
            openApi.setSecurity(List.of(new SecurityRequirement().addList(BEARER_SECURITY_SCHEME)));
            // 匿名路径豁免：security 必须显式置为空数组（null 会被视为继承根级要求），UI 上不显示锁
            AntPathMatcher pathMatcher = new AntPathMatcher();
            if (openApi.getPaths() != null) {
                openApi.getPaths().forEach((path, item) -> {
                    if (anonymousPaths.stream().anyMatch(pattern -> pathMatcher.match(pattern, path))) {
                        item.readOperations().forEach(operation -> operation.setSecurity(List.of()));
                    }
                });
            }
        };
    }

    /**
     * 应用就绪后打印本域 OpenAPI 文档访问地址。地址一律由实际生效的 springdoc 配置推导：
     * JSON 为 {@code {springdoc.api-docs.path}/{group}}、UI 为 {@code {springdoc.swagger-ui.path}}，
     * 因此单体（默认路径）与微服务（{@code /docs/<域>} 前缀）两种形态下打印的都是真实可访问地址；
     * 网关入口仅在本服务端口与网关端口不同（即独立网关存在）时打印。
     * 日志按 {@code springdoc.api-docs.enabled} / {@code springdoc.swagger-ui.enabled} 门控：
     * 对应能力关闭时不打印其地址；两者都关闭时不打印任何文档日志。
     *
     * @param event
     *        应用就绪事件
     */
    @EventListener
    public void printOpenApiUrls(ApplicationReadyEvent event) {
        if (!apiDocsEnabled && !swaggerUiEnabled) {
            return;
        }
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
        if (swaggerUiEnabled) {
            if (!groupDocsPrefix.isBlank()) {
                // 前缀统一为以 / 开头（格式串不再夹分隔符，避免拼出双斜杠）
                String prefix = groupDocsPrefix.startsWith("/") ? groupDocsPrefix : "/" + groupDocsPrefix;
                log.info("[{}] Swagger UI（本分组直达）：{}{}/{}/swagger", domainGroup, baseUrl, prefix, domainGroup);
            }
            log.info("[{}] Swagger UI（全部分组切换）：{}{}", domainGroup, baseUrl, swaggerUiPath);
        }
        if (apiDocsEnabled) {
            log.info("[{}] OpenAPI JSON（机器可读接口定义）：{}{}", domainGroup, baseUrl, jsonPath);
        }
        if (gatewayPort != serverPort) {
            String gatewayBaseUrl = "http://localhost:" + gatewayPort;
            if (swaggerUiEnabled) {
                log.info("[{}] 网关入口 Swagger UI（经 gateway 代理）：{}{}", domainGroup, gatewayBaseUrl, swaggerUiPath);
            }
            if (apiDocsEnabled) {
                log.info("[{}] 网关入口 OpenAPI JSON（经 gateway 代理）：{}{}", domainGroup, gatewayBaseUrl, jsonPath);
            }
        }
    }

}
