package com.drizzlepal.commons.ai.model;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ChatRoleTest {

    @Test
    void valuesShouldContainFourRoles() {
        TestIo.output("count", ChatRole.values().length);
        assertEquals(4, ChatRole.values().length);
    }

    @Test
    void valueOfShouldReturnSystem() {
        TestIo.output("role", ChatRole.valueOf("SYSTEM"));
        assertEquals(ChatRole.SYSTEM, ChatRole.valueOf("SYSTEM"));
    }

    @Test
    void valueOfShouldReturnUser() {
        TestIo.output("role", ChatRole.valueOf("USER"));
        assertEquals(ChatRole.USER, ChatRole.valueOf("USER"));
    }

    @Test
    void valueOfShouldReturnAssistant() {
        TestIo.output("role", ChatRole.valueOf("ASSISTANT"));
        assertEquals(ChatRole.ASSISTANT, ChatRole.valueOf("ASSISTANT"));
    }

    @Test
    void valueOfShouldReturnTool() {
        TestIo.output("role", ChatRole.valueOf("TOOL"));
        assertEquals(ChatRole.TOOL, ChatRole.valueOf("TOOL"));
    }

}
