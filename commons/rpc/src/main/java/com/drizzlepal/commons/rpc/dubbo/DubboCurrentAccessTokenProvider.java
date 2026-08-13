package com.drizzlepal.commons.rpc.dubbo;

import com.drizzlepal.commons.security.AuthorizationHeaderProvider;

public class DubboCurrentAccessTokenProvider implements AuthorizationHeaderProvider {

    @Override
    public String getAuthorizationHeader() {
        String header = DubboAttachmentContext.getServiceAuthorization();
        if (header != null && !header.isBlank()) {
            return header;
        }
        return DubboAttachmentContext.getServerAuthorization();
    }

}
