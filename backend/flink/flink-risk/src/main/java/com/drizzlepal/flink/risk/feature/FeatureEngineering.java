package com.drizzlepal.flink.risk.feature;

import com.drizzlepal.flink.risk.config.RiskEngineConfig;
import com.drizzlepal.flink.risk.model.RiskEvent;
import org.apache.flink.api.common.functions.RichFlatMapFunction;
import org.apache.flink.api.common.state.MapState;
import org.apache.flink.api.common.state.MapStateDescriptor;
import org.apache.flink.api.common.state.ValueState;
import org.apache.flink.api.common.state.ValueStateDescriptor;
import org.apache.flink.api.common.typeinfo.TypeInformation;
import org.apache.flink.configuration.Configuration;
import org.apache.flink.streaming.api.datastream.SingleOutputStreamOperator;
import org.apache.flink.util.Collector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 实时特征工程算子：按 {@code userId} 维护多窗口聚合计数与多维画像状态，并回写事件属性。
 *
 * <p>窗口来源为 {@code flink.risk.features.windows}（1m/5m/15m/1h/1d），状态为按分钟分桶的
 * {@code MapState<Long, Integer>}，配合 {@link ProfileStateBackend} 提供的 TTL 描述符自动过期。
 * 每个事件输出前写入以下属性：
 * <ul>
 *     <li>{@code login_count_<suffix>}：登录类事件次数（成功 + 失败）</li>
 *     <li>{@code login_fail_count_<suffix>}：登录失败次数</li>
 *     <li>{@code unique_ips_<suffix>} / {@code unique_devices_<suffix>}：去重 IP / 设备数</li>
 *     <li>{@code login_success_rate_<suffix>}：登录成功率</li>
 *     <li>{@code last_login_time} / {@code last_login_ip} / {@code last_login_device}</li>
 * </ul>
 */
public class FeatureEngineering extends RichFlatMapFunction<RiskEvent, RiskEvent> {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 日志记录器。 */
    private static final Logger LOG = LoggerFactory.getLogger(FeatureEngineering.class);

    /** 一分钟的毫秒数。 */
    private static final long MINUTE_MS = 60_000L;

    /** 默认窗口（分钟）：配置缺失时退化为 1 分钟窗口。 */
    private static final int[] DEFAULT_WINDOWS = {1};

    /** 默认窗口后缀。 */
    private static final String[] DEFAULT_SUFFIXES = {"1m"};

    /** 滑动窗口大小（分钟），与 {@link #windowSuffixes} 一一对应。 */
    private final int[] windowMinutes;

    /** 窗口属性后缀，例如 {@code 1m} / {@code 15m} / {@code 1h}。 */
    private final String[] windowSuffixes;

    /** 画像状态描述符构建器。 */
    private final ProfileStateBackend profiles;

    /** 用户登录次数（分钟桶 → 次数）。 */
    private transient MapState<Long, Integer> loginCounts;

    /** 用户登录失败次数（分钟桶 → 次数）。 */
    private transient MapState<Long, Integer> loginFailCounts;

    /** 用户登录成功次数（分钟桶 → 次数）。 */
    private transient MapState<Long, Integer> loginSuccessCounts;

    /** 用户最近出现的 IP（IP → 最近时间戳）。 */
    private transient MapState<String, Long> recentIps;

    /** 用户最近出现的设备（设备指纹 → 最近时间戳）。 */
    private transient MapState<String, Long> recentDevices;

    /** 用户最近一次事件时间。 */
    private transient ValueState<Long> lastSeen;

    /**
     * 构造特征工程算子。
     *
     * @param windowMinutes  窗口大小（分钟）数组
     * @param windowSuffixes 窗口属性后缀数组，长度必须与 {@code windowMinutes} 一致
     * @param profiles       画像状态描述符构建器
     */
    public FeatureEngineering(int[] windowMinutes, String[] windowSuffixes, ProfileStateBackend profiles) {
        if (windowMinutes == null || windowMinutes.length == 0
                || windowSuffixes == null || windowSuffixes.length != windowMinutes.length) {
            throw new IllegalArgumentException("窗口大小与后缀必须一一对应且非空");
        }
        this.windowMinutes = Arrays.copyOf(windowMinutes, windowMinutes.length);
        this.windowSuffixes = Arrays.copyOf(windowSuffixes, windowSuffixes.length);
        this.profiles = profiles == null ? new ProfileStateBackend(0L, 0L, 0L, 0L) : profiles;
    }

