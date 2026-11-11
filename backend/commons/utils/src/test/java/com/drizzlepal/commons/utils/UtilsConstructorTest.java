package com.drizzlepal.commons.utils;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class UtilsConstructorTest {

    @Test
    void utilityClassesShouldBeInstantiable() {
        TestIo.output("stringUtils", new StringUtils());
        TestIo.output("collectionUtils", new CollectionUtils());
        TestIo.output("dateUtils", new DateUtils());
        TestIo.output("dateFormatPool", new DateFormatPool());
        assertNotNull(new StringUtils());
        assertNotNull(new CollectionUtils());
        assertNotNull(new DateUtils());
        assertNotNull(new DateFormatPool());
    }

}
