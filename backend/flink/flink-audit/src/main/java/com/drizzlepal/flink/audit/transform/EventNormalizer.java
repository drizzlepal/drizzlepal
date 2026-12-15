package com.drizzlepal.flink.audit.transform;

import com.drizzlepal.flink.audit.model.AuditEvent;
import com.drizzlepal.flink.audit.parse.AuditEventParser;

import org.apache.flink.streaming.api.functions.ProcessFunction;
import org.apache.flink.util.Collector;

/**
 * 多源审计报文归一化算子。
 *
 * <p>Kafka 中以字符串形式消费的原始 JSON 报文在此算子内被解析为统一的 {@link AuditEvent}，
 * 解析失败（空报文、非 JSON、字段类型冲突）的报文由 {@link AuditEventParser} 记录告警后直接丢弃，
 * 不会污染下游窗口聚合与 CEP 检测的状态。</p>
 */
public class EventNormalizer extends ProcessFunction<String, AuditEvent> {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /**
     * 处理单条 Kafka 报文。
     *
     * @param value 原始 JSON 报文
     * @param ctx   算子上下文
     * @param out   输出收集器
     */
    @Override
    public void processElement(String value, Context ctx, Collector<AuditEvent> out) {
        AuditEvent event = AuditEventParser.parse(value);
        if (event != null) {
            out.collect(event);
        }
    }
}
