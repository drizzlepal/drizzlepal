package com.drizzlepal.commons.ai.model;

import java.util.List;

/**
 * 聊天消息（provider 无关）。
 *
 * <p>
 * 支持两种模式：
 * <ul>
 * <li>简单模式：直接设置 content 字符串</li>
 * <li>多模态模式：设置 contentParts 列表（text + image_url）</li>
 * </ul>
 * </p>
 */
public class ChatMessage {

    /** 聊天角色（user/assistant/tool/system） */
    private ChatRole role;

    /** 简单文本内容 */
    private String content;

    /** 多模态内容（text + image_url 等） */
    private List<ContentPart> contentParts;

    /** 消息名称（tool 角色消息时为工具调用 ID） */
    private String name;

    public ChatMessage() {}

    public ChatMessage(ChatRole role, String content) {
        this.role = role;
        this.content = content;
    }

    /**
     * 创建包含图片的消息。
     */
    public static ChatMessage withImage(ChatRole role, String text, String imageUrl) {
        ChatMessage msg = new ChatMessage();
        msg.setRole(role);
        msg.setContentParts(List.of(new ContentPart("text", text), new ContentPart("image_url", imageUrl)));
        return msg;
    }

    /**
     * 创建包含多张图片的消息。
     */
    public static ChatMessage withImages(ChatRole role, String text, String... imageUrls) {
        ChatMessage msg = new ChatMessage();
        msg.setRole(role);
        var parts = new java.util.ArrayList<ContentPart>();
        parts.add(new ContentPart("text", text));
        for (String url : imageUrls) {
            parts.add(new ContentPart("image_url", url));
        }
        msg.setContentParts(parts);
        return msg;
    }

    /**
     * 创建工具调用结果消息。
     *
     * @param toolCallId
     *        对应的工具调用 ID
     * @param content
     *        工具执行结果
     */
    public static ChatMessage toolResult(String toolCallId, String content) {
        ChatMessage msg = new ChatMessage(ChatRole.TOOL, content);
        msg.setName(toolCallId);
        return msg;
    }

    public ChatRole getRole() {
        return role;
    }

    public void setRole(ChatRole role) {
        this.role = role;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public List<ContentPart> getContentParts() {
        return contentParts;
    }

    public void setContentParts(List<ContentPart> contentParts) {
        this.contentParts = contentParts;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    /**
     * 多模态内容部分。
     */
    public static class ContentPart {

        /** 类型：text / image_url / image_base64 */
        private String type;

        /** 文本内容（type=text 时） */
        private String text;

        /** 图片 URL（type=image_url 时） */
        private String imageUrl;

        /** base64 编码图片（type=image_base64 时） */
        private String imageBase64;

        /** 图片 media type（type=image_base64 时） */
        private String mediaType;

        public ContentPart() {}

        /**
         * 创建指定类型的内容部分。
         *
         * @param type
         *        内容类型（text / image_url / image_base64）
         * @param value
         *        内容值（文本内容或 URL）
         */
        public ContentPart(String type, String value) {
            this.type = type;
            if ("text".equals(type)) {
                this.text = value;
            } else if ("image_url".equals(type)) {
                this.imageUrl = value;
            } else if ("image_base64".equals(type)) {
                this.imageBase64 = value;
            }
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public String getText() {
            return text;
        }

        public void setText(String text) {
            this.text = text;
        }

        public String getImageUrl() {
            return imageUrl;
        }

        public void setImageUrl(String imageUrl) {
            this.imageUrl = imageUrl;
        }

        public String getImageBase64() {
            return imageBase64;
        }

        public void setImageBase64(String imageBase64) {
            this.imageBase64 = imageBase64;
        }

        public String getMediaType() {
            return mediaType;
        }

        public void setMediaType(String mediaType) {
            this.mediaType = mediaType;
        }
    }
}
