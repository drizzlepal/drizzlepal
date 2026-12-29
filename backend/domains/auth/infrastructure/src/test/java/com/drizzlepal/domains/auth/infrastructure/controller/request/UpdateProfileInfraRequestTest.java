package com.drizzlepal.domains.auth.infrastructure.controller.request;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UpdateProfileInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        UpdateProfileInfraRequest request = new UpdateProfileInfraRequest();
        request.setNickname("新名称");
        request.setEmail("new@test.com");
        request.setMobile("13900000000");
        request.setBio("新简介");

        TestIo.input("nickname", request.getNickname());
        TestIo.output("bio", request.getBio());

        assertEquals("新名称", request.getNickname());
        assertEquals("new@test.com", request.getEmail());
        assertEquals("13900000000", request.getMobile());
        assertEquals("新简介", request.getBio());
    }

    @Test
    void defaults_shouldBeNullForOptionalFields() {
        UpdateProfileInfraRequest request = new UpdateProfileInfraRequest();

        TestIo.input("nickname", request.getNickname());

        assertNull(request.getNickname());
        assertNull(request.getEmail());
        assertNull(request.getMobile());
        assertNull(request.getBio());
    }

}
