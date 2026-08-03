package com.drizzlepal.commons.filter.web;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;

import com.drizzlepal.commons.filter.auth.CurrentAuthenticationContext;

/**
 * Authorization 请求头过滤器：将 Web 请求中的 Authorization 头放入线程上下文，便于服务内调用 Dubbo 时继续透传。
 */
public class AuthorizationHeaderFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String authorization = null;
        if (request instanceof HttpServletRequest httpRequest) {
            authorization = httpRequest.getHeader(AuthorizationHeaderContext.HTTP_HEADER);
        }
        if (authorization != null) {
            AuthorizationHeaderContext.put(authorization);
        }
        try {
            chain.doFilter(request, response);
        } finally {
            CurrentAuthenticationContext.clear();
            AuthorizationHeaderContext.clear();
        }
    }

}
