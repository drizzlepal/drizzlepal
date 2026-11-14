package com.drizzlepal.domains.tag.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class MergeTagAppDtoTestDomainValueObj implements ApplicationDto {

    @Test
    void shouldConstructAndReturnGetters() {
        MergeTagAppDto dto = new MergeTagAppDto("tag-1", "tag-2");
        TestIo.input("sourceId", "tag-1");
        TestIo.output("targetId", dto.getTargetId());
        assertEquals("tag-1", dto.getSourceId());
        assertEquals("tag-2", dto.getTargetId());
    }

}
