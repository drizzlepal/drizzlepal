package com.drizzlepal.domains.tag.infrastructure.persistence.dataobject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagAliasInfraDataObjTest {

    @Test
    void gettersAndSetters_shouldRoundTripTagIdAndAlias() {
        TagAliasInfraDataObj obj = new TagAliasInfraDataObj();
        obj.setTagId("tag-1");
        obj.setAlias("my-alias");

        TestIo.input("tagId", obj.getTagId());
        TestIo.input("alias", obj.getAlias());

        assertEquals("tag-1", obj.getTagId());
        assertEquals("my-alias", obj.getAlias());

        TestIo.output("allFieldsSet", true);
    }

    @Test
    void defaults_shouldBeNullForTagIdAndAlias() {
        TagAliasInfraDataObj obj = new TagAliasInfraDataObj();

        TestIo.input("tagId", obj.getTagId());
        TestIo.input("alias", obj.getAlias());

        assertNull(obj.getTagId());
        assertNull(obj.getAlias());

        TestIo.output("defaultsNull", true);
    }
}
