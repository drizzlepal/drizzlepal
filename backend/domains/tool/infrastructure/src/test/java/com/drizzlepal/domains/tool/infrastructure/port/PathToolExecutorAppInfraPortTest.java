package com.drizzlepal.domains.tool.infrastructure.port;

import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** 路径 glob 匹配执行器测试。 */
class PathToolExecutorAppInfraPortTest {

    private final PathToolExecutorAppInfraPort executor = new PathToolExecutorAppInfraPort();

    @Test
    void singlePath_matches() {
        Map<String, Object> params = java.util.Map.of("action", "path-search", "pattern", "**/*.java", "path",
                "src/main/Foo.java");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("matches", result.get("matches"));
        Assertions.assertTrue((Boolean) result.get("matches"));
    }

    @Test
    void singlePath_notMatches() {
        Map<String, Object> params = java.util.Map.of("action", "path-search", "pattern", "*.java", "path",
                "src/main/Foo.txt");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("matches", result.get("matches"));
        Assertions.assertFalse((Boolean) result.get("matches"));
    }

    @Test
    void multiplePaths_splitMatchedUnmatched() {
        Map<String, Object> params = java.util.Map.of("action", "path-search", "pattern", "*.java", "paths",
                "a.java\nb.txt\nc.java");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("matched", result.get("matched"));
        TestIo.output("unmatched", result.get("unmatched"));
        Assertions.assertEquals(2, ((java.util.List<?>) result.get("matched")).size());
        Assertions.assertEquals(1, ((java.util.List<?>) result.get("unmatched")).size());
    }

    @Test
    void missingPathAndPaths_throws() {
        Map<String, Object> params = java.util.Map.of("action", "path-search", "pattern", "*.java");
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("请提供 path"));
    }

    @Test
    void missingPattern_throws() {
        Map<String, Object> params = java.util.Map.of("action", "path-search", "path", "a.java");
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("匹配模式不能为空"));
    }

    @Test
    void invalidGlob_wrapped() {
        Map<String, Object> params = java.util.Map.of("action", "path-search", "pattern", "[", "path", "a.java");
        TestIo.input("params", params);
        ToolExecutionExceptionDomainException ex = Assertions.assertThrows(
                ToolExecutionExceptionDomainException.class, () -> executor.execute(params));
        TestIo.output("message", ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("路径匹配失败"));
    }
}
