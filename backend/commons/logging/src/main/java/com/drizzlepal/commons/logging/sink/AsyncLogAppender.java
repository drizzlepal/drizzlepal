package com.drizzlepal.commons.logging.sink;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import org.slf4j.Marker;

import com.drizzlepal.commons.logging.LogContext;
import com.drizzlepal.commons.logging.LogMarkers;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import ch.qos.logback.core.util.OptionHelper;

/**
 * 异步日志 Appender：日志事件先进入有界队列，由后台工作线程批量投递给输出策略，调用方不阻塞。
 *
 * <p>
 * 默认使用文件策略 {@link FileLogOutputStrategy} 按域写滚动日志；通过 &lt;strategy&gt; 可切换为其他策略
 * （Spring Bean 自动注册 或 {@link LogOutputStrategyProvider} SPI）。支持按 {@link Marker}
 * 分类路由： 通过 &lt;markerStrategies&gt; 配置 marker:strategy 映射，如
 * "AUDIT:db;OPERATION:mq"，命中 Marker 的日志 投递到对应策略，其余投递到默认策略。文件策略还支持通过
 * &lt;markerFileNames&gt; 配置 marker:fileName 映射，把不同 Marker 的日志拆分到不同文件（未配置时按
 * Marker 名 小写推导文件名）。非 file 策略若在启动时尚未注册，会按 1 秒节流重试解析，期间对应日志丢弃。
 */
public class AsyncLogAppender extends AppenderBase<ILoggingEvent> {

    /** 默认日志事件队列容量。 */
    private static final int DEFAULT_QUEUE_SIZE = 1024;
    /** 默认停止时刷新队列的最长等待时间（ms）。 */
    private static final long DEFAULT_MAX_FLUSH_TIME_MS = 1000L;
    /** 策略解析重试的节流间隔（ms）。 */
    private static final long RESOLVE_RETRY_INTERVAL_MS = 1000L;

    /** 日志域。 */
    private String domain;
    /** 默认日志输出策略名。 */
    private String strategy = "file";
    /** Marker 到策略名的映射配置，如 "AUDIT:db;OPERATION:mq"。 */
    private String markerStrategies;
    /** 日志事件队列容量。 */
    private int queueSize = DEFAULT_QUEUE_SIZE;
    /** 日志根路径。 */
    private String logPath = "logs";
    /** 默认日志文件名，不含扩展名。 */
    private String fileName = "app";
    /** 单个日志文件最大体积。 */
    private String maxFileSize = "100MB";
    /** 保留的历史天数。 */
    private int maxHistory = 30;
    /** 总滚动体积上限。 */
    private String totalSizeCap = "1GB";
    /** 自定义日志格式模板，null 则使用内置默认格式。 */
    private String pattern;
    /** 日志文件字符集。 */
    private String charset = StandardCharsets.UTF_8.name();
    /** 停止时刷新队列的最长等待时间（ms）。 */
    private long maxFlushTimeMs = DEFAULT_MAX_FLUSH_TIME_MS;

    /** 日志事件有界阻塞队列。 */
    private BlockingQueue<ILoggingEvent> queue;
    /** 后台投递工作线程。 */
    private Thread worker;
    /** Appender 是否运行中。 */
    private volatile boolean running;
    /** 默认文件日志输出策略实例。 */
    private FileLogOutputStrategy fileStrategy;
    /** Marker 到可选策略名集合的路由映射。 */
    private final Map<String, Set<String>> markerStrategyRoutes = new ConcurrentHashMap<>();
    /** 已按名称解析并启动的策略缓存。 */
    private final Map<String, List<LogOutputStrategy>> resolvedStrategies = new ConcurrentHashMap<>();
    /** 上一次策略解析尝试的时间戳（ms）。 */
    private long lastResolveAttempt;
    /** 已提示缺失策略的名称集合，避免重复告警。 */
    private final Map<String, Boolean> warnedStrategyMissing = new ConcurrentHashMap<>();
    /** 因队列已满而丢弃的日志事件累计数。 */
    private final AtomicLong droppedCount = new AtomicLong();

    /**
     * 设置日志域。
     *
     * @param domain 日志域
     */
    public void setDomain(String domain) {
        this.domain = domain;
    }

