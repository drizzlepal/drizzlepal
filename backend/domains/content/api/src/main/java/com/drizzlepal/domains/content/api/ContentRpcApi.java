package com.drizzlepal.domains.content.api;

import com.drizzlepal.domains.content.api.command.GetContentByIdRpcApiCommand;
import com.drizzlepal.domains.content.api.result.ContentRpcApiResult;
import com.drizzlepal.domains.common.api.RpcApi;

/** 内容对外 Dubbo 门面接口。 */
public interface ContentRpcApi extends RpcApi {

    ContentRpcApiResult getContentById(GetContentByIdRpcApiCommand command);

}
