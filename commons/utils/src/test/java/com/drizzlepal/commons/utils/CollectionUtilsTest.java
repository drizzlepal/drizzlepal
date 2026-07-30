package com.drizzlepal.commons.utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CollectionUtilsTest {

    @Test
    void isEmptyShouldReturnTrueForNull() {
        assertTrue(CollectionUtils.isEmpty(null));
    }

    @Test
    void isEmptyShouldReturnTrueForEmptyCollection() {
        assertTrue(CollectionUtils.isEmpty(new ArrayList<>()));
    }

    @Test
    void isEmptyShouldReturnFalseForNonEmptyCollection() {
        assertFalse(CollectionUtils.isEmpty(Collections.singletonList("a")));
    }

    @Test
    void isNotEmptyShouldReturnFalseForNull() {
        assertFalse(CollectionUtils.isNotEmpty(null));
    }

    @Test
    void isNotEmptyShouldReturnFalseForEmptyCollection() {
        assertFalse(CollectionUtils.isNotEmpty(new ArrayList<>()));
    }

    @Test
    void isNotEmptyShouldReturnTrueForNonEmptyCollection() {
        assertTrue(CollectionUtils.isNotEmpty(Collections.singletonList("a")));
    }

    @Test
    void isEmptyShouldReturnTrueForEmptyListOfString() {
        assertTrue(CollectionUtils.isEmpty(Collections.emptyList()));
    }

    @Test
    void isEmptyShouldReturnTrueForEmptySet() {
        assertFalse(CollectionUtils.isNotEmpty(Collections.emptySet()));
    }

    @Test
    void isNotEmptyShouldHandleCollectionWithMultipleElements() {
        Collection<String> items = Arrays.asList("a", "b", "c");
        assertTrue(CollectionUtils.isNotEmpty(items));
        assertFalse(CollectionUtils.isEmpty(items));
    }

    @Test
    void isEmptyShouldHandleCollectionWithNullElement() {
        List<String> list = new ArrayList<>();
        list.add(null);
        assertFalse(CollectionUtils.isEmpty(list));
        assertTrue(CollectionUtils.isNotEmpty(list));
    }

}
