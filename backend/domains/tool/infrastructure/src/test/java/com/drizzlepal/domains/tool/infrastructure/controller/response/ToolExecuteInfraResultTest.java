package com.drizzlepal.domains.tool.infrastructure.controller.response;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** ToolExecuteInfraResult 构造与 getter/setter 测试。 */
class ToolExecuteInfraResultTest {

    @Test
    void allArgs_and_setters() {
        Map<String, Object> result = new HashMap<>();
        result.put("a", 1);

        TestIo.input("code", "bmi");
        ToolExecuteInfraResult res = new ToolExecuteInfraResult("bmi", result);
        TestIo.output("code", res.getCode());
        Assertions.assertEquals("bmi", res.getCode());
        Assertions.assertEquals(result, res.getResult());

        TestIo.input("newCode", "hash");
        res.setCode("hash");
        TestIo.output("code", res.getCode());
        Assertions.assertEquals("hash", res.getCode());

        Map<String, Object> newResult = new HashMap<>();
        newResult.put("b", 2);
        TestIo.input("newResult", newResult);
        res.setResult(newResult);
        TestIo.output("result", res.getResult());
        Assertions.assertEquals(newResult, res.getResult());
    }

    @Test
    void defaultConstructor() {
        TestIo.input("call", "defaultConstructor");
        ToolExecuteInfraResult res = new ToolExecuteInfraResult();
        TestIo.output("codeNull", res.getCode() == null);
        TestIo.output("resultNull", res.getResult() == null);
        Assertions.assertNull(res.getCode());
        Assertions.assertNull(res.getResult());
    }
}