    /**
     * 依据引擎配置构建特征工程算子。
     *
     * @param config 风控引擎配置
     * @return 特征工程算子实例
     */
    public static FeatureEngineering from(RiskEngineConfig config) {
        ProfileStateBackend profiles = ProfileStateBackend.from(config);
        RiskEngineConfig.RiskConfig risk = config == null || config.getFlink() == null
                ? null : config.getFlink().getRisk();
        RiskEngineConfig.FeaturesConfig features = risk == null ? null : risk.getFeatures();
        List<RiskEngineConfig.WindowConfig> windows = features == null ? null : features.getWindows();
        if (windows == null || windows.isEmpty()) {
            return new FeatureEngineering(DEFAULT_WINDOWS, DEFAULT_SUFFIXES, profiles);
        }
        int[] minutes = new int[windows.size()];
        String[] suffixes = new String[windows.size()];
        int size = 0;
        for (RiskEngineConfig.WindowConfig window : windows) {
            if (window == null || window.getSizeMinutes() <= 0) {
                continue;
            }
            minutes[size] = window.getSizeMinutes();
            suffixes[size] = windowSuffix(window.getName(), window.getSizeMinutes());
            size++;
        }
        if (size == 0) {
            return new FeatureEngineering(DEFAULT_WINDOWS, DEFAULT_SUFFIXES, profiles);
        }
        return new FeatureEngineering(Arrays.copyOf(minutes, size), Arrays.copyOf(suffixes, size), profiles);
    }

    /**
     * 为事件流挂载特征工程：按 {@code userId} 分组后写入多窗口统计属性。
     *
     * @param events 归一化后的事件流
     * @param config 风控引擎配置
     * @return 带有特征属性的事件流
     */
    public static SingleOutputStreamOperator<RiskEvent> enrich(
            SingleOutputStreamOperator<RiskEvent> events, RiskEngineConfig config) {
        return events.keyBy(RiskEvent::getUserId)
                .flatMap(from(config))
                .name("feature-engineering")
                .uid("feature-engineering")
                .returns(TypeInformation.of(RiskEvent.class));
    }

    @Override
    public void open(Configuration parameters) throws Exception {
        loginCounts = getRuntimeContext().getMapState(profiles.loginCountDescriptor());
        loginFailCounts = getRuntimeContext().getMapState(profiles.loginFailCountDescriptor());
        loginSuccessCounts = getRuntimeContext().getMapState(profiles.loginSuccessCountDescriptor());
        recentIps = getRuntimeContext().getMapState(profiles.ipProfileDescriptor());
        MapStateDescriptor<String, Long> deviceDescriptor = profiles.deviceProfileDescriptor();
        recentDevices = getRuntimeContext().getMapState(deviceDescriptor);
        ValueStateDescriptor<Long> lastSeenDescriptor = profiles.lastSeenDescriptor();
        lastSeen = getRuntimeContext().getState(lastSeenDescriptor);
        LOG.info("特征工程算子启动：窗口={}，用户画像TTL={}ms", Arrays.toString(windowSuffixes),
                profiles.getUserProfileTtlMs());
    }

    @Override
    public void flatMap(RiskEvent event, Collector<RiskEvent> out) throws Exception {
        long ts = event.getTsMs() > 0L ? event.getTsMs() : System.currentTimeMillis();
        long bucket = Math.floorDiv(ts, MINUTE_MS);
        int maxWindowMinutes = maxWindowMinutes();
        Long previousTs = lastSeen.value();
        pruneBuckets(loginCounts, bucket, maxWindowMinutes);
        pruneBuckets(loginFailCounts, bucket, maxWindowMinutes);
        pruneBuckets(loginSuccessCounts, bucket, maxWindowMinutes);
        pruneLastSeen(recentIps, ts, maxWindowMinutes);
        pruneLastSeen(recentDevices, ts, maxWindowMinutes);
        accumulate(event, bucket, ts);
        writeAttributes(event, bucket, ts, previousTs);
        out.collect(event);
    }

