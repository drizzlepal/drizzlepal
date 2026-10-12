package com.drizzlepal.domains.workflow.infrastructure.agent;

import com.drizzlepal.domains.workflow.domain.port.AgentExecutionPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Agent 执行端口的确定性占位装配（默认生效，存在其他实现时自动退位）。
 *
 * <p>
 * 仅用于引擎联调与测试：不调用真实 LLM，直接回显提示词并追加固定前缀。生产接入真实大模型/智能体循环时， 只需提供自己的
 * {@link AgentExecutionPort} Bean 即可覆盖。流式模式逐帧发送，单次模式直接返回。
 * </p>
 */
@Configuration
public class PlaceholderAgentExecutionPortConfiguration {

    @Bean
    @ConditionalOnMissingBean(AgentExecutionPort.class)
    AgentExecutionPort placeholderAgentExecutionPort() {
        return new PlaceholderAgentExecutionPort();
    }
}
