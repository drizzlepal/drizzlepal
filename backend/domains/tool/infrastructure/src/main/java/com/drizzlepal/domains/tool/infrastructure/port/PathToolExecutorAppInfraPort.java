package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** 路径 glob 匹配工具执行器：判断路径是否匹配 glob 模式，或列出匹配项。 */
@Component
public class PathToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    @Override
    public String code() {
        return "path-search";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String pattern = ExecutorParamsDomainInfraPort.requireStr(params, "pattern", "匹配模式");
        String path = ExecutorParamsDomainInfraPort.str(params, "path");
        String pathsRaw = ExecutorParamsDomainInfraPort.str(params, "paths");
        try {
            PathMatcher matcher = FileSystems.getDefault().getPathMatcher("glob:" + pattern);
            if (path != null && !path.isBlank()) {
                Path candidate = normalize(path);
                boolean matches = matcher.matches(candidate);
                return Map.of("matches", matches, "path", path, "pattern", pattern);
            }
            if (pathsRaw != null && !pathsRaw.isBlank()) {
                List<String> matched = new ArrayList<>();
                List<String> unmatched = new ArrayList<>();
                for (String line : pathsRaw.split("\\R")) {
                    if (line.isBlank()) {
                        continue;
                    }
                    String trimmed = line.trim();
                    if (matcher.matches(normalize(trimmed))) {
                        matched.add(trimmed);
                    } else {
                        unmatched.add(trimmed);
                    }
                }
                return Map.of("matches", !matched.isEmpty(), "matched", matched, "unmatched", unmatched, "pattern",
                        pattern);
            }
            throw new ToolExecutionExceptionDomainException("请提供 path（单路径）或 paths（多路径）");
        } catch (ToolExecutionExceptionDomainException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ToolExecutionExceptionDomainException("路径匹配失败: " + ex.getMessage(), ex);
        }
    }

    private Path normalize(String path) {
        String cleaned = path.trim().replace('\\', '/');
        return Paths.get(cleaned);
    }

}
