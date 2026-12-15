package com.drizzlepal.flink.risk.cep;

import com.drizzlepal.flink.risk.config.RiskEngineConfig;
import com.drizzlepal.flink.risk.model.RiskEvent;
import org.apache.flink.cep.functions.PatternProcessFunction;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * CEP 检测器基类：统一告警事件的生成方式与配置读取兜底逻辑。
 *
 * <p>各检测器只负责声明模式（{@link org.apache.flink.cep.pattern.Pattern}）与匹配后的告警动作，
 * 告警统一以“原始事件深拷贝 + 追加告警类型 + 补充命中明细属性”的形式向下游发出，
 * 从而保持 {@code RiskEvent} 单一模型贯穿整条链路。
 */
public abstract class CepAlertDetector extends PatternProcessFunction<RiskEvent, RiskEvent> {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 告警类型，写入 {@link RiskEvent#getAlerts()}。 */
    private final String alertType;

    /**
     * 构造 CEP 检测器。
     *
     * @param alertType 告警类型
     */
    protected CepAlertDetector(String alertType) {
        this.alertType = alertType;
    }

    /**
     * 获取告警类型。
     *
     * @return 告警类型
     */
    public String getAlertType() {
        return alertType;
    }

    /**
     * 把触发事件转换为告警事件：深拷贝并追加告警类型。
     *
     * @param trigger 触发事件
     * @return 告警事件
     */
    protected RiskEvent toAlert(RiskEvent trigger) {
        RiskEvent alert = trigger.copy();
        alert.addAlert(alertType);
        return alert;
    }

    /**
     * 读取模式窗口（分钟），配置缺失或非法时回退到默认值。
     *
     * @param config   模式配置
     * @param fallback 默认窗口（分钟）
     * @return 有效窗口（分钟）
     */
    protected static int windowMinutes(RiskEngineConfig.CepPatternConfig config, int fallback) {
        int configured = config == null ? 0 : config.getWindowMinutes();
        return configured > 0 ? configured : fallback;
    }

    /**
     * 读取模式阈值，配置缺失或非法时回退到默认值。
     *
     * @param config   模式配置
     * @param fallback 默认阈值
     * @return 有效阈值
     */
    protected static int threshold(RiskEngineConfig.CepPatternConfig config, int fallback) {
        int configured = config == null ? 0 : config.getThreshold();
        return configured > 0 ? configured : fallback;
    }

    /**
     * 取出匹配结果中的全部事件，缺失时返回空列表。
     *
     * @param match 模式匹配结果
     * @param name  模式名称
     * @return 该模式名下的匹配事件
     */
    protected static List<RiskEvent> matched(Map<String, List<RiskEvent>> match, String name) {
        List<RiskEvent> events = match.get(name);
        return events == null ? new ArrayList<>() : events;
    }

    /**
     * 判断事件是否为登录失败。
     *
     * @param event 事件
     * @return 登录失败返回 {@code true}
     */
    protected static boolean isLoginFail(RiskEvent event) {
        return RiskEvent.TYPE_LOGIN_FAIL.equals(event.getEventType());
    }

    /**
     * 判断事件是否为登录成功。
     *
     * @param event 事件
     * @return 登录成功返回 {@code true}
     */
    protected static boolean isLoginSuccess(RiskEvent event) {
        return RiskEvent.TYPE_LOGIN_SUCCESS.equals(event.getEventType());
    }
}
