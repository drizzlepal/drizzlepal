package com.drizzlepal.commons.ai.model;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ChatMessageTest {

    @Test
    void defaultConstructorShouldCreateEmptyMessage() {
        ChatMessage msg = new ChatMessage();
        TestIo.output("role", msg.getRole());
        TestIo.output("content", msg.getContent());
        assertNull(msg.getRole());
        assertNull(msg.getContent());
    }

    @Test
    void roleContentConstructorShouldSetFields() {
        ChatMessage msg = new ChatMessage(ChatRole.USER, "hello");
        TestIo.input("role", ChatRole.USER);
        TestIo.input("content", "hello");
        TestIo.output("role", msg.getRole());
        TestIo.output("content", msg.getContent());
        assertEquals(ChatRole.USER, msg.getRole());
        assertEquals("hello", msg.getContent());
    }

    @Test
    void withImageShouldCreateMultimodalMessage() {
        ChatMessage msg = ChatMessage.withImage(ChatRole.USER, "看图", "http://example.com/img.png");
        TestIo.output("role", msg.getRole());
        TestIo.output("contentPartsSize", msg.getContentParts().size());
        assertEquals(ChatRole.USER, msg.getRole());
        assertEquals(2, msg.getContentParts().size());
        assertEquals("text", msg.getContentParts().get(0).getType());
        assertEquals("看图", msg.getContentParts().get(0).getText());
        assertEquals("image_url", msg.getContentParts().get(1).getType());
        assertEquals("http://example.com/img.png", msg.getContentParts().get(1).getImageUrl());
    }

    @Test
    void toolResultShouldCreateToolMessage() {
        ChatMessage msg = ChatMessage.toolResult("call-123", "result content");
        TestIo.output("role", msg.getRole());
        TestIo.output("name", msg.getName());
        TestIo.output("content", msg.getContent());
        assertEquals(ChatRole.TOOL, msg.getRole());
        assertEquals("call-123", msg.getName());
        assertEquals("result content", msg.getContent());
    }

    @Test
    void contentPartTextConstructorShouldSetText() {
        ChatMessage.ContentPart part = new ChatMessage.ContentPart("text", "hello");
        TestIo.output("type", part.getType());
        TestIo.output("text", part.getText());
        assertEquals("text", part.getType());
        assertEquals("hello", part.getText());
        assertNull(part.getImageUrl());
    }

    @Test
    void contentPartImageUrlConstructorShouldSetImageUrl() {
        ChatMessage.ContentPart part = new ChatMessage.ContentPart("image_url", "http://img.com/a.png");
        TestIo.output("type", part.getType());
        TestIo.output("imageUrl", part.getImageUrl());
        assertEquals("image_url", part.getType());
        assertEquals("http://img.com/a.png", part.getImageUrl());
        assertNull(part.getText());
    }

    @Test
    void contentPartSettersShouldWork() {
        ChatMessage.ContentPart part = new ChatMessage.ContentPart();
        part.setType("image_base64");
        part.setImageBase64("base64data");
        part.setMediaType("image/png");
        TestIo.output("type", part.getType());
        TestIo.output("imageBase64", part.getImageBase64());
        TestIo.output("mediaType", part.getMediaType());
        assertEquals("image_base64", part.getType());
        assertEquals("base64data", part.getImageBase64());
        assertEquals("image/png", part.getMediaType());
    }

    @Test
    void settersShouldWork() {
        ChatMessage msg = new ChatMessage();
        msg.setRole(ChatRole.ASSISTANT);
        msg.setContent("assistant reply");
        msg.setName("msg-1");
        TestIo.output("role", msg.getRole());
        TestIo.output("content", msg.getContent());
        TestIo.output("name", msg.getName());
        assertEquals(ChatRole.ASSISTANT, msg.getRole());
        assertEquals("assistant reply", msg.getContent());
        assertEquals("msg-1", msg.getName());
    }

    @Test
    void withImagesCreatesMultipleImageParts() {
        ChatMessage msg = ChatMessage.withImages(ChatRole.USER, "看图", "http://a.png", "http://b.png");
        TestIo.output("partsSize", msg.getContentParts().size());
        assertEquals(3, msg.getContentParts().size());
        assertEquals("text", msg.getContentParts().get(0).getType());
        assertEquals("看图", msg.getContentParts().get(0).getText());
        assertEquals("image_url", msg.getContentParts().get(1).getType());
        assertEquals("http://a.png", msg.getContentParts().get(1).getImageUrl());
        assertEquals("image_url", msg.getContentParts().get(2).getType());
        assertEquals("http://b.png", msg.getContentParts().get(2).getImageUrl());
    }

    @Test
    void contentPartImageBase64ConstructorSetsFields() {
        ChatMessage.ContentPart part = new ChatMessage.ContentPart("image_base64", "base64data");
        TestIo.output("type", part.getType());
        TestIo.output("imageBase64", part.getImageBase64());
        assertEquals("image_base64", part.getType());
        assertEquals("base64data", part.getImageBase64());
        assertNull(part.getImageUrl());
        assertNull(part.getText());
    }

    @Test
    void contentPartUnknownTypeLeavesAllNull() {
        ChatMessage.ContentPart part = new ChatMessage.ContentPart("unknown", "value");
        TestIo.output("type", part.getType());
        TestIo.output("text", part.getText());
        TestIo.output("imageUrl", part.getImageUrl());
        TestIo.output("imageBase64", part.getImageBase64());
        TestIo.output("mediaType", part.getMediaType());
        assertEquals("unknown", part.getType());
        assertNull(part.getText());
        assertNull(part.getImageUrl());
        assertNull(part.getImageBase64());
        assertNull(part.getMediaType());
    }

    @Test
    void contentPartSetImageBase64AndMediaType() {
        ChatMessage.ContentPart part = new ChatMessage.ContentPart();
        part.setType("image_base64");
        part.setImageBase64("abc123");
        part.setMediaType("image/png");
        assertEquals("image/png", part.getMediaType());
        assertEquals("abc123", part.getImageBase64());
    }

}
