package com.drizzlepal.domains.tool.infrastructure.controller.request;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

/** ToolExecuteInfraRequest 构造与 getter/setter 测试。 */
class ToolExecuteInfraRequestTest {

    @Test
    void allArgs_and_setters() {
        Map<String, Object> params = new HashMap<>();
        params.put("text", "hello");

        TestIo.input("code", "hash");
        ToolExecuteInfraRequest req = new ToolExecuteInfraRequest("hash", params);
        TestIo.output("code", req.getCode());
        TestIo.output("params", req.getParams());

        Assertions.assertEquals("hash", req.getCode());
        Assertions.assertEquals(params, req.getParams());

        TestIo.input("newCode", "base64");
        req.setCode("base64");
        TestIo.output("code", req.getCode());
        Assertions.assertEquals("base64", req.getCode());

        Map<String, Object> newParams = new HashMap<>();
        newParams.put("text", "world");
        TestIo.input("newParams", newParams);
        req.setParams(newParams);
        TestIo.output("params", req.getParams());
        Assertions.assertEquals(newParams, req.getParams());
    }

    @Test
    void defaultConstructor() {
        TestIo.input("call", "defaultConstructor");
        ToolExecuteInfraRequest req = new ToolExecuteInfraRequest();
        TestIo.output("codeNull", req.getCode() == null);
        TestIo.output("paramsNull", req.getParams() == null);
        Assertions.assertNull(req.getCode());
        Assertions.assertNull(req.getParams());
    }
}
