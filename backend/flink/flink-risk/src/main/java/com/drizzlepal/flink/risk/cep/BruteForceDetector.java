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
 * 暴力破解检测器：同一用户 {@code LOGIN_FAIL} 在配置窗口内达到阈值即告警。
 *
 * <p>模式语义对应配置中的 {@code LOGIN_FAIL{5,} within 15 minutes}：按 {@code userId} 分组，
 * 命中后把告警事件（{@code BRUTE_FORCE}）发往下游统一评分。
 */
public class BruteForceDetector extends CepAlertDetector {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 告警类型。 */
    public static final String ALERT_TYPE = "BRUTE_FORCE";

    /** 模式名称。 */
    public static final String PATTERN_NAME = "login-fail";

    /** 默认窗口（分钟）。 */
    private static final int DEFAULT_WINDOW_MINUTES = 15;

    /** 默认失败次数阈值。 */
    private static final int DEFAULT_THRESHOLD = 5;

    /**
     * 构造暴力破解检测器。
     */
    public BruteForceDetector() {
        super(ALERT_TYPE);
    }

    /**
     * 构建暴力破解 CEP 模式：阈值次登录失败，窗口内完成。
     *
     * @param config 模式配置
     * @return CEP 模式
     */
    public static Pattern<RiskEvent, RiskEvent> pattern(RiskEngineConfig.CepPatternConfig config) {
        int failures = threshold(config, DEFAULT_THRESHOLD);
        int minutes = windowMinutes(config, DEFAULT_WINDOW_MINUTES);
        return Pattern.<RiskEvent>begin(PATTERN_NAME)
                .where(new SimpleCondition<RiskEvent>() {
                    @Override
                    public boolean filter(RiskEvent event) {
                        return isLoginFail(event);
                    }
                })
                .timesOrMore(failures)
                .within(Duration.ofMinutes(minutes));
    }

    /**
     * 把暴力破解检测器挂载到按用户分组的流上。
     *
     * @param stream 按 {@code userId} 分组的流
     * @param config 模式配置
     * @return 告警事件流
     */
    public static SingleOutputStreamOperator<RiskEvent> attach(
            KeyedStream<RiskEvent, String> stream, RiskEngineConfig.CepPatternConfig config) {
        return CEP.pattern(stream, pattern(config))
                .inProcessingTime()
                .process(new BruteForceDetector(), TypeInformation.of(RiskEvent.class))
                .name("cep-brute-force")
                .uid("cep-brute-force");
    }

    @Override
    public void processMatch(Map<String, List<RiskEvent>> match, Context ctx, Collector<RiskEvent> out) {
        List<RiskEvent> failures = matched(match, PATTERN_NAME);
        if (failures.isEmpty()) {
            return;
        }
        RiskEvent alert = toAlert(failures.get(failures.size() - 1));
        alert.getAttributes().put("cep_brute_force_failures", Integer.toString(failures.size()));
        out.collect(alert);
    }
}
