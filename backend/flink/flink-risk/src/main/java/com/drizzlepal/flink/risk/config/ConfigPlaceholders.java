package com.drizzlepal.flink.risk.config;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 配置占位符解析器：支持 {@code ${VAR}} 与 {@code ${VAR:default}} 两种写法。
 *
 * <p>{@code RiskEngineConfig} 直接把 YAML 映射为 POJO，不会像 Spring 那样做占位符替换，
 * 因此 Kafka 地址等字段可能保留形如 {@code ${KAFKA_BOOTSTRAP:localhost:9092}} 的原样文本。
 * 该工具按“系统属性 → 环境变量 → 默认值”的顺序解析，作业启动与健康检查都通过它取真实值。
 */
public final class ConfigPlaceholders {

    /** 占位符匹配模式：名称为首个冒号之前的片段，其余部分作为默认值。 */
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([^:}]+)(?::([^}]*))?}");

    /** 递归解析的最大层数，防止默认值互相引用导致死循环。 */
    private static final int MAX_DEPTH = 3;

    private ConfigPlaceholders() {
    }

    /**
     * 解析字符串中的全部占位符。
     *
     * @param value 原始配置值，可为 {@code null}
     * @return 解析后的值；输入为 {@code null} 时返回 {@code null}
     */
    public static String resolve(String value) {
        return resolve(value, 0);
    }

    /**
     * 递归解析占位符，未命中的变量使用默认值（可继续包含占位符）。
     *
     * @param value 原始配置值
     * @param depth 当前递归深度
     * @return 解析后的值
     */
    private static String resolve(String value, int depth) {
        if (value == null || depth > MAX_DEPTH) {
            return value;
        }
        Matcher matcher = PLACEHOLDER.matcher(value);
        StringBuilder result = new StringBuilder();
        int cursor = 0;
        boolean replaced = false;
        while (matcher.find()) {
            String name = matcher.group(1).trim();
            String defaultValue = matcher.group(2);
            String resolved = lookup(name);
            if (resolved == null) {
                resolved = defaultValue == null ? matcher.group() : defaultValue;
            }
            result.append(value, cursor, matcher.start()).append(resolved);
            cursor = matcher.end();
            replaced = true;
        }
        result.append(value.substring(cursor));
        String merged = replaced ? result.toString() : value;
        if (replaced && PLACEHOLDER.matcher(merged).find()) {
            return resolve(merged, depth + 1);
        }
        return merged;
    }

    /**
     * 按“系统属性 → 环境变量”顺序查找变量值。
     *
     * @param name 变量名
     * @return 变量值，未定义返回 {@code null}
     */
    private static String lookup(String name) {
        String property = System.getProperty(name);
        if (property != null && !property.isBlank()) {
            return property;
        }
        String env = System.getenv(name);
        if (env != null && !env.isBlank()) {
            return env;
        }
        return null;
    }
}
