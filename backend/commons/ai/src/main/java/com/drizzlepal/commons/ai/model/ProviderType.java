package com.drizzlepal.commons.ai.model;

/**
 * 内置 provider 类型枚举。
 *
 * <p>
 * 不在枚举中的自定义 provider 会走 OpenAI 兼容兜底， 也可以通过 {@code adapter-class} 指定自定义
 * {@link com.drizzlepal.commons.ai.adapter.AiAdapter} 实现。
 * </p>
 */
public enum ProviderType {

    /** OpenAI 官方 */
    OPENAI("openai"),

    /** Anthropic（Claude） */
    ANTHROPIC("anthropic"),

    /** Google Gemini */
    GOOGLE("google");

    /** Provider 标识码（如 openai/anthropic/google） */
    private final String code;

    ProviderType(String code) {
        this.code = code;
    }

    /** 获取 Provider 标识码。 */
    public String getCode() {
        return code;
    }

    /**
     * 根据 code 查找内置类型，找不到返回 null（由 OpenAI 兼容适配器兜底）。
     */
    public static ProviderType fromCode(String code) {
        if (code == null) {
            return null;
        }
        String lower = code.toLowerCase();
        for (ProviderType t : values()) {
            if (t.code.equals(lower)) {
                return t;
            }
        }
        return null;
    }
}
