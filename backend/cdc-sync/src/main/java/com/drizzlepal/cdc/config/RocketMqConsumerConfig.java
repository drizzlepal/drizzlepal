package com.drizzlepal.cdc.config;

import com.drizzlepal.cdc.sink.MysqlSinkListener;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyStatus;
import org.apache.rocketmq.common.consumer.ConsumeFromWhere;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RocketMQ 消费者 Bean（集群消费，落库失败重试）。
 */
@Configuration
public class RocketMqConsumerConfig {

    /**
     * 构建并启动消费者。
     *
     * @param props    CDC 配置
     * @param listener 落库监听器
     * @return 消费者
     * @throws Exception 订阅异常
     */
    @Bean(initMethod = "start", destroyMethod = "shutdown")
    public DefaultMQPushConsumer cdcConsumer(CdcProperties props, MysqlSinkListener listener) throws Exception {
        DefaultMQPushConsumer consumer = new DefaultMQPushConsumer(props.getRocketMq().getConsumerGroup());
        consumer.setNamesrvAddr(props.getRocketMq().getNameServer());
        consumer.setConsumeFromWhere(ConsumeFromWhere.CONSUME_FROM_FIRST_OFFSET);
        consumer.setVipChannelEnabled(false);
        consumer.subscribe(props.getRocketMq().getTopic(), "*");
        consumer.registerMessageListener(listener);
        return consumer;
    }
}
