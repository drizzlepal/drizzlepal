package com.drizzlepal.domains.content.domain.model.valueobject;

/** 内容标识。 */
public final class ContentId {

    private final String value;

    public ContentId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("内容标识不能为空");
        }
        this.value = value;
    }

    public String getValue() {
        return value;
    }

}
