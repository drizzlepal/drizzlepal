package com.drizzlepal.cdc.publisher;

import com.drizzlepal.cdc.config.CdcProperties;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.common.message.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 将 Debezium 变更事件发布到 RocketMQ。
 */
@Component
public class CdcPublisher {

    private static final Logger log = LoggerFactory.getLogger(CdcPublisher.class);

    private final DefaultMQProducer producer;
    private final CdcProperties props;

    public CdcPublisher(DefaultMQProducer producer, CdcProperties props) {
        this.producer = producer;
        this.props = props;
    }

    /**
     * 同步发送一条变更记录，发送失败抛出异常触发 Debezium 重试。
     *
     * @param table 表名
     * @param key   主键 JSON
     * @param value 变更信封 JSON
     */
    public void publish(String table, String key, String value) {
        try {
            Message msg = new Message(props.getRocketMq().getTopic(), value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            msg.setKeys(key == null ? table : key);
            msg.putUserProperty("table", table);
            SendResult result = producer.send(msg);
            log.debug("CDC 发布成功 table={} msgId={} status={}", table, result.getMsgId(), result.getSendStatus());
        } catch (Exception e) {
            log.error("CDC 发布失败 table={} key={}", table, key, e);
            throw new IllegalStateException("发布 RocketMQ 失败", e);
        }
    }
}
