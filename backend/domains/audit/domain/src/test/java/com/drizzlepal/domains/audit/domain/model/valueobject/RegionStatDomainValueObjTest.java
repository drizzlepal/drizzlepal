package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RegionStatDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        RegionStatDomainValueObj stat = new RegionStatDomainValueObj("广东省", "广州市", 100, 50, 30, 5);
        TestIo.input("province", "广东省");
        TestIo.output("operationCount", stat.getOperationCount());
        assertEquals("广东省", stat.getProvince());
        assertEquals("广州市", stat.getCity());
        assertEquals(100, stat.getOperationCount());
        assertEquals(50, stat.getAuditCount());
        assertEquals(30, stat.getUniqueIpCount());
        assertEquals(5, stat.getErrorCount());
    }

    @Test
    void shouldSupportEqualsHashCodeAndToString() {
        RegionStatDomainValueObj stat = new RegionStatDomainValueObj("广东省", "广州市", 100, 50, 30, 5);
        RegionStatDomainValueObj same = new RegionStatDomainValueObj("广东省", "广州市", 100, 50, 30, 5);
        RegionStatDomainValueObj diff = new RegionStatDomainValueObj("广东省", "深圳市", 100, 50, 30, 5);
        TestIo.input("province", "广东省");
        TestIo.output("equalsSame", stat.equals(same));
        assertEquals(stat, same);
        assertEquals(stat.hashCode(), same.hashCode());
        assertNotEquals(stat, diff);
        assertTrue(stat.equals(stat));
        assertFalse(stat.equals(null));
        assertFalse(stat.equals("x"));
        assertNotNull(stat.toString());
    }

    @Test
    void shouldDetectDifferenceOnEachField() {
        RegionStatDomainValueObj stat = new RegionStatDomainValueObj("广东省", "广州市", 100, 50, 30, 5);
        TestIo.input("base", stat.toString());
        TestIo.output("diffOperation", stat.equals(new RegionStatDomainValueObj("广东省", "广州市", 101, 50, 30, 5)));
        TestIo.output("diffAudit", stat.equals(new RegionStatDomainValueObj("广东省", "广州市", 100, 51, 30, 5)));
        TestIo.output("diffUniqueIp", stat.equals(new RegionStatDomainValueObj("广东省", "广州市", 100, 50, 31, 5)));
        TestIo.output("diffError", stat.equals(new RegionStatDomainValueObj("广东省", "广州市", 100, 50, 30, 6)));
        TestIo.output("diffProvince", stat.equals(new RegionStatDomainValueObj("江苏省", "广州市", 100, 50, 30, 5)));
        assertNotEquals(stat, new RegionStatDomainValueObj("广东省", "广州市", 101, 50, 30, 5));
        assertNotEquals(stat, new RegionStatDomainValueObj("广东省", "广州市", 100, 51, 30, 5));
        assertNotEquals(stat, new RegionStatDomainValueObj("广东省", "广州市", 100, 50, 31, 5));
        assertNotEquals(stat, new RegionStatDomainValueObj("广东省", "广州市", 100, 50, 30, 6));
        assertNotEquals(stat, new RegionStatDomainValueObj("江苏省", "广州市", 100, 50, 30, 5));
    }

}
