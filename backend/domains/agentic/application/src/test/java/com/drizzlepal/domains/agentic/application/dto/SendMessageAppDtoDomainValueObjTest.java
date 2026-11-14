package com.drizzlepal.domains.agentic.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SendMessageAppDtoDomainValueObjTest implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        SendMessageAppDto dto = new SendMessageAppDto("s-1", "p-1", "gpt-4", "你好", "user-1");
        TestIo.input("sessionId", "s-1");
        TestIo.output("content", dto.getContent());
        assertEquals("s-1", dto.getSessionId());
        assertEquals("p-1", dto.getProviderId());
        assertEquals("gpt-4", dto.getModel());
        assertEquals("你好", dto.getContent());
        assertEquals("user-1", dto.getUserId());
    }

}
