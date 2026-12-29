package com.drizzlepal.domains.auth.infrastructure.controller.request;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ChangePasswordInfraRequestTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        ChangePasswordInfraRequest request = new ChangePasswordInfraRequest();
        request.setOldPassword("old123");
        request.setNewPassword("new123");

        TestIo.input("oldPassword", request.getOldPassword());

        assertEquals("old123", request.getOldPassword());
        assertEquals("new123", request.getNewPassword());
    }

    @Test
    void defaults_shouldBeNull() {
        ChangePasswordInfraRequest request = new ChangePasswordInfraRequest();

        TestIo.input("oldPassword", request.getOldPassword());

        assertNull(request.getOldPassword());
        assertNull(request.getNewPassword());
    }

}
