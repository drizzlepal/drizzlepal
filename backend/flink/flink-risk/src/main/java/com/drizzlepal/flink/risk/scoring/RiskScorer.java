package com.drizzlepal.flink.risk.scoring;

import com.drizzlepal.flink.risk.cep.BruteForceDetector;
import com.drizzlepal.flink.risk.cep.CredentialStuffingDetector;
import com.drizzlepal.flink.risk.cep.SessionHijackDetector;
import com.drizzlepal.flink.risk.config.RiskEngineConfig;
import com.drizzlepal.flink.risk.feature.FeatureEngineering;
import com.drizzlepal.flink.risk.model.RiskDecision;
import com.drizzlepal.flink.risk.model.RiskEvent;
import org.apache.flink.configuration.Configuration;
import org.apache.flink.streaming.api.functions.ProcessFunction;
import org.apache.flink.util.Collector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 风控评分算子：把 CEP 告警 + 实时特征属性 + 规则配置折算为一次确定性决策。
 *
 * <p>评分过程完全无外部依赖、无随机性：同一事件在相同配置下必然得到相同结果，
 * 因此 {@link #score(RiskEvent)} 可以脱离 Flink 运行时单独做单元测试。
 * 规则来源为 {@code flink.risk.rules}（登录失败次数、大额交易、高频操作、异地登录、
 * 设备指纹变更、IP 信誉），命中规则按“优先级取最高”的方式合成最终动作。
 */
public class RiskScorer extends ProcessFunction<RiskEvent, RiskDecision> {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 日志记录器。 */
    private static final Logger LOG = LoggerFactory.getLogger(RiskScorer.class);

    /** 异地登录告警类型（由上游对比历史登录地后写入）。 */
    public static final String ALERT_GEO_ANOMALY = "GEO_ANOMALY";

    /** 设备指纹变更告警类型（由上游对比历史设备后写入）。 */
    public static final String ALERT_DEVICE_CHANGE = "DEVICE_CHANGE";

    /** 评分上限。 */
    private static final double MAX_SCORE = 100.0d;

    /** 暴力破解告警基础分。 */
    private static final double SCORE_BRUTE_FORCE = 60.0d;

    /** 凭证填充告警基础分。 */
    private static final double SCORE_CREDENTIAL_STUFFING = 55.0d;

    /** 会话劫持告警基础分。 */
    private static final double SCORE_SESSION_HIJACK = 50.0d;

    /** 登录失败超限基础分。 */
    private static final double SCORE_MAX_FAILURES = 40.0d;

    /** 大额交易基础分。 */
    private static final double SCORE_LARGE_AMOUNT = 45.0d;

    /** 高频操作基础分。 */
    private static final double SCORE_HIGH_FREQUENCY = 35.0d;

    /** 异地登录基础分。 */
    private static final double SCORE_GEO_ANOMALY = 30.0d;

    /** 设备指纹变更基础分。 */
    private static final double SCORE_DEVICE_CHANGE = 25.0d;

    /** IP 信誉过低基础分。 */
    private static final double SCORE_IP_REPUTATION = 50.0d;

    /** 登录失败次数阈值。 */
    private final int maxFailuresThreshold;

    /** 登录失败统计窗口（分钟）。 */
    private final int maxFailuresWindowMinutes;

    /** 登录失败超限后的规则动作。 */
    private final String maxFailuresAction;

    /** 是否启用异地登录规则。 */
    private final boolean geoAnomalyEnabled;

    /** 异地登录规则动作。 */
    private final String geoAnomalyAction;

    /** 是否启用设备指纹变更规则。 */
    private final boolean deviceChangeEnabled;

    /** 设备指纹变更规则动作。 */
    private final String deviceChangeAction;

    /** 是否启用 IP 信誉规则。 */
    private final boolean ipReputationEnabled;

    /** IP 信誉阈值。 */
    private final double ipReputationThreshold;

    /** IP 信誉规则动作。 */
    private final String ipReputationAction;

    /** 大额交易阈值。 */
    private final double largeAmountThreshold;

    /** 大额交易规则动作。 */
    private final String largeAmountAction;

    /** 高频操作阈值。 */
    private final int highFrequencyThreshold;

    /** 高频操作统计窗口（分钟）。 */
    private final int highFrequencyWindowMinutes;

    /** 高频操作规则动作。 */
    private final String highFrequencyAction;

    /**
     * 依据引擎配置构建评分算子。
     *
     * @param config 风控引擎配置
     */
    public RiskScorer(RiskEngineConfig config) {
        RiskEngineConfig.RiskConfig risk = config == null || config.getFlink() == null
                ? null : config.getFlink().getRisk();
        RiskEngineConfig.RulesConfig rules = risk == null ? null : risk.getRules();
        RiskEngineConfig.LoginRules login = rules == null ? null : rules.getLogin();
        RiskEngineConfig.MaxFailuresRule maxFailures = login == null ? null : login.getMaxFailures();
        RiskEngineConfig.GeoAnomalyRule geo = login == null ? null : login.getGeoAnomaly();
        RiskEngineConfig.DeviceChangeRule device = login == null ? null : login.getDeviceChange();
        RiskEngineConfig.IpReputationRule reputation = login == null ? null : login.getIpReputation();
        RiskEngineConfig.TransactionRules transaction = rules == null ? null : rules.getTransaction();
        RiskEngineConfig.LargeAmountRule largeAmount = transaction == null ? null : transaction.getLargeAmount();
        RiskEngineConfig.HighFrequencyRule highFrequency =
                transaction == null ? null : transaction.getHighFrequency();

        this.maxFailuresThreshold = maxFailures == null ? 5 : Math.max(1, maxFailures.getThreshold());
        this.maxFailuresWindowMinutes = maxFailures == null ? 15 : Math.max(1, maxFailures.getWindowMinutes());
        this.maxFailuresAction = maxFailures == null ? "LOCK_ACCOUNT" : maxFailures.getAction();
        this.geoAnomalyEnabled = geo == null || geo.isEnabled();
        this.geoAnomalyAction = geo == null ? RiskDecision.ACTION_REQUIRE_MFA : geo.getAction();
        this.deviceChangeEnabled = device == null || device.isEnabled();
        this.deviceChangeAction = device == null ? RiskDecision.ACTION_REQUIRE_MFA : device.getAction();
        this.ipReputationEnabled = reputation == null || reputation.isEnabled();
        this.ipReputationThreshold = reputation == null ? 0.7d : reputation.getThreshold();
        this.ipReputationAction = reputation == null ? RiskDecision.ACTION_BLOCK : reputation.getAction();
        this.largeAmountThreshold = largeAmount == null ? 10_000d : largeAmount.getThreshold();
        this.largeAmountAction =
                largeAmount == null ? RiskDecision.ACTION_REQUIRE_APPROVAL : largeAmount.getAction();
        this.highFrequencyThreshold = highFrequency == null ? 20 : Math.max(1, highFrequency.getThreshold());
        this.highFrequencyWindowMinutes =
                highFrequency == null ? 5 : Math.max(1, highFrequency.getWindowMinutes());
        this.highFrequencyAction = highFrequency == null ? RiskDecision.ACTION_FLAG : highFrequency.getAction();
    }

    /**
     * 对单个事件评分并给出决策（纯函数，无 Flink 运行时依赖）。
     *
     * @param event 归一化并附带特征属性的事件
     * @return 风险决策
     */
    public RiskDecision score(RiskEvent event) {
        Accumulator accumulator = new Accumulator();
        if (event != null) {
            applyCepAlerts(event, accumulator);
            applyLoginRules(event, accumulator);
            applyTransactionRules(event, accumulator);
            applyGeoAndDeviceRules(event, accumulator);
            applyIpReputation(event, accumulator);
        }
        return toDecision(event, accumulator);
    }

    @Override
    public void processElement(RiskEvent event, Context ctx, Collector<RiskDecision> out) {
        out.collect(score(event));
    }

    @Override
    public void open(Configuration parameters) {
        LOG.info("风控评分算子启动：失败阈值={}/{}min，大额阈值={}，高频阈值={}/{}min",
                maxFailuresThreshold, maxFailuresWindowMinutes, largeAmountThreshold,
                highFrequencyThreshold, highFrequencyWindowMinutes);
    }

    /**
     * 应用 CEP 告警规则。
     *
     * @param event       事件
     * @param accumulator 评分累加器
     */
    private void applyCepAlerts(RiskEvent event, Accumulator accumulator) {
        if (event.hasAlert(BruteForceDetector.ALERT_TYPE)) {
            accumulator.add(SCORE_BRUTE_FORCE, RiskDecision.ACTION_BLOCK,
                    "cep:" + BruteForceDetector.ALERT_TYPE);
        }
        if (event.hasAlert(CredentialStuffingDetector.ALERT_TYPE)) {
            accumulator.add(SCORE_CREDENTIAL_STUFFING, RiskDecision.ACTION_REQUIRE_MFA,
                    "cep:" + CredentialStuffingDetector.ALERT_TYPE);
        }
        if (event.hasAlert(SessionHijackDetector.ALERT_TYPE)) {
            accumulator.add(SCORE_SESSION_HIJACK, RiskDecision.ACTION_REQUIRE_MFA,
                    "cep:" + SessionHijackDetector.ALERT_TYPE);
        }
    }

    /**
     * 应用登录失败次数规则（依赖特征工程写入的窗口计数）。
     *
     * @param event       事件
     * @param accumulator 评分累加器
     */
    private void applyLoginRules(RiskEvent event, Accumulator accumulator) {
        String suffix = FeatureEngineering.windowSuffix(null, maxFailuresWindowMinutes);
        int failures = intAttribute(event, "login_fail_count_" + suffix);
        if (failures >= maxFailuresThreshold) {
            accumulator.add(SCORE_MAX_FAILURES, mapRuleAction(maxFailuresAction),
                    "max_failures:" + failures);
        }
    }

    /**
     * 应用交易规则：大额交易与高频操作。
     *
     * @param event       事件
     * @param accumulator 评分累加器
     */
    private void applyTransactionRules(RiskEvent event, Accumulator accumulator) {
        if (event.getAmount() > 0d && event.getAmount() >= largeAmountThreshold) {
            accumulator.add(SCORE_LARGE_AMOUNT, mapRuleAction(largeAmountAction),
                    "large_amount:" + (long) event.getAmount());
        }
        String suffix = FeatureEngineering.windowSuffix(null, highFrequencyWindowMinutes);
        int operations = Math.max(intAttribute(event, "login_count_" + suffix),
                intAttribute(event, "operation_count_" + suffix));
        if (operations >= highFrequencyThreshold) {
            accumulator.add(SCORE_HIGH_FREQUENCY, mapRuleAction(highFrequencyAction),
                    "high_frequency:" + operations);
        }
    }

    /**
     * 应用异地登录与设备指纹变更规则。
     *
     * @param event       事件
     * @param accumulator 评分累加器
     */
    private void applyGeoAndDeviceRules(RiskEvent event, Accumulator accumulator) {
        if (geoAnomalyEnabled
                && (event.hasAlert(ALERT_GEO_ANOMALY) || booleanAttribute(event, "country_changed"))) {
            accumulator.add(SCORE_GEO_ANOMALY, mapRuleAction(geoAnomalyAction), "geo_anomaly");
        }
        if (deviceChangeEnabled
                && (event.hasAlert(ALERT_DEVICE_CHANGE) || booleanAttribute(event, "device_changed"))) {
            accumulator.add(SCORE_DEVICE_CHANGE, mapRuleAction(deviceChangeAction), "device_change");
        }
    }

    /**
     * 应用 IP 信誉规则（信誉分由 IP 画像上游写入）。
     *
     * @param event       事件
     * @param accumulator 评分累加器
     */
    private void applyIpReputation(RiskEvent event, Accumulator accumulator) {
        if (!ipReputationEnabled) {
            return;
        }
        double reputation = doubleAttribute(event, "reputation_score");
        if (reputation >= ipReputationThreshold) {
            accumulator.add(SCORE_IP_REPUTATION, mapRuleAction(ipReputationAction),
                    "ip_reputation:" + reputation);
        }
    }

    /**
     * 组装最终决策：分数截断到 [0,100]，无命中规则时放行。
     *
     * @param event       事件
     * @param accumulator 评分累加器
     * @return 风险决策
     */
    private static RiskDecision toDecision(RiskEvent event, Accumulator accumulator) {
        RiskDecision decision = new RiskDecision();
        if (event != null) {
            decision.setEventId(event.getEventId());
            decision.setUserId(event.getUserId());
            decision.setTsMs(event.getTsMs());
        }
        decision.setScore(Math.min(MAX_SCORE, Math.max(0d, accumulator.score)));
        decision.setReasons(new ArrayList<>(accumulator.reasons));
        decision.setAction(accumulator.reasons.isEmpty() ? RiskDecision.ACTION_ALLOW : accumulator.action);
        return decision;
    }

    /**
     * 把规则配置中的动作名映射为决策动作。
     *
     * @param ruleAction 规则动作名
     * @return 决策动作
     */
    public static String mapRuleAction(String ruleAction) {
        if (ruleAction == null) {
            return RiskDecision.ACTION_FLAG;
        }
        switch (ruleAction.trim().toUpperCase(Locale.ROOT)) {
            case "LOCK_ACCOUNT":
            case "BLOCK_IP":
            case RiskDecision.ACTION_BLOCK:
                return RiskDecision.ACTION_BLOCK;
            case RiskDecision.ACTION_REQUIRE_MFA:
                return RiskDecision.ACTION_REQUIRE_MFA;
            case RiskDecision.ACTION_REQUIRE_APPROVAL:
                return RiskDecision.ACTION_REQUIRE_APPROVAL;
            case RiskDecision.ACTION_FLAG:
                return RiskDecision.ACTION_FLAG;
            case RiskDecision.ACTION_ALLOW:
                return RiskDecision.ACTION_ALLOW;
            default:
                return RiskDecision.ACTION_FLAG;
        }
    }

    /**
     * 动作优先级：数值越大越严格。
     *
     * @param action 决策动作
     * @return 优先级
     */
    private static int priority(String action) {
        if (RiskDecision.ACTION_BLOCK.equals(action)) {
            return 4;
        }
        if (RiskDecision.ACTION_REQUIRE_APPROVAL.equals(action)) {
            return 3;
        }
        if (RiskDecision.ACTION_REQUIRE_MFA.equals(action)) {
            return 2;
        }
        if (RiskDecision.ACTION_FLAG.equals(action)) {
            return 1;
        }
        return 0;
    }

    /**
     * 取两个动作中更严格的一个。
     *
     * @param left  动作 A
     * @param right 动作 B
     * @return 更严格的动作
     */
    private static String stricter(String left, String right) {
        return priority(left) >= priority(right) ? left : right;
    }

    /**
     * 读取字符串属性的整数值，缺失或格式错误返回 0。
     *
     * @param event 事件
     * @param key   属性键
     * @return 整数值
     */
    private static int intAttribute(RiskEvent event, String key) {
        String value = event.getAttributes().get(key);
        if (value == null || value.isBlank()) {
            return 0;
        }
        try {
            return (int) Math.round(Double.parseDouble(value.trim()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * 读取字符串属性的浮点值，缺失或格式错误返回 0。
     *
     * @param event 事件
     * @param key   属性键
     * @return 浮点值
     */
    private static double doubleAttribute(RiskEvent event, String key) {
        String value = event.getAttributes().get(key);
        if (value == null || value.isBlank()) {
            return 0d;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return 0d;
        }
    }

    /**
     * 读取布尔属性。
     *
     * @param event 事件
     * @param key   属性键
     * @return 属性为 {@code true} 时返回 {@code true}
     */
    private static boolean booleanAttribute(RiskEvent event, String key) {
        String value = event.getAttributes().get(key);
        return value != null && Boolean.parseBoolean(value.trim());
    }

    /**
     * 评分累加器：累计分数、合并动作优先级并记录决策依据。
     */
    private static final class Accumulator {

        /** 累计风险分。 */
        private double score;

        /** 当前最严格动作。 */
        private String action = RiskDecision.ACTION_ALLOW;

        /** 决策依据列表。 */
        private final List<String> reasons = new ArrayList<>();

        /**
         * 累加一条命中规则。
         *
         * @param points 风险分
         * @param action 规则动作
         * @param reason 决策依据描述
         */
        private void add(double points, String action, String reason) {
            this.score += points;
            this.action = stricter(this.action, action);
            this.reasons.add(reason);
        }
    }
}
