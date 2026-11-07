package com.drizzlepal.domains.content.domain.model.enums;

import java.util.List;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

/** 内容类型：类型决定正文能力（是否有正文、正文格式允许集、默认格式）。 */
public enum ContentTypeDomainEnum implements DomainEnum {

    /** 笔记（正文必填） */
    NOTE(true, true, List.of("MARKDOWN", "HTML", "PLAIN_TEXT"), "MARKDOWN"),
    /** 文章（正文必填） */
    ARTICLE(true, true, List.of("MARKDOWN", "HTML", "PLAIN_TEXT"), "MARKDOWN"),
    /** 文档（附件为主，正文选填） */
    DOCUMENT(true, false, List.of("MARKDOWN", "HTML", "PLAIN_TEXT"), "MARKDOWN"),
    /** 多媒体（纯附件容器，禁止文本正文，bodyFormat 恒为 null） */
    MULTIMEDIA(false, false, List.of(), null);

    /**
     * 是否允许文本正文
     */
    private final boolean allowsBody;

    /**
     * 正文是否必填（仅文本类型为 true）
     */
    private final boolean requiresBody;

    /**
     * 正文格式允许集；不支持正文的类型返回空列表
     */
    private final List<String> allowedBodyFormats;

    /**
     * 正文格式缺省值；不支持正文的类型返回 null（落库 NULL）
     */
    private final String defaultBodyFormat;

    ContentTypeDomainEnum(boolean allowsBody, boolean requiresBody, List<String> allowedBodyFormats,
            String defaultBodyFormat) {
        this.allowsBody = allowsBody;
        this.requiresBody = requiresBody;
        this.allowedBodyFormats = allowedBodyFormats;
        this.defaultBodyFormat = defaultBodyFormat;
    }

    /**
     * 是否允许文本正文。
     *
     * @return true 表示该类型可以携带正文
     */
    public boolean allowsBody() {
        return allowsBody;
    }

    /**
     * 正文是否必填（仅文本类型为 true）。
     *
     * @return true 表示创建/更新时正文不能为空
     */
    public boolean requiresBody() {
        return requiresBody;
    }

    /**
     * 正文格式允许集；不支持正文的类型返回空列表。
     *
     * @return 不可变的格式编码列表
     */
    public List<String> getAllowedBodyFormats() {
        return allowedBodyFormats;
    }

    /**
     * 正文格式缺省值；不支持正文的类型返回 null（落库 NULL）。
     *
     * @return 默认格式编码或 null
     */
    public String getDefaultBodyFormat() {
        return defaultBodyFormat;
    }

}