    /**
     * 设置默认日志输出策略名。
     *
     * @param strategy 默认策略名
     */
    public void setStrategy(String strategy) {
        this.strategy = strategy;
    }

    /**
     * 设置 Marker 到策略名的映射配置。
     *
     * @param markerStrategies 映射配置，如 "AUDIT:db;OPERATION:mq"
     */
    public void setMarkerStrategies(String markerStrategies) {
        this.markerStrategies = markerStrategies;
    }

    /**
     * 设置日志事件队列容量。
     *
     * @param queueSize 队列容量
     */
    public void setQueueSize(int queueSize) {
        this.queueSize = queueSize;
    }

    /**
     * 设置日志根路径。
     *
     * @param logPath 日志根路径
     */
    public void setLogPath(String logPath) {
        this.logPath = logPath;
    }

    /**
     * 设置默认日志文件名。
     *
     * @param fileName 默认文件名，不含扩展名
     */
    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    /**
     * 设置单个日志文件最大体积。
     *
     * @param maxFileSize 最大体积，如 "100MB"
     */
    public void setMaxFileSize(String maxFileSize) {
        this.maxFileSize = maxFileSize;
    }

    /**
     * 设置保留的历史天数。
     *
     * @param maxHistory 历史天数
     */
    public void setMaxHistory(int maxHistory) {
        this.maxHistory = maxHistory;
    }

    /**
     * 设置总滚动体积上限。
     *
     * @param totalSizeCap 总体积上限，如 "1GB"
     */
    public void setTotalSizeCap(String totalSizeCap) {
        this.totalSizeCap = totalSizeCap;
    }

    /**
     * 设置自定义日志格式模板。
     *
     * @param pattern 日志格式模板，null 则使用内置默认格式
     */
    public void setPattern(String pattern) {
        this.pattern = pattern;
    }

    /**
     * 设置日志文件字符集。
     *
     * @param charset 字符集
     */
    public void setCharset(String charset) {
        this.charset = charset;
    }

    /**
     * 设置停止时刷新队列的最长等待时间。
     *
     * @param maxFlushTimeMs 最长等待时间（ms）
     */
    public void setMaxFlushTimeMs(long maxFlushTimeMs) {
        this.maxFlushTimeMs = maxFlushTimeMs;
    }

    @Override
    public void start() {
        if (isStarted()) {
            return;
        }
        if (OptionHelper.isNullOrEmpty(domain)) {
            addError("domain 未配置，AsyncLogAppender 无法启动");
            return;
        }
        queue = new ArrayBlockingQueue<>(queueSize);
        fileStrategy = new FileLogOutputStrategy(domain, logPath, fileName, maxFileSize, maxHistory, totalSizeCap,
                pattern, charset);
        try {
            fileStrategy.start(getContext());
        } catch (Exception e) {
            addError("文件日志策略初始化失败，AsyncLogAppender 无法启动", e);
            return;
        }
        resolvedStrategies.put("file", List.of(fileStrategy));
        if (OptionHelper.isNullOrEmpty(strategy) || "file".equalsIgnoreCase(strategy)) {
            strategy = "file";
        }
        parseMarkerStrategies();
        running = true;
        worker = new Thread(this::workLoop, "drizzlepal-async-log-" + domain);
        worker.setDaemon(true);
        worker.start();
        super.start();
    }

    private void parseMarkerStrategies() {
        if (OptionHelper.isNullOrEmpty(markerStrategies)) {
            return;
        }
        for (String entry : markerStrategies.split(";")) {
            String[] parts = entry.split(":");
            if (parts.length != 2) {
                addWarn("markerStrategies 配置格式错误，应为 marker:strategy;marker:strategy: " + entry);
                continue;
            }
            markerStrategyRoutes.computeIfAbsent(parts[0].trim(), k -> new HashSet<>()).add(parts[1].trim());
        }
    }

    @Override
    protected void append(ILoggingEvent event) {
        if (!isStarted()) {
            return;
        }
        // 异步消费前必须先固化 MDC/参数/调用栈，否则 worker 线程格式化时主线程可能已清掉 MDC（traceId 丢失）
        event.prepareForDeferredProcessing();
        Boolean hasMark = Optional.ofNullable(event.getMarkerList())
                .map(list -> list.stream().anyMatch(mark -> LogMarkers.isKnownCategory(mark.getName())))
                .orElseGet(() -> false);
        if (hasMark) {
            // todo 存在 Marker, 必须确保日志成功添加到队列
            enqueueMandatory(event);
        } else {
            if (!queue.offer(event)) {
                addWarn("日志队列已满，丢弃 1 条日志，累计丢弃: " + droppedCount.incrementAndGet());
            }
        }
    }

