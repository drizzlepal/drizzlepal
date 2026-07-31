package com.drizzlepal.commons.utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class CollectionUtilsTest {

    @Test
    void isEmptyShouldReturnTrueForNull() {
        TestIo.input("collection", (Object) null);
        TestIo.output("isEmpty", CollectionUtils.isEmpty(null));
        assertTrue(CollectionUtils.isEmpty(null));
    }

    @Test
    void isEmptyShouldReturnTrueForEmptyCollection() {
        TestIo.input("collection", new ArrayList<>());
        TestIo.output("isEmpty", CollectionUtils.isEmpty(new ArrayList<>()));
        assertTrue(CollectionUtils.isEmpty(new ArrayList<>()));
    }

    @Test
    void isEmptyShouldReturnFalseForNonEmptyCollection() {
        Collection<String> items = Collections.singletonList("a");
        TestIo.input("collection", items);
        TestIo.output("isEmpty", CollectionUtils.isEmpty(items));
        assertFalse(CollectionUtils.isEmpty(items));
    }

    @Test
    void isNotEmptyShouldReturnFalseForNull() {
        TestIo.input("collection", (Object) null);
        TestIo.output("isNotEmpty", CollectionUtils.isNotEmpty(null));
        assertFalse(CollectionUtils.isNotEmpty(null));
    }

    @Test
    void isNotEmptyShouldReturnFalseForEmptyCollection() {
        TestIo.input("collection", new ArrayList<>());
        TestIo.output("isNotEmpty", CollectionUtils.isNotEmpty(new ArrayList<>()));
        assertFalse(CollectionUtils.isNotEmpty(new ArrayList<>()));
    }

    @Test
    void isNotEmptyShouldReturnTrueForNonEmptyCollection() {
        Collection<String> items = Collections.singletonList("a");
        TestIo.input("collection", items);
        TestIo.output("isNotEmpty", CollectionUtils.isNotEmpty(items));
        assertTrue(CollectionUtils.isNotEmpty(items));
    }

    @Test
    void isEmptyShouldReturnTrueForEmptyListOfString() {
        TestIo.input("collection", Collections.emptyList());
        TestIo.output("isEmpty", CollectionUtils.isEmpty(Collections.emptyList()));
        assertTrue(CollectionUtils.isEmpty(Collections.emptyList()));
    }

    @Test
    void isEmptyShouldReturnTrueForEmptySet() {
        TestIo.input("collection", Collections.emptySet());
        TestIo.output("isNotEmpty", CollectionUtils.isNotEmpty(Collections.emptySet()));
        assertFalse(CollectionUtils.isNotEmpty(Collections.emptySet()));
    }

    @Test
    void isNotEmptyShouldHandleCollectionWithMultipleElements() {
        Collection<String> items = Arrays.asList("a", "b", "c");
        TestIo.input("collection", items);
        TestIo.output("isNotEmpty", CollectionUtils.isNotEmpty(items));
        TestIo.output("isEmpty", CollectionUtils.isEmpty(items));
        assertTrue(CollectionUtils.isNotEmpty(items));
        assertFalse(CollectionUtils.isEmpty(items));
    }

    @Test
    void isEmptyShouldHandleCollectionWithNullElement() {
        List<String> list = new ArrayList<>();
        list.add(null);
        TestIo.input("collection", list);
        TestIo.output("isEmpty", CollectionUtils.isEmpty(list));
        TestIo.output("isNotEmpty", CollectionUtils.isNotEmpty(list));
        assertFalse(CollectionUtils.isEmpty(list));
        assertTrue(CollectionUtils.isNotEmpty(list));
    }

}
