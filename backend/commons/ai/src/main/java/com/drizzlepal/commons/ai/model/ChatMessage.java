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

    /**
     * 构造空聊天消息。
     */
    public ChatMessage() {}

    /**
     * 构造聊天消息。
     *
     * @param role   聊天角色
     * @param content 简单文本内容
     */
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

    /**
     * 获取聊天角色。
     *
     * @return 聊天角色
     */
    public ChatRole getRole() {
        return role;
    }

    /**
     * 设置聊天角色。
     *
     * @param role 聊天角色
     */
    public void setRole(ChatRole role) {
        this.role = role;
    }

    /**
     * 获取简单文本内容。
     *
     * @return 简单文本内容
     */
    public String getContent() {
        return content;
    }

    /**
     * 设置简单文本内容。
     *
     * @param content 简单文本内容
     */
    public void setContent(String content) {
        this.content = content;
    }

    /**
     * 获取多模态内容列表。
     *
     * @return 多模态内容列表
     */
    public List<ContentPart> getContentParts() {
        return contentParts;
    }

    /**
     * 设置多模态内容列表。
     *
     * @param contentParts 多模态内容列表
     */
    public void setContentParts(List<ContentPart> contentParts) {
        this.contentParts = contentParts;
    }

    /**
     * 获取消息名称。
     *
     * @return 消息名称
     */
    public String getName() {
        return name;
    }

    /**
     * 设置消息名称。
     *
     * @param name 消息名称
     */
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

        /** 构造空内容部分。 */
        public ContentPart() {}

        /**
         * 创建指定类型的内容部分。
         *
         * @param type  内容类型（text / image_url / image_base64）
         * @param value 内容值（文本内容或 URL）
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

        /**
         * 获取内容类型。
         *
         * @return 内容类型
         */
        public String getType() {
            return type;
        }

        /**
         * 设置内容类型。
         *
         * @param type 内容类型
         */
        public void setType(String type) {
            this.type = type;
        }

        /**
         * 获取文本内容。
         *
         * @return 文本内容
         */
        public String getText() {
            return text;
        }

        /**
         * 设置文本内容。
         *
         * @param text 文本内容
         */
        public void setText(String text) {
            this.text = text;
        }

        /**
         * 获取图片 URL。
         *
         * @return 图片 URL
         */
        public String getImageUrl() {
            return imageUrl;
        }

        /**
         * 设置图片 URL。
         *
         * @param imageUrl 图片 URL
         */
        public void setImageUrl(String imageUrl) {
            this.imageUrl = imageUrl;
        }

        /**
         * 获取 base64 编码图片。
         *
         * @return base64 编码图片
         */
        public String getImageBase64() {
            return imageBase64;
        }

        /**
         * 设置 base64 编码图片。
         *
         * @param imageBase64 base64 编码图片
         */
        public void setImageBase64(String imageBase64) {
            this.imageBase64 = imageBase64;
        }

        /**
         * 获取图片 media type。
         *
         * @return 图片 media type
         */
        public String getMediaType() {
            return mediaType;
        }

        /**
         * 设置图片 media type。
         *
         * @param mediaType 图片 media type
         */
        public void setMediaType(String mediaType) {
            this.mediaType = mediaType;
        }
    }
}
