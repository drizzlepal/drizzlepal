package com.drizzlepal.flink.risk.cep;

import com.drizzlepal.flink.risk.config.RiskEngineConfig;
import com.drizzlepal.flink.risk.model.RiskEvent;
import org.apache.flink.api.common.typeinfo.TypeInformation;
import org.apache.flink.cep.CEP;
import org.apache.flink.cep.pattern.Pattern;
import org.apache.flink.cep.pattern.conditions.SimpleCondition;
import org.apache.flink.streaming.api.datastream.KeyedStream;
import org.apache.flink.streaming.api.datastream.SingleOutputStreamOperator;
import org.apache.flink.util.Collector;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * 会话劫持检测器：同一会话先创建、随后发生 IP 变更时告警。
 *
 * <p>模式语义对应 {@code SESSION_CREATE followed by IP_CHANGE within 1 minute}，按
 * {@code sessionId} 分组。会话内 IP 变化通常意味着 Cookie/Token 被窃取后异地复用。
 */
public class SessionHijackDetector extends CepAlertDetector {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 告警类型。 */
    public static final String ALERT_TYPE = "SESSION_HIJACK";

    /** 会话创建模式名称。 */
    public static final String PATTERN_CREATE = "session-create";

    /** IP 变更模式名称。 */
    public static final String PATTERN_IP_CHANGE = "ip-change";

    /** 默认窗口（分钟）。 */
    private static final int DEFAULT_WINDOW_MINUTES = 1;

    /**
     * 构造会话劫持检测器。
     */
    public SessionHijackDetector() {
        super(ALERT_TYPE);
    }

    /**
     * 构建会话劫持 CEP 模式：会话创建紧跟 IP 变更，且发生在窗口内。
     *
     * @param config 模式配置
     * @return CEP 模式
     */
    public static Pattern<RiskEvent, RiskEvent> pattern(RiskEngineConfig.CepPatternConfig config) {
        int minutes = windowMinutes(config, DEFAULT_WINDOW_MINUTES);
        return Pattern.<RiskEvent>begin(PATTERN_CREATE)
                .where(new SimpleCondition<RiskEvent>() {
                    @Override
                    public boolean filter(RiskEvent event) {
                        return RiskEvent.TYPE_SESSION_CREATE.equals(event.getEventType());
                    }
                })
                .followedBy(PATTERN_IP_CHANGE)
                .where(new SimpleCondition<RiskEvent>() {
                    @Override
                    public boolean filter(RiskEvent event) {
                        return RiskEvent.TYPE_IP_CHANGE.equals(event.getEventType());
                    }
                })
                .within(Duration.ofMinutes(minutes));
    }

    /**
     * 把会话劫持检测器挂载到按会话分组的流上。
     *
     * @param stream 按 {@code sessionId} 分组的流
     * @param config 模式配置
     * @return 告警事件流
     */
    public static SingleOutputStreamOperator<RiskEvent> attach(
            KeyedStream<RiskEvent, String> stream, RiskEngineConfig.CepPatternConfig config) {
        return CEP.pattern(stream, pattern(config))
                .inProcessingTime()
                .process(new SessionHijackDetector(), TypeInformation.of(RiskEvent.class))
                .name("cep-session-hijack")
                .uid("cep-session-hijack");
    }

    @Override
    public void processMatch(Map<String, List<RiskEvent>> match, Context ctx, Collector<RiskEvent> out) {
        List<RiskEvent> changes = matched(match, PATTERN_IP_CHANGE);
        if (changes.isEmpty()) {
            return;
        }
        List<RiskEvent> creates = matched(match, PATTERN_CREATE);
        RiskEvent alert = toAlert(changes.get(changes.size() - 1));
        if (!creates.isEmpty()) {
            RiskEvent created = creates.get(0);
            alert.getAttributes().put("session_origin_ip", created.getIp() == null ? "" : created.getIp());
        }
        out.collect(alert);
    }
}
