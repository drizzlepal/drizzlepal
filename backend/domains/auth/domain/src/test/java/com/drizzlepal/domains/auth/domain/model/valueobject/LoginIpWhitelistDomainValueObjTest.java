package com.drizzlepal.domains.auth.domain.model.valueobject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import static org.junit.jupiter.api.Assertions.*;

class LoginIpWhitelistDomainValueObjTest implements DomainValueObject {

    @Test
    void emptySpecShouldAllowEveryIp() {
        TestIo.input("spec", "");
        LoginIpWhitelistDomainValueObj whitelist = LoginIpWhitelistDomainValueObj.parse("");
        TestIo.output("isEmpty", whitelist.isEmpty());
        TestIo.output("allowsForeignIp", whitelist.allows("203.0.113.9"));
        assertTrue(whitelist.isEmpty());
        assertTrue(whitelist.allows("203.0.113.9"));
        assertTrue(LoginIpWhitelistDomainValueObj.parse(null).allows("203.0.113.9"));
    }

    @Test
    void exactIpShouldOnlyAllowItself() {
        TestIo.input("spec", "192.168.1.10");
        LoginIpWhitelistDomainValueObj whitelist = LoginIpWhitelistDomainValueObj.parse("192.168.1.10");
        TestIo.output("hit", whitelist.allows("192.168.1.10"));
        TestIo.output("miss", whitelist.allows("192.168.1.11"));
        assertTrue(whitelist.allows("192.168.1.10"));
        assertFalse(whitelist.allows("192.168.1.11"));
        assertFalse(whitelist.allows("10.0.0.1"));
    }

    @Test
    void cidrShouldMatchWholeSubnet() {
        TestIo.input("spec", "10.0.0.0/8,192.168.50.0/24");
        LoginIpWhitelistDomainValueObj whitelist = LoginIpWhitelistDomainValueObj
                .parse("10.0.0.0/8,192.168.50.0/24");
        TestIo.output("insideA", whitelist.allows("10.20.30.40"));
        TestIo.output("insideB", whitelist.allows("192.168.50.7"));
        TestIo.output("outside", whitelist.allows("192.168.51.7"));
        assertTrue(whitelist.allows("10.20.30.40"));
        assertTrue(whitelist.allows("192.168.50.7"));
        assertFalse(whitelist.allows("192.168.51.7"));
        assertFalse(whitelist.allows("11.0.0.1"));
    }

    @Test
    void ipv4RangeShouldBeInclusive() {
        TestIo.input("spec", "172.16.0.1-172.16.0.5");
        LoginIpWhitelistDomainValueObj whitelist = LoginIpWhitelistDomainValueObj.parse("172.16.0.1-172.16.0.5");
        TestIo.output("start", whitelist.allows("172.16.0.1"));
        TestIo.output("end", whitelist.allows("172.16.0.5"));
        TestIo.output("beyond", whitelist.allows("172.16.0.6"));
        assertTrue(whitelist.allows("172.16.0.1"));
        assertTrue(whitelist.allows("172.16.0.5"));
        assertFalse(whitelist.allows("172.16.0.6"));
    }

    @Test
    void ipv6AndIpv4MappedShouldBeNormalized() {
        TestIo.input("spec", "2001:db8::/32,::ffff:192.168.9.9");
        LoginIpWhitelistDomainValueObj whitelist = LoginIpWhitelistDomainValueObj
                .parse("2001:db8::/32,::ffff:192.168.9.9");
        TestIo.output("v6", whitelist.allows("2001:db8::5"));
        TestIo.output("mapped", whitelist.allows("::ffff:192.168.9.9"));
        TestIo.output("mappedPlain", whitelist.allows("192.168.9.9"));
        assertTrue(whitelist.allows("2001:db8::5"));
        assertTrue(whitelist.allows("::ffff:192.168.9.9"));
        // IPv4-mapped 与纯 IPv4 视作同一地址
        assertTrue(whitelist.allows("192.168.9.9"));
        assertFalse(whitelist.allows("2001:db9::5"));
    }

    @Test
    void unknownClientIpShouldBeDeniedWhenWhitelistConfigured() {
        TestIo.input("spec", "127.0.0.1");
        LoginIpWhitelistDomainValueObj whitelist = LoginIpWhitelistDomainValueObj.parse("127.0.0.1");
        TestIo.output("nullIp", whitelist.allows(null));
        TestIo.output("blankIp", whitelist.allows("  "));
        TestIo.output("garbageIp", whitelist.allows("not-an-ip"));
        assertFalse(whitelist.allows(null));
        assertFalse(whitelist.allows("  "));
        assertFalse(whitelist.allows("not-an-ip"));
    }

    @Test
    void invalidEntriesShouldBeIgnoredAndChineseSeparatorsSupported() {
        TestIo.input("spec", "127.0.0.1，10.0.0.0/8；garbage");
        LoginIpWhitelistDomainValueObj whitelist = LoginIpWhitelistDomainValueObj
                .parse("127.0.0.1，10.0.0.0/8；garbage");
        TestIo.output("size", whitelist.size());
        TestIo.output("allowsLan", whitelist.allows("10.1.2.3"));
        assertEquals(2, whitelist.size());
        assertTrue(whitelist.allows("10.1.2.3"));
        assertFalse(whitelist.allows("203.0.113.1"));
    }

    @Test
    void unparsableNonBlankSpecShouldDenyEveryone() {
        TestIo.input("spec", "not-an-ip");
        LoginIpWhitelistDomainValueObj whitelist = LoginIpWhitelistDomainValueObj.parse("not-an-ip");
        TestIo.output("isEmpty", whitelist.isEmpty());
        TestIo.output("allowsAny", whitelist.allows("203.0.113.9"));
        assertTrue(whitelist.isEmpty());
        // 配了内容却一条都不认识：拒绝所有 IP，避免「写错配置就静默放开」
        assertFalse(whitelist.allows("203.0.113.9"));
        assertFalse(whitelist.allows("127.0.0.1"));
    }

    @Test
    void ipWithPortShouldStillMatch() {
        TestIo.input("spec", "192.168.1.10");
        TestIo.output("withPort", LoginIpWhitelistDomainValueObj.parse("192.168.1.10").allows("192.168.1.10:5678"));
        TestIo.output("bracketV6", LoginIpWhitelistDomainValueObj.parse("[::1]").allows("[::1]:8080"));
        assertTrue(LoginIpWhitelistDomainValueObj.parse("192.168.1.10").allows("192.168.1.10:5678"));
        assertTrue(LoginIpWhitelistDomainValueObj.parse("[::1]").allows("[::1]:8080"));
    }

}
