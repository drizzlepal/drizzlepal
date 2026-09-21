package com.drizzlepal.commons.security;

public interface CurrentAccessTokenProvider {

    default String getAccessToken() {
        return AuthorizationHeaderUtils.extractBearerToken(currentAuthorizationHeader());
    }

    String currentAuthorizationHeader();

}