    /**
     * 累加当前事件到窗口桶与画像状态。
     *
     * @param event  归一化事件
     * @param bucket 事件所在分钟桶
     * @param ts     事件时间戳（毫秒）
     * @throws Exception 状态访问异常
     */
    private void accumulate(RiskEvent event, long bucket, long ts) throws Exception {
        if (event.isLogin()) {
            increment(loginCounts, bucket);
        }
        if (RiskEvent.TYPE_LOGIN_FAIL.equals(event.getEventType())) {
            increment(loginFailCounts, bucket);
        }
        if (RiskEvent.TYPE_LOGIN_SUCCESS.equals(event.getEventType())) {
            increment(loginSuccessCounts, bucket);
        }
        if (isNotBlank(event.getIp())) {
            recentIps.put(event.getIp(), ts);
        }
        if (isNotBlank(event.getDeviceId())) {
            recentDevices.put(event.getDeviceId(), ts);
        }
        lastSeen.update(ts);
    }

    /**
     * 把多窗口统计写入事件属性。
     *
     * @param event      事件
     * @param bucket     事件所在分钟桶
     * @param ts         事件时间戳（毫秒）
     * @param previousTs 同一用户上一条事件时间戳，无历史时为 {@code null}
     * @throws Exception 状态访问异常
     */
    private void writeAttributes(RiskEvent event, long bucket, long ts, Long previousTs) throws Exception {
        Map<String, String> attributes = event.getAttributes();
        for (int i = 0; i < windowMinutes.length; i++) {
            int window = windowMinutes[i];
            String suffix = windowSuffixes[i];
            int logins = sumWindow(loginCounts.entries(), bucket, window);
            int fails = sumWindow(loginFailCounts.entries(), bucket, window);
            int successes = sumWindow(loginSuccessCounts.entries(), bucket, window);
            attributes.put("login_count_" + suffix, Integer.toString(logins));
            attributes.put("login_fail_count_" + suffix, Integer.toString(fails));
            attributes.put("login_success_count_" + suffix, Integer.toString(successes));
            attributes.put("unique_ips_" + suffix,
                    Integer.toString(countRecent(recentIps.entries(), ts, window)));
            attributes.put("unique_devices_" + suffix,
                    Integer.toString(countRecent(recentDevices.entries(), ts, window)));
            // 仅对登录类事件写入登录成功率，非登录事件（如交易）不参与统计
            if (event.isLogin()) {
                attributes.put("login_success_rate_" + suffix, successRate(successes, fails));
            } else {
                attributes.put("login_success_rate_" + suffix, "0.0000");
            }
        }
        attributes.put("last_login_time", Long.toString(ts));
        attributes.put("event_interval_ms", Long.toString(previousTs == null ? -1L : ts - previousTs));
        if (isNotBlank(event.getIp())) {
            attributes.put("last_login_ip", event.getIp());
        }
        if (isNotBlank(event.getDeviceId())) {
            attributes.put("last_login_device", event.getDeviceId());
        }
    }

    /**
     * 计算登录成功率：无登录样本时视为 1.0。
     *
     * @param successes 成功次数
     * @param fails     失败次数
     * @return 保留四位小数的成功率文本
     */
    private static String successRate(int successes, int fails) {
        int total = successes + fails;
        double rate = total == 0 ? 1.0d : (double) successes / total;
        return String.format(Locale.ROOT, "%.4f", rate);
    }

    /**
     * 统计窗口内的分钟桶累计值（纯函数，便于单元测试）。
     *
     * @param buckets       分钟桶数据
     * @param currentBucket 当前事件所在分钟桶
     * @param windowMinutes 窗口大小（分钟）
     * @return 窗口内累计次数
     */
    public static int sumWindow(Iterable<Map.Entry<Long, Integer>> buckets,
                                long currentBucket, int windowMinutes) {
        long oldest = currentBucket - Math.max(1, windowMinutes) + 1;
        int total = 0;
        for (Map.Entry<Long, Integer> entry : buckets) {
            if (entry.getKey() >= oldest && entry.getKey() <= currentBucket && entry.getValue() != null) {
                total += entry.getValue();
            }
        }
        return total;
    }

