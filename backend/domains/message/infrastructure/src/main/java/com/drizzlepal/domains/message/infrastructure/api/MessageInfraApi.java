package com.drizzlepal.domains.message.infrastructure.api;

import com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.message.api.MessageRpcApi;

/** 消息与评论 Dubbo 门面服务实现。 */
@Component
@DubboService
public class MessageInfraApi implements MessageRpcApi, InfrastructureApi {

}
