package com.drizzlepal.domains.auth.infrastructure.controller.response;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ProfileInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        TestIo.input("userId", "user-1");
        ProfileInfraResult result = new ProfileInfraResult("user-1", "张三", "张三", "zhangsan@test.com", "13800000000",
                "头像URL", "Java 工程师", "2026-08-12T10:00:00");
        TestIo.output("userId", result.getUserId());

        assertEquals("user-1", result.getUserId());
        assertEquals("张三", result.getUsername());
        assertEquals("张三", result.getNickname());
        assertEquals("zhangsan@test.com", result.getEmail());
        assertEquals("13800000000", result.getMobile());
        assertEquals("头像URL", result.getAvatarUrl());
        assertEquals("Java 工程师", result.getBio());
        assertEquals("2026-08-12T10:00:00", result.getCreatedAt());
    }

}
