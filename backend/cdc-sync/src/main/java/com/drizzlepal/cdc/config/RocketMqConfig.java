package com.drizzlepal.cdc.config;

import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RocketMQ Producer Bean（生命周期由 Spring 管理）。
 */
@Configuration
public class RocketMqConfig {

    /**
     * 构建并启动生产者。
     *
     * @param props CDC 配置
     * @return 生产者
     * @throws Exception 启动异常
     */
    @Bean(initMethod = "start", destroyMethod = "shutdown")
    public DefaultMQProducer cdcProducer(CdcProperties props) throws Exception {
        DefaultMQProducer producer = new DefaultMQProducer(props.getRocketMq().getProducerGroup());
        producer.setNamesrvAddr(props.getRocketMq().getNameServer());
        producer.setSendMsgTimeout(5000);
        producer.setRetryTimesWhenSendFailed(3);
        producer.setVipChannelEnabled(false);
        return producer;
    }
}
