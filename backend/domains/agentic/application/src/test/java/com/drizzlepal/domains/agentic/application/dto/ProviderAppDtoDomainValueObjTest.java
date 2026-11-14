package com.drizzlepal.domains.agentic.application.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ProviderAppDtoDomainValueObjTest implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        UUID id = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
        LocalDateTime now = LocalDateTime.of(2026, 1, 1, 12, 0);
        ProviderAppDto dto = new ProviderAppDto(id, "OpenAI", "https://api.openai.com", "gpt-4",
                true, "admin", now, "admin", now);
        TestIo.input("id", id.toString());
        TestIo.output("name", dto.getName());
        assertEquals(id, dto.getId());
        assertEquals("OpenAI", dto.getName());
        assertEquals("https://api.openai.com", dto.getBaseUrl());
        assertEquals("gpt-4", dto.getDefaultModel());
        assertTrue(dto.getEnabled());
        assertEquals("admin", dto.getCreatedBy());
        assertEquals(now, dto.getCreatedAt());
        assertEquals("admin", dto.getUpdatedBy());
        assertEquals(now, dto.getUpdatedAt());
    }

}
