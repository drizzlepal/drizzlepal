package com.drizzlepal.flink.risk.transform;

import com.drizzlepal.flink.risk.model.RiskEvent;
import com.drizzlepal.flink.risk.parse.RiskEventParser;
import org.apache.flink.configuration.Configuration;
import org.apache.flink.streaming.api.functions.ProcessFunction;
import org.apache.flink.util.Collector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 多源事件归一化算子：把 Kafka 中的原始 JSON 报文转换为统一的 {@link RiskEvent}。
 *
 * <p>处理语义为“丢弃坏数据但不阻塞作业”：空报文、格式错误或缺失关键字段的报文只记录日志，
 * 不向下游发送毒丸消息；同时统计丢弃数量便于运维排查。
 */
public class EventNormalizer extends ProcessFunction<String, RiskEvent> {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 日志记录器。 */
    private static final Logger LOG = LoggerFactory.getLogger(EventNormalizer.class);

    /** 已丢弃的畸形报文数量（算子级指标，open 时重置）。 */
    private transient long droppedCount;

    @Override
    public void open(Configuration parameters) {
        droppedCount = 0L;
    }

    @Override
    public void processElement(String raw, Context ctx, Collector<RiskEvent> out) {
        RiskEventParser.parse(raw).ifPresentOrElse(out::collect, this::countDropped);
    }

    /**
     * 记录一条被丢弃的报文，每 1000 条打印一次汇总日志。
     */
    private void countDropped() {
        droppedCount++;
        if (droppedCount % 1000L == 0L) {
            LOG.warn("风控事件归一化已累计丢弃 {} 条畸形报文", droppedCount);
        }
    }
}
