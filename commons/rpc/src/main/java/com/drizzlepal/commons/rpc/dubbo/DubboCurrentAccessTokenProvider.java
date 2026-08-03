package com.drizzlepal.commons.rpc.dubbo;

import org.apache.dubbo.rpc.RpcContext;

import com.drizzlepal.commons.security.AuthorizationHeaderProvider;
import com.drizzlepal.commons.security.AuthorizationHeaderUtils;

public class DubboCurrentAccessTokenProvider implements AuthorizationHeaderProvider {

    @Override
    public String getAuthorizationHeader() {
        return RpcContext.getServerAttachment().getAttachment(AuthorizationHeaderUtils.HTTP_HEADER);
    }

}
