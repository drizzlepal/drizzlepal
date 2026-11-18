package com.drizzlepal.domains.auth.infrastructure.port;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import static org.junit.jupiter.api.Assertions.*;

class LoginIpWhitelistInfraPortTest implements InfrastructurePort {

    private final LoginIpWhitelistInfraPort port = new LoginIpWhitelistInfraPort();

    @Test
    void blankSpecShouldAllowEverything() {
        TestIo.input("spec", "");
        TestIo.output("blankAllows", port.isAllowed("203.0.113.9", ""));
        TestIo.output("nullAllows", port.isAllowed("203.0.113.9", null));
        assertTrue(port.isAllowed("203.0.113.9", ""));
        assertTrue(port.isAllowed("203.0.113.9", null));
        assertFalse(port.isConfigured(""));
        assertFalse(port.isConfigured("  "));
        assertFalse(port.isConfigured(null));
    }

    @Test
    void specShouldBeParsedAndCached() {
        TestIo.input("spec", "10.0.0.0/8, 127.0.0.1");
        TestIo.output("allowsLan", port.isAllowed("10.1.2.3", "10.0.0.0/8, 127.0.0.1"));
        TestIo.output("allowsLoopback", port.isAllowed("127.0.0.1", "10.0.0.0/8, 127.0.0.1"));
        TestIo.output("deniesPublic", port.isAllowed("203.0.113.9", "10.0.0.0/8, 127.0.0.1"));
        assertTrue(port.isConfigured("10.0.0.0/8, 127.0.0.1"));
        assertTrue(port.isAllowed("10.1.2.3", "10.0.0.0/8, 127.0.0.1"));
        assertTrue(port.isAllowed("127.0.0.1", "10.0.0.0/8, 127.0.0.1"));
        assertFalse(port.isAllowed("203.0.113.9", "10.0.0.0/8, 127.0.0.1"));
        // 同一文本复用缓存，结果稳定
        assertFalse(port.isAllowed("203.0.113.9", "10.0.0.0/8, 127.0.0.1"));
    }

    @Test
    void unparsableSpecShouldDenyInsteadOfFailingOpen() {
        TestIo.input("spec", "not-an-ip");
        TestIo.output("denies", port.isAllowed("203.0.113.9", "not-an-ip"));
        assertFalse(port.isConfigured("not-an-ip"));
        assertFalse(port.isAllowed("203.0.113.9", "not-an-ip"));
    }

}
