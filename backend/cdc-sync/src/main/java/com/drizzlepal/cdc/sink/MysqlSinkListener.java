package com.drizzlepal.cdc.sink;

import com.drizzlepal.cdc.config.CdcProperties;
import com.drizzlepal.cdc.model.CdcEnvelope;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyContext;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerConcurrently;
import org.apache.rocketmq.common.message.MessageExt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * RocketMQ 消费者：解析 Debezium 变更信封，幂等写入 MySQL 镜像表。
 *
 * <p>写入策略：create/update 使用 INSERT ... ON DUPLICATE KEY UPDATE（按主键幂等）；
 * delete 使用 DELETE。表名来自 source.table，做白名单校验防止注入。</p>
 */
@Component
public class MysqlSinkListener implements MessageListenerConcurrently {

    private static final Logger log = LoggerFactory.getLogger(MysqlSinkListener.class);

    private static final Map<String, String> OP_DESC = Map.of(
            "c", "新增", "u", "更新", "d", "删除", "r", "快照读取");

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper = new ObjectMapper();
    private final CdcProperties props;

    public MysqlSinkListener(JdbcTemplate jdbc, CdcProperties props) {
        this.jdbc = jdbc;
        this.props = props;
    }

    @Override
    public ConsumeConcurrentlyStatus consumeMessage(List<MessageExt> msgs, ConsumeConcurrentlyContext ctx) {
        for (MessageExt msg : msgs) {
            try {
                handleOne(msg);
            } catch (Exception e) {
                log.error("CDC 落库失败, 消息重试 msgId={} topic={}", msg.getMsgId(), msg.getTopic(), e);
                return ConsumeConcurrentlyStatus.RECONSUME_LATER;
            }
        }
        return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
    }

    private void handleOne(MessageExt msg) throws Exception {
        String body = new String(msg.getBody(), StandardCharsets.UTF_8);
        CdcEnvelope payload = mapper.readValue(body, CdcEnvelope.class);
        if (payload == null || payload.getSource() == null) {
            log.warn("忽略非法 CDC 消息 msgId={} body={}", msg.getMsgId(), body);
            return;
        }
        String table = payload.getSource().getTable();
        if (table == null || table.isBlank() || !isAllowed(table)) {
            log.warn("忽略未授权表 table={}", table);
            return;
        }
        String op = payload.getOp();
        Map<String, Object> row = "d".equals(op) ? payload.getBefore() : payload.getAfter();
        if (row == null || row.isEmpty()) {
            log.warn("变更的行数据为空 op={} table={}", op, table);
            return;
        }
        Object id = row.get("id");
        if (id == null) {
            log.warn("变更行缺少主键 id table={} row={}", table, row);
            return;
        }
        apply(table, op, String.valueOf(id), row);
        log.info("CDC 落库成功 table={} op={}({}) id={} lsn={}", table, op,
                OP_DESC.getOrDefault(op, "未知"), id, payload.getSource().getLsn());
    }

    private boolean isAllowed(String table) {
        return props.getPostgres().getTables().stream()
                .anyMatch(t -> t.substring(t.lastIndexOf('.') + 1).equalsIgnoreCase(table));
    }

    private void apply(String table, String op, String id, Map<String, Object> row) {
        String target = props.getMySql().getSchema() + ".cdc_" + table;
        if ("d".equals(op)) {
            String sql = "DELETE FROM " + target + " WHERE id = ?";
            jdbc.update(sql, id);
            return;
        }
        String payloadJson = toJson(row);
        String sql = "INSERT INTO " + target + " (id, op, payload, synced_at) VALUES (?, ?, ?, NOW()) "
                + "ON DUPLICATE KEY UPDATE op = VALUES(op), payload = VALUES(payload), synced_at = NOW()";
        jdbc.update(sql, id, op, payloadJson);
    }

    private String toJson(Map<String, Object> row) {
        try {
            return mapper.writeValueAsString(new LinkedHashMap<>(row));
        } catch (Exception e) {
            throw new IllegalStateException("序列化变更行失败", e);
        }
    }
}
