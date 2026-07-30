package com.drizzlepal.domains.auth.application.model;

import java.util.Objects;

public class SessionId {

    private final String value;

    public SessionId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("会话ID不能为空");
        }
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        SessionId sessionId = (SessionId) o;
        return Objects.equals(value, sessionId.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
