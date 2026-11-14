package com.drizzlepal.domains.tool.infrastructure.port;

import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** SQL 格式化执行器测试。 */
class SqlToolExecutorAppInfraPortTest {

    private final SqlToolExecutorAppInfraPort executor = new SqlToolExecutorAppInfraPort();

    @Test
    void format_simpleSelect() {
        Map<String, Object> params = java.util.Map.of("action", "format", "text",
                "select id, name from users where id = 1");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("result", result.get("result"));
        String formatted = (String) result.get("result");
        Assertions.assertTrue(formatted.contains("SELECT"));
        Assertions.assertTrue(formatted.contains("FROM"));
        Assertions.assertTrue(formatted.contains("WHERE"));
    }

    @Test
    void format_insertWithValues() {
        Map<String, Object> params = java.util.Map.of("action", "format", "text",
                "insert into users (name, age) values ('a', 10)");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("result", result.get("result"));
        Assertions.assertNotNull(result.get("result"));
    }

    @Test
    void minifyAction_returnsCompacted() {
        Map<String, Object> params = java.util.Map.of("action", "minify", "text", "select 1");
        TestIo.input("params", params);
        Map<String, Object> result = executor.execute(params);
        TestIo.output("result", result.get("result"));
        Assertions.assertNotNull(result.get("result"));
    }

    @Test
    void missingText_throws() {
        Map<String, Object> params = java.util.Map.of("action", "format");
        TestIo.input("params", params);
        org.junit.jupiter.api.Assertions.assertThrows(
                com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException.class,
                () -> executor.execute(params));
    }
}
