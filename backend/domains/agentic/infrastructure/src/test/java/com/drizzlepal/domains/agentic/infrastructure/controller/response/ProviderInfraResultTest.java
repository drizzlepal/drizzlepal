package com.drizzlepal.domains.agentic.infrastructure.controller.response;

import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ProviderInfraResultTest {

    @Test
    void constructor_and_setters_shouldRoundTrip() {
        UUID id = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.of(2026, 8, 12, 10, 0);

        TestIo.input("id", id.toString());
        ProviderInfraResult result = new ProviderInfraResult();
        TestIo.output("idNull", result.getId() == null);

        assertNull(result.getId());
        assertNull(result.getName());
        assertNull(result.getBaseUrl());
        assertNull(result.getDefaultModel());
        assertNull(result.getEnabled());

        result.setId(id);
        result.setName("提供商名");
        result.setBaseUrl("http://base");
        result.setDefaultModel("gpt-4");
        result.setEnabled(true);
        result.setCreatedBy("admin");
        result.setCreatedAt(now);
        result.setUpdatedBy("admin");
        result.setUpdatedAt(now);
        TestIo.output("id", result.getId().toString());

        assertEquals(id, result.getId());
        assertEquals("提供商名", result.getName());
        assertEquals("http://base", result.getBaseUrl());
        assertEquals("gpt-4", result.getDefaultModel());
        assertEquals(Boolean.TRUE, result.getEnabled());
        assertEquals("admin", result.getCreatedBy());
        assertEquals(now, result.getCreatedAt());
        assertEquals("admin", result.getUpdatedBy());
        assertEquals(now, result.getUpdatedAt());
    }

}
