package com.drizzlepal.commons.web;

import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.drizzlepal.commons.security.AuthorizationHeaderUtils;
import com.drizzlepal.commons.security.AuthorizationHeaderProvider;

import jakarta.servlet.http.HttpServletRequest;

public class ServletCurrentAccessTokenProvider implements AuthorizationHeaderProvider {

    @Override
    public String getAuthorizationHeader() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return null;
        }
        HttpServletRequest request = attributes.getRequest();
        return request == null ? null : request.getHeader(AuthorizationHeaderUtils.HTTP_HEADER);
    }

}