    /**
     * 统计窗口内出现过的去重键数量（纯函数，便于单元测试）。
     *
     * @param lastSeen      键 → 最近出现时间
     * @param nowTs         当前事件时间戳（毫秒）
     * @param windowMinutes 窗口大小（分钟）
     * @return 窗口内去重键数量
     */
    public static int countRecent(Iterable<Map.Entry<String, Long>> lastSeen,
                                  long nowTs, int windowMinutes) {
        long oldest = nowTs - Math.max(1, windowMinutes) * MINUTE_MS;
        int total = 0;
        for (Map.Entry<String, Long> entry : lastSeen) {
            if (entry.getValue() != null && entry.getValue() >= oldest) {
                total++;
            }
        }
        return total;
    }

    /**
     * 推导窗口属性后缀，例如 {@code 1min → 1m}、{@code 1hour → 1h}、{@code 1day → 1d}。
     *
     * @param windowName  配置中的窗口名称
     * @param sizeMinutes 窗口大小（分钟）
     * @return 属性后缀
     */
    public static String windowSuffix(String windowName, int sizeMinutes) {
        if (windowName != null && !windowName.isBlank()) {
            String name = windowName.trim().toLowerCase(Locale.ROOT);
            if (name.endsWith("min")) {
                return name.substring(0, name.length() - 3) + "m";
            }
            if (name.endsWith("hour")) {
                return name.substring(0, name.length() - 4) + "h";
            }
            if (name.endsWith("day")) {
                return name.substring(0, name.length() - 3) + "d";
            }
            if (name.endsWith("sec")) {
                return name.substring(0, name.length() - 3) + "s";
            }
            return name;
        }
        if (sizeMinutes > 0 && sizeMinutes % 1440 == 0) {
            return sizeMinutes / 1440 + "d";
        }
        if (sizeMinutes > 0 && sizeMinutes % 60 == 0) {
            return sizeMinutes / 60 + "h";
        }
        return sizeMinutes + "m";
    }

    /**
     * 分钟桶自增。
     *
     * @param state  分钟桶状态
     * @param bucket 分钟桶
     * @throws Exception 状态访问异常
     */
    private static void increment(MapState<Long, Integer> state, long bucket) throws Exception {
        Integer current = state.get(bucket);
        state.put(bucket, current == null ? 1 : current + 1);
    }

    /**
     * 清理超出最大窗口范围的过期分钟桶。
     *
     * @param state            分钟桶状态
     * @param currentBucket    当前分钟桶
     * @param maxWindowMinutes 最大窗口（分钟）
     * @throws Exception 状态访问异常
     */
    private static void pruneBuckets(MapState<Long, Integer> state, long currentBucket,
                                     int maxWindowMinutes) throws Exception {
        long oldest = currentBucket - maxWindowMinutes + 1;
        List<Long> stale = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : state.entries()) {
            if (entry.getKey() < oldest) {
                stale.add(entry.getKey());
            }
        }
        for (Long key : stale) {
            state.remove(key);
        }
    }

    /**
     * 清理超出最大窗口范围的过期去重键。
     *
     * @param state            键 → 最近时间状态
     * @param nowTs            当前事件时间戳
     * @param maxWindowMinutes 最大窗口（分钟）
     * @throws Exception 状态访问异常
     */
    private static void pruneLastSeen(MapState<String, Long> state, long nowTs,
                                      int maxWindowMinutes) throws Exception {
        long oldest = nowTs - maxWindowMinutes * MINUTE_MS;
        List<String> stale = new ArrayList<>();
        for (Map.Entry<String, Long> entry : state.entries()) {
            if (entry.getValue() == null || entry.getValue() < oldest) {
                stale.add(entry.getKey());
            }
        }
        for (String key : stale) {
            state.remove(key);
        }
    }

    /**
     * 最大窗口（分钟），用于状态清理边界。
     *
     * @return 最大窗口分钟数
     */
    private int maxWindowMinutes() {
        int max = 1;
        for (int window : windowMinutes) {
            max = Math.max(max, window);
        }
        return max;
    }

    /**
     * 判断字符串非空。
     *
     * @param value 字符串
     * @return 非空返回 {@code true}
     */
    private static boolean isNotBlank(String value) {
        return value != null && !value.isBlank();
    }
}
