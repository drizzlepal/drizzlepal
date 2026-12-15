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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 凭证填充检测器：同一用户短时间内的登录失败来自多个不同 IP 时告警。
 *
 * <p>模式语义对应 {@code LOGIN_FAIL{3,} from different IPs within 5 minutes}：CEP 负责窗口内
 * 累积失败事件，匹配后再校验来源 IP 去重数量是否达到阈值，从而区分“同一 IP 反复试错”（暴力破解）
 * 与“多 IP 撞库”（凭证填充）。
 */
public class CredentialStuffingDetector extends CepAlertDetector {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 告警类型。 */
    public static final String ALERT_TYPE = "CREDENTIAL_STUFFING";

    /** 模式名称。 */
    public static final String PATTERN_NAME = "login-fail";

    /** 默认窗口（分钟）。 */
    private static final int DEFAULT_WINDOW_MINUTES = 5;

    /** 默认不同 IP 数量阈值。 */
    private static final int DEFAULT_THRESHOLD = 3;

    /** 生效的不同 IP 数量阈值。 */
    private final int distinctIpThreshold;

    /**
     * 构造凭证填充检测器。
     *
     * @param distinctIpThreshold 不同 IP 数量阈值
     */
    public CredentialStuffingDetector(int distinctIpThreshold) {
        super(ALERT_TYPE);
        this.distinctIpThreshold = Math.max(1, distinctIpThreshold);
    }

    /**
     * 构建凭证填充 CEP 模式：阈值次登录失败，窗口内完成。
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
     * 把凭证填充检测器挂载到按用户分组的流上。
     *
     * @param stream 按 {@code userId} 分组的流
     * @param config 模式配置
     * @return 告警事件流
     */
    public static SingleOutputStreamOperator<RiskEvent> attach(
            KeyedStream<RiskEvent, String> stream, RiskEngineConfig.CepPatternConfig config) {
        return CEP.pattern(stream, pattern(config))
                .inProcessingTime()
                .process(new CredentialStuffingDetector(threshold(config, DEFAULT_THRESHOLD)),
                        TypeInformation.of(RiskEvent.class))
                .name("cep-credential-stuffing")
                .uid("cep-credential-stuffing");
    }

    @Override
    public void processMatch(Map<String, List<RiskEvent>> match, Context ctx, Collector<RiskEvent> out) {
        List<RiskEvent> failures = matched(match, PATTERN_NAME);
        if (failures.isEmpty()) {
            return;
        }
        Set<String> ips = new HashSet<>();
        for (RiskEvent failure : failures) {
            if (failure.getIp() != null && !failure.getIp().isBlank()) {
                ips.add(failure.getIp());
            }
        }
        if (ips.size() < distinctIpThreshold) {
            return;
        }
        RiskEvent alert = toAlert(failures.get(failures.size() - 1));
        alert.getAttributes().put("cep_distinct_ips", Integer.toString(ips.size()));
        out.collect(alert);
    }
}
