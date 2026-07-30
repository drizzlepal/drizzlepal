package com.drizzlepal.domains.auth.infrastructure.security;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class UuidIdentifierGeneratorTest {

    private final UuidIdentifierGenerator generator = new UuidIdentifierGenerator();

    @Test
    void generate_shouldReturnNonEmptyString() {
        String id = generator.generate();
        assertNotNull(id);
        assertFalse(id.isEmpty());
    }

    @Test
    void generate_shouldReturnStringWithoutDashes() {
        String id = generator.generate();
        assertFalse(id.contains("-"));
    }

    @Test
    void generate_shouldReturn32Characters() {
        String id = generator.generate();
        assertEquals(32, id.length());
    }

    @Test
    void generate_shouldReturnUniqueValues() {
        String id1 = generator.generate();
        String id2 = generator.generate();
        assertNotEquals(id1, id2);
    }

}
