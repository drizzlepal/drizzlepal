package com.drizzlepal.flink.audit.cep;

import com.drizzlepal.flink.audit.config.AuditAnalyticsConfig;
import com.drizzlepal.flink.audit.feature.AuditFeatureEngineering;
import com.drizzlepal.flink.audit.model.AuditAlert;
import com.drizzlepal.flink.audit.model.AuditEvent;

import org.apache.flink.api.java.tuple.Tuple2;
import org.apache.flink.cep.CEP;
import org.apache.flink.cep.functions.PatternProcessFunction;
import org.apache.flink.cep.nfa.aftermatch.AfterMatchSkipStrategy;
import org.apache.flink.cep.pattern.Pattern;
import org.apache.flink.cep.pattern.conditions.SimpleCondition;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.windowing.time.Time;
import org.apache.flink.util.Collector;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 审计异常检测器（Flink CEP）。
 *
 * <p>基于配置 {@code flink.audit.cep} 中的四类模式生成真实 CEP 规则并输出 {@link AuditAlert}：</p>
 * <ul>
 *   <li>{@code error-spike}：同一模块在窗口内连续出现 N 条 ERROR 级别日志；</li>
 *   <li>{@code login-fail-spike}：同一用户在窗口内连续登录失败 N 次；</li>
 *   <li>{@code anomalous-operation}：同一用户在窗口内连续操作 N 次，疑似脚本刷接口；</li>
 *   <li>{@code sensitive-operation-anomaly}：出现删除/管理类敏感操作，单事件即告警。</li>
 * </ul>
 *
 * <p>模式阈值与窗口长度全部来自配置，配置缺省时回退到设计文档中的默认值；
 * 匹配策略使用 {@link AfterMatchSkipStrategy#skipPastLastEvent()}，
 * 保证一次「突增」只产生一条告警而不是随事件数量线性膨胀。</p>
 */
public final class AnomalyDetector {

    /** 日志记录器。 */
    private static final Logger LOG = LoggerFactory.getLogger(AnomalyDetector.class);

    /** 告警类型：错误突增。 */
    public static final String ALERT_ERROR_SPIKE = "ERROR_SPIKE";

    /** 告警类型：登录失败突增。 */
    public static final String ALERT_LOGIN_FAIL_SPIKE = "LOGIN_FAIL_SPIKE";

    /** 告警类型：异常操作模式。 */
    public static final String ALERT_ANOMALOUS_OPERATION = "ANOMALOUS_OPERATION";

    /** 告警类型：敏感操作异常。 */
    public static final String ALERT_SENSITIVE_OPERATION = "SENSITIVE_OPERATION_ANOMALY";

    /** 配置缺失阈值时的错误突增默认阈值。 */
    public static final int DEFAULT_ERROR_SPIKE_THRESHOLD = 10;

    /** 配置缺失阈值时的登录失败默认阈值。 */
    public static final int DEFAULT_LOGIN_FAIL_THRESHOLD = 20;

    /** 配置缺失阈值时的异常操作默认阈值。 */
    public static final int DEFAULT_ANOMALOUS_OPERATION_THRESHOLD = 50;

    /** 默认窗口（分钟）。 */
    public static final int DEFAULT_WINDOW_MINUTES = 1;

    /** 默认告警级别。 */
    public static final String DEFAULT_SEVERITY = "MEDIUM";

    /** 敏感动作集合。 */
    private static final Set<String> SENSITIVE_ACTIONS = Set.of(
            "DELETE", "DROP", "PURGE", "ADMIN_ACTION", "GRANT_PERMISSION", "RESET_PASSWORD", "TRUNCATE");

    /** 敏感动作关键字（用于包含匹配）。 */
    private static final String[] SENSITIVE_KEYWORDS = {"DELETE", "ADMIN", "DROP", "PURGE", "TRUNCATE"};

    /**
     * 工具类禁止实例化。
     */
    private AnomalyDetector() {
    }

    /**
     * 构建四类 CEP 检测链路并合并告警流。
     *
     * @param events 归一化后的审计事件流
     * @param config 作业配置
     * @return 告警流
     */
    public static DataStream<AuditAlert> detect(DataStream<AuditEvent> events, AuditAnalyticsConfig config) {
        AuditAnalyticsConfig.CepConfig cep = cepConfig(config);
        DataStream<AuditEvent> timed = AuditFeatureEngineering.withEventTime(events);
        List<DataStream<AuditAlert>> streams = new ArrayList<>();
        streams.add(errorSpike(timed, cep.getErrorSpike()));
        streams.add(loginFailSpike(timed, cep.getLoginFailSpike()));
        streams.add(anomalousOperation(timed, cep.getAnomalousOperation()));
        streams.add(sensitiveOperation(timed, cep.getSensitiveOperationAnomaly()));
        DataStream<AuditAlert> merged = streams.get(0);
        for (int index = 1; index < streams.size(); index++) {
            merged = merged.union(streams.get(index));
        }
        return merged;
    }

    /**
     * 错误突增检测：同一模块窗口内连续 N 条 ERROR。
     *
     * @param timed 带事件时间的审计事件流
     * @param config 模式配置
     * @return 告警流
     */
    static DataStream<AuditAlert> errorSpike(DataStream<AuditEvent> timed,
                                             AuditAnalyticsConfig.CepPatternConfig config) {
        int threshold = thresholdOf(config, DEFAULT_ERROR_SPIKE_THRESHOLD);
        int windowMinutes = windowMinutesOf(config);
        Pattern<AuditEvent, ?> pattern = Pattern.<AuditEvent>begin("error", skipPastLast())
                .where(new EventCondition(AnomalyDetector::isErrorEvent))
                .timesOrMore(threshold)
                .within(Time.minutes(windowMinutes));
        return CEP.pattern(timed.keyBy(AuditEvent::getModule), pattern)
                .process(new CountAlertFunction(ALERT_ERROR_SPIKE, severityOf(config), windowMinutes,
                        events -> events.get(0).getModule(), "ERROR 日志突增"))
                .name("audit-cep-error-spike")
                .uid("audit-cep-error-spike");
    }

    /**
     * 登录失败突增检测：同一用户窗口内连续 N 次登录失败。
     *
     * @param timed 带事件时间的审计事件流
     * @param config 模式配置
     * @return 告警流
     */
    static DataStream<AuditAlert> loginFailSpike(DataStream<AuditEvent> timed,
                                                 AuditAnalyticsConfig.CepPatternConfig config) {
        int threshold = thresholdOf(config, DEFAULT_LOGIN_FAIL_THRESHOLD);
        int windowMinutes = windowMinutesOf(config);
        Pattern<AuditEvent, ?> pattern = Pattern.<AuditEvent>begin("loginFail", skipPastLast())
                .where(new EventCondition(AnomalyDetector::isLoginFailure))
                .timesOrMore(threshold)
                .within(Time.minutes(windowMinutes));
        return CEP.pattern(timed.keyBy(AnomalyDetector::loginKey), pattern)
                .process(new CountAlertFunction(ALERT_LOGIN_FAIL_SPIKE, severityOf(config), windowMinutes,
                        events -> AnomalyDetector.loginKey(events.get(0)), "登录失败突增"))
                .name("audit-cep-login-fail-spike")
                .uid("audit-cep-login-fail-spike");
    }

    /**
     * 异常操作模式检测：同一用户窗口内连续操作 N 次。
     *
     * @param timed 带事件时间的审计事件流
     * @param config 模式配置
     * @return 告警流
     */
    static DataStream<AuditAlert> anomalousOperation(DataStream<AuditEvent> timed,
                                                     AuditAnalyticsConfig.CepPatternConfig config) {
        int threshold = thresholdOf(config, DEFAULT_ANOMALOUS_OPERATION_THRESHOLD);
        int windowMinutes = windowMinutesOf(config);
        Pattern<AuditEvent, ?> pattern = Pattern.<AuditEvent>begin("operation", skipPastLast())
                .where(new EventCondition(AnomalyDetector::isOperation))
                .timesOrMore(threshold)
                .within(Time.minutes(windowMinutes));
        return CEP.pattern(timed.keyBy(AnomalyDetector::loginKey), pattern)
                .process(new CountAlertFunction(ALERT_ANOMALOUS_OPERATION, severityOf(config), windowMinutes,
                        events -> AnomalyDetector.loginKey(events.get(0)), "单用户操作过于频繁"))
                .name("audit-cep-anomalous-operation")
                .uid("audit-cep-anomalous-operation");
    }

    /**
     * 敏感操作异常检测：删除/管理类操作单事件告警。
     *
     * @param timed 带事件时间的审计事件流
     * @param config 模式配置
     * @return 告警流
     */
    static DataStream<AuditAlert> sensitiveOperation(DataStream<AuditEvent> timed,
                                                     AuditAnalyticsConfig.CepPatternConfig config) {
        String severity = config == null || isBlank(config.getSeverity())
                ? "HIGH" : config.getSeverity().trim().toUpperCase(Locale.ROOT);
        Pattern<AuditEvent, ?> pattern = Pattern.<AuditEvent>begin("sensitive", skipPastLast())
                .where(new EventCondition(AnomalyDetector::isSensitiveOperation));
        return CEP.pattern(timed.keyBy(AnomalyDetector::loginKey), pattern)
                .process(new SensitiveAlertFunction(severity))
                .name("audit-cep-sensitive-operation")
                .uid("audit-cep-sensitive-operation");
    }

    /**
     * 判断事件是否为错误级别。
     *
     * @param event 审计事件
     * @return 错误级别返回 {@code true}
     */
    public static boolean isErrorEvent(AuditEvent event) {
        return event != null && event.isErrorLevel();
    }

    /**
     * 判断事件是否为登录失败。
     *
     * @param event 审计事件
     * @return 登录失败返回 {@code true}
     */
    public static boolean isLoginFailure(AuditEvent event) {
        if (event == null || event.isSuccess()) {
            return false;
        }
        String action = event.getAction() == null ? "" : event.getAction().toUpperCase(Locale.ROOT);
        return AuditEvent.CATEGORY_AUTH.equalsIgnoreCase(event.getCategory())
                && (action.contains("LOGIN") || action.isEmpty());
    }

    /**
     * 判断事件是否为用户操作（带用户身份的操作审计）。
     *
     * @param event 审计事件
     * @return 用户操作返回 {@code true}
     */
    public static boolean isOperation(AuditEvent event) {
        if (event == null || isBlank(event.getUserId())) {
            return false;
        }
        return AuditEvent.CATEGORY_OPERATION.equalsIgnoreCase(event.getCategory())
                || (event.getCategory() == null && !isBlank(event.getAction()));
    }

    /**
     * 判断事件是否为敏感操作（删除、清理、管理类动作）。
     *
     * @param event 审计事件
     * @return 敏感操作返回 {@code true}
     */
    public static boolean isSensitiveOperation(AuditEvent event) {
        if (event == null || isBlank(event.getAction())) {
            return false;
        }
        String action = event.getAction().trim().toUpperCase(Locale.ROOT);
        if (SENSITIVE_ACTIONS.contains(action)) {
            return true;
        }
        for (String keyword : SENSITIVE_KEYWORDS) {
            if (action.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 构造登录/操作类模式的聚合键：优先用户 ID，其次客户端 IP，最后模块。
     *
     * @param event 审计事件
     * @return 聚合键
     */
    public static String loginKey(AuditEvent event) {
        if (event == null) {
            return "unknown";
        }
        if (!isBlank(event.getUserId())) {
            return event.getUserId();
        }
        if (!isBlank(event.getIp())) {
            return event.getIp();
        }
        return isBlank(event.getModule()) ? "unknown" : event.getModule();
    }

    /**
     * 读取阈值，配置非法时回退默认值。
     *
     * @param config       模式配置
     * @param defaultValue 默认阈值
     * @return 生效阈值
     */
    static int thresholdOf(AuditAnalyticsConfig.CepPatternConfig config, int defaultValue) {
        return config == null || config.getThreshold() <= 0 ? defaultValue : config.getThreshold();
    }

    /**
     * 读取窗口分钟数，配置非法时回退默认值。
     *
     * @param config 模式配置
     * @return 生效窗口（分钟）
     */
    static int windowMinutesOf(AuditAnalyticsConfig.CepPatternConfig config) {
        return config == null || config.getWindowMinutes() <= 0
                ? DEFAULT_WINDOW_MINUTES : config.getWindowMinutes();
    }

    /**
     * 读取告警级别，配置缺失时回退默认值。
     *
     * @param config 模式配置
     * @return 告警级别
     */
    static String severityOf(AuditAnalyticsConfig.CepPatternConfig config) {
        return config == null || isBlank(config.getSeverity())
                ? DEFAULT_SEVERITY : config.getSeverity().trim().toUpperCase(Locale.ROOT);
    }

    /**
     * 构造「命中后跳过全部已匹配事件」的匹配策略。
     *
     * @return 匹配策略
     */
    private static AfterMatchSkipStrategy skipPastLast() {
        return AfterMatchSkipStrategy.skipPastLastEvent();
    }

    /**
     * 提取审计作业的 CEP 配置，缺失时返回空配置对象（各模式回退默认阈值）。
     *
     * @param config 作业配置
     * @return CEP 配置
     */
    private static AuditAnalyticsConfig.CepConfig cepConfig(AuditAnalyticsConfig config) {
        if (config == null || config.getFlink() == null || config.getFlink().getAudit() == null) {
            LOG.warn("配置缺少 flink.audit 节点，CEP 检测使用默认阈值");
            return new AuditAnalyticsConfig.CepConfig();
        }
        AuditAnalyticsConfig.CepConfig cep = config.getFlink().getAudit().getCep();
        return cep == null ? new AuditAnalyticsConfig.CepConfig() : cep;
    }

    /**
     * 判断字符串是否为空。
     *
     * @param value 待检查字符串
     * @return 空或空白返回 {@code true}
     */
    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /**
     * 告警资源提取策略。
     */
    public interface ResourceExtractor extends Serializable {

        /**
         * 从命中事件中提取告警资源标识。
         *
         * @param events 命中事件列表
         * @return 资源标识
         */
        String extract(List<AuditEvent> events);
    }

    /**
     * 事件判定谓词（可序列化，供 CEP 条件复用）。
     */
    public interface EventPredicate extends Serializable {

        /**
         * 判断事件是否满足条件。
         *
         * @param event 审计事件
         * @return 满足条件返回 {@code true}
         */
        boolean test(AuditEvent event);
    }

    /**
     * CEP 事件条件适配器：把可序列化谓词包装成 {@code SimpleCondition}。
     */
    static final class EventCondition extends SimpleCondition<AuditEvent> {

        /** 序列化版本号。 */
        private static final long serialVersionUID = 1L;

        /** 事件判定谓词。 */
        private final EventPredicate predicate;

        /**
         * 构造函数。
         *
         * @param predicate 事件判定谓词
         */
        EventCondition(EventPredicate predicate) {
            this.predicate = predicate;
        }

        @Override
        public boolean filter(AuditEvent value) {
            return predicate.test(value);
        }
    }

    /**
     * 计数型 CEP 匹配处理函数：把匹配到的事件序列折算成一条突增告警。
     */
    static final class CountAlertFunction extends PatternProcessFunction<AuditEvent, AuditAlert> {

        /** 序列化版本号。 */
        private static final long serialVersionUID = 1L;

        /** 告警类型。 */
        private final String alertType;

        /** 告警级别。 */
        private final String severity;

        /** 检测窗口（分钟）。 */
        private final int windowMinutes;

        /** 资源提取策略。 */
        private final ResourceExtractor resourceExtractor;

        /** 告警描述前缀。 */
        private final String description;

        /**
         * 构造函数。
         *
         * @param alertType         告警类型
         * @param severity          告警级别
         * @param windowMinutes     检测窗口（分钟）
         * @param resourceExtractor 资源提取策略
         * @param description       告警描述前缀
         */
        CountAlertFunction(String alertType, String severity, int windowMinutes,
                           ResourceExtractor resourceExtractor, String description) {
            this.alertType = alertType;
            this.severity = severity;
            this.windowMinutes = windowMinutes;
            this.resourceExtractor = resourceExtractor;
            this.description = description;
        }

        @Override
        public void processMatch(Map<String, List<AuditEvent>> match, Context ctx, Collector<AuditAlert> out) {
            Tuple2<String, List<AuditEvent>> first = firstMatch(match);
            if (first == null) {
                return;
            }
            List<AuditEvent> events = first.f1;
            AuditEvent last = events.get(events.size() - 1);
            AuditAlert alert = new AuditAlert();
            alert.setAlertId(UUID.randomUUID().toString());
            alert.setAlertType(alertType);
            alert.setSeverity(severity);
            alert.setResourceId(resourceExtractor.extract(events));
            alert.setModule(last.getModule());
            alert.setCount(events.size());
            alert.setWindow(windowMinutes + "min");
            alert.setTsMs(last.getTsMs() > 0L ? last.getTsMs() : ctx.timestamp());
            alert.setMessage(String.format("%s：%s 在 %d 分钟内命中 %d 次",
                    description, alert.getResourceId(), windowMinutes, events.size()));
            out.collect(alert);
        }
    }

    /**
     * 单事件敏感操作告警处理函数。
     */
    static final class SensitiveAlertFunction extends PatternProcessFunction<AuditEvent, AuditAlert> {

        /** 序列化版本号。 */
        private static final long serialVersionUID = 1L;

        /** 告警级别。 */
        private final String severity;

        /**
         * 构造函数。
         *
         * @param severity 告警级别
         */
        SensitiveAlertFunction(String severity) {
            this.severity = severity;
        }

        @Override
        public void processMatch(Map<String, List<AuditEvent>> match, Context ctx, Collector<AuditAlert> out) {
            Tuple2<String, List<AuditEvent>> first = firstMatch(match);
            if (first == null) {
                return;
            }
            AuditEvent event = first.f1.get(0);
            AuditAlert alert = new AuditAlert();
            alert.setAlertId(UUID.randomUUID().toString());
            alert.setAlertType(ALERT_SENSITIVE_OPERATION);
            alert.setSeverity(severity);
            alert.setResourceId(isBlank(event.getResourceId()) ? loginKey(event) : event.getResourceId());
            alert.setModule(event.getModule());
            alert.setCount(1);
            alert.setWindow("1event");
            alert.setTsMs(event.getTsMs() > 0L ? event.getTsMs() : ctx.timestamp());
            alert.setMessage(String.format("敏感操作：%s 执行 %s（用户 %s，IP %s）",
                    event.getResourceId(), event.getAction(), event.getUserId(), event.getIp()));
            out.collect(alert);
        }
    }

    /**
     * 取出 CEP 匹配结果中的第一个模式分组。
     *
     * @param match 匹配结果
     * @return 模式名与事件列表；无匹配时返回 {@code null}
     */
    private static Tuple2<String, List<AuditEvent>> firstMatch(Map<String, List<AuditEvent>> match) {
        if (match == null) {
            return null;
        }
        for (Map.Entry<String, List<AuditEvent>> entry : match.entrySet()) {
            List<AuditEvent> events = entry.getValue();
            if (events != null && !events.isEmpty()) {
                return Tuple2.of(entry.getKey(), events);
            }
        }
        return null;
    }
}
