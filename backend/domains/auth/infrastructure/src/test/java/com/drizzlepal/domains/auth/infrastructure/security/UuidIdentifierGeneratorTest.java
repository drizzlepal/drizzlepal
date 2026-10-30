package com.drizzlepal.domains.auth.infrastructure.security;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.infrastructure.port.UuidIdentifierGeneratorInfraPort;

class UuidIdentifierGeneratorTest {

    private final UuidIdentifierGeneratorInfraPort generator = new UuidIdentifierGeneratorInfraPort();

    @Test
    void generate_shouldReturnNonEmptyString() {
        String id = generator.generate();
        TestIo.output("id", id);
        assertNotNull(id);
        assertFalse(id.isEmpty());
    }

    @Test
    void generate_shouldReturnStringWithoutDashes() {
        String id = generator.generate();
        TestIo.output("id", id);
        assertFalse(id.contains("-"));
    }

    @Test
    void generate_shouldReturn32Characters() {
        String id = generator.generate();
        TestIo.output("id", id);
        assertEquals(32, id.length());
    }

    @Test
    void generate_shouldReturnUniqueValues() {
        String id1 = generator.generate();
        String id2 = generator.generate();
        TestIo.output("id1", id1);
        TestIo.output("id2", id2);
        assertNotEquals(id1, id2);
    }

}