    /** 必须成功的日志(审计/操作等):队列满时阻塞等待,不丢弃。 */
    private void enqueueMandatory(ILoggingEvent event) {
        // worker 线程自己写日志(如策略内部打日志)时不能阻塞等自己消费,否则死锁
        if (Thread.currentThread() == worker) {
            deliver(event);
            return;
        }
        boolean interrupted = false;
        try {
            while (running) {
                try {
                    if (queue.offer(event, 100, TimeUnit.MILLISECONDS)) {
                        return;
                    }
                } catch (InterruptedException e) {
                    // 重要日志不能因中断而丢,记下中断状态,最后恢复
                    interrupted = true;
                }
            }
            // appender 正在停止,worker 可能已退出:同步投递兜底
            deliver(event);
        } finally {
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void workLoop() {
        while (running) {
            ILoggingEvent event;
            try {
                event = queue.take();
            } catch (InterruptedException e) {
                break;
            }
            deliver(event);
        }
        ILoggingEvent event;
        while ((event = queue.poll()) != null) {
            deliver(event);
        }
    }

    private void deliver(ILoggingEvent event) {
        try {
            LogContext.threadExtends(event.getMDCPropertyMap());
            List<LogOutputStrategy> targets = resolveStrategy(resolveStrategyName(event));
            for (LogOutputStrategy target : targets) {
                target.output(event);
            }
        } catch (Exception e) {
            addError("日志输出失败（策略: " + strategy + "）", e);
        }
    }

    private Set<String> resolveStrategyName(ILoggingEvent event) {
        if (markerStrategyRoutes.isEmpty() || event.getMarkerList() == null) {
            return Collections.singleton(strategy);
        }
        for (Marker marker : event.getMarkerList()) {
            Set<String> routed = matchRoute(marker);
            if (routed != null) {
                routed.add(strategy);
                return routed;
            }
        }
        return Collections.singleton(strategy);
    }

    private Set<String> matchRoute(Marker marker) {
        if (marker == null) {
            return null;
        }
        Set<String> routed = markerStrategyRoutes.get(marker.getName());
        if (routed != null) {
            return routed;
        }
        Iterator<Marker> references = marker.iterator();
        while (references.hasNext()) {
            Set<String> childRouted = matchRoute(references.next());
            if (childRouted != null) {
                return childRouted;
            }
        }
        return null;
    }

    private List<LogOutputStrategy> resolveStrategy(Set<String> names) {
        return names.stream().map(name -> {
            List<LogOutputStrategy> result = Collections.emptyList();
            result = resolvedStrategies.get(name);
            if (result != null) {
                return result;
            }
            long now = System.currentTimeMillis();
            if (now - lastResolveAttempt < RESOLVE_RETRY_INTERVAL_MS) {
                return result;
            }
            lastResolveAttempt = now;
            result = LogOutputStrategies.find(name).get();
            if (result == null) {
                if (!warnedStrategyMissing.containsKey(name)) {
                    warnedStrategyMissing.put(name, Boolean.TRUE);
                    addWarn("未找到日志输出策略: " + name + "，相关日志将被丢弃，直到策略注册");
                }
                return result;
            }
            try {
                result.forEach(strategy -> strategy.start(getContext()));
                resolvedStrategies.put(name, result);
                addInfo("日志输出策略已生效: " + name);
            } catch (Exception e) {
                addError("日志输出策略启动失败: " + name, e);
            }
            return resolvedStrategies.get(name);
        }).flatMap(l -> l.stream()).toList();
    }

    @Override
    public void stop() {
        if (!isStarted()) {
            return;
        }
        running = false;
        if (worker != null) {
            worker.interrupt();
            try {
                worker.join(maxFlushTimeMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        resolvedStrategies.values().forEach(l -> l.forEach(i -> i.stop()));
        if (fileStrategy != null) {
            fileStrategy.stop();
        }
        super.stop();
    }

}
