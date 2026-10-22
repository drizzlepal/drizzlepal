package com.drizzlepal.domains.message.infrastructure.api;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.api.service.AbstractApiService;
import com.drizzlepal.domains.message.api.service.MessageApiService;

/** 消息与评论 Dubbo 门面服务实现。 */
@Component
@DubboService
public class MessageApiServiceFacade extends AbstractApiService implements MessageApiService {

}
