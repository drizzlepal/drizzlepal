package com.drizzlepal.bootstrap;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 单体形态的分组文档路由：对齐微服务形态的 {@code /docs/<域>} 地址约定，让每个 definition 拥有独立路由。
 * UI 路由 302 到统一 Swagger UI 并以 {@code urls.primaryName} 预选对应分组；JSON 路由转发到 springdoc
 * 分组端点；未知分组抛 {@link NoResourceFoundException}（经全局异常处理器返回 404）。仅装配于 bootstrap
 * （单体聚合）；微服务各进程原生挂载 {@code /docs/<域>}，不会包含本控制器。
 */
@Controller
public class MonolithDocsRouteController {

    private final Set<String> groups;

    public MonolithDocsRouteController(List<GroupedOpenApi> groupedOpenApis) {
        this.groups = groupedOpenApis.stream().map(GroupedOpenApi::getGroup).collect(Collectors.toUnmodifiableSet());
    }

    /**
     * 分组 Swagger UI 入口：302 到统一 UI 并预选该分组。
     *
     * @param group
     *        OpenAPI 分组名
     * @return 重定向视图
     * @throws NoResourceFoundException
     *         分组不存在
     */
    @GetMapping("/docs/{group}/swagger-ui.html")
    public String swaggerUi(@PathVariable String group) throws NoResourceFoundException {
        requireGroup(group);
        return "redirect:/swagger-ui/index.html?urls.primaryName=" + group;
    }

    /**
     * 分组 OpenAPI JSON 入口：转发到 springdoc 分组端点。
     *
     * @param group
     *        OpenAPI 分组名
     * @return 转发视图
     * @throws NoResourceFoundException
     *         分组不存在
     */
    @GetMapping("/docs/{group}/v3/api-docs")
    public String apiDocs(@PathVariable String group) throws NoResourceFoundException {
        requireGroup(group);
        return "forward:/v3/api-docs/" + group;
    }

    private void requireGroup(String group) throws NoResourceFoundException {
        if (!groups.contains(group)) {
            throw new NoResourceFoundException(HttpMethod.GET, "/docs/" + group);
        }
    }

}
