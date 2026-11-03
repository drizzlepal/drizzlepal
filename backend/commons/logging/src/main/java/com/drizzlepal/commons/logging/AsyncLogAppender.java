package com.drizzlepal.commons.logging;

import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Marker;

import com.drizzlepal.commons.logging.sink.FileLogOutputStrategy;
import com.drizzlepal.commons.logging.sink.LogOutputStrategies;
import com.drizzlepal.commons.logging.sink.LogOutputStrategy;
import com.drizzlepal.commons.logging.sink.LogOutputStrategyProvider;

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

    private static final int DEFAULT_QUEUE_SIZE = 1024;
    private static final long DEFAULT_MAX_FLUSH_TIME_MS = 1000L;
    private static final long RESOLVE_RETRY_INTERVAL_MS = 1000L;

    private String domain;
    private String strategy = "file";
    private String markerStrategies;
    private String markerFileNames;
    private int queueSize = DEFAULT_QUEUE_SIZE;
    private String logPath = "logs";
    private String fileName = "app";
    private String maxFileSize = "100MB";
    private int maxHistory = 30;
    private String totalSizeCap = "1GB";
    private String pattern;
    private String charset = StandardCharsets.UTF_8.name();
    private long maxFlushTimeMs = DEFAULT_MAX_FLUSH_TIME_MS;

    private BlockingQueue<ILoggingEvent> queue;
    private Thread worker;
    private volatile boolean running;
    private FileLogOutputStrategy fileStrategy;
    private final Map<String, String> markerStrategyRoutes = new ConcurrentHashMap<>();
    private final Map<String, LogOutputStrategy> resolvedStrategies = new ConcurrentHashMap<>();
    private long lastResolveAttempt;
    private final Map<String, Boolean> warnedStrategyMissing = new ConcurrentHashMap<>();
    private long droppedCount;

    public void setDomain(String domain) {
        this.domain = domain;
    }

    public void setStrategy(String strategy) {
        this.strategy = strategy;
    }

    public void setMarkerStrategies(String markerStrategies) {
        this.markerStrategies = markerStrategies;
    }

    public void setMarkerFileNames(String markerFileNames) {
        this.markerFileNames = markerFileNames;
    }

    public void setQueueSize(int queueSize) {
        this.queueSize = queueSize;
    }

    public void setLogPath(String logPath) {
        this.logPath = logPath;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public void setMaxFileSize(String maxFileSize) {
        this.maxFileSize = maxFileSize;
    }

    public void setMaxHistory(int maxHistory) {
        this.maxHistory = maxHistory;
    }

    public void setTotalSizeCap(String totalSizeCap) {
        this.totalSizeCap = totalSizeCap;
    }

    public void setPattern(String pattern) {
        this.pattern = pattern;
    }

    public void setCharset(String charset) {
        this.charset = charset;
    }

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
                pattern, charset, parseMarkerFileNames());
        try {
            fileStrategy.start(getContext());
        } catch (Exception e) {
            addError("文件日志策略初始化失败，AsyncLogAppender 无法启动", e);
            return;
        }
        resolvedStrategies.put("file", fileStrategy);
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
            markerStrategyRoutes.put(parts[0].trim(), parts[1].trim());
        }
    }

    private Map<String, String> parseMarkerFileNames() {
        Map<String, String> routes = new java.util.HashMap<>();
        if (OptionHelper.isNullOrEmpty(markerFileNames)) {
            return routes;
        }
        for (String entry : markerFileNames.split(";")) {
            String[] parts = entry.split(":");
            if (parts.length != 2) {
                addWarn("markerFileNames 配置格式错误，应为 marker:fileName;marker:fileName: " + entry);
                continue;
            }
            routes.put(parts[0].trim(), parts[1].trim());
        }
        return routes;
    }

    @Override
    protected void append(ILoggingEvent event) {
        if (!isStarted()) {
            return;
        }
        // 异步消费前必须先固化 MDC/参数/调用栈，否则 worker 线程格式化时主线程可能已清掉 MDC（traceId 丢失）
        event.prepareForDeferredProcessing();
        if (!queue.offer(event)) {
            droppedCount++;
            addWarn("日志队列已满，丢弃 1 条日志，累计丢弃: " + droppedCount);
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
            LogOutputStrategy target = resolveStrategy(resolveStrategyName(event));
            if (target != null) {
                target.output(event);
            }
        } catch (Exception e) {
            addError("日志输出失败（策略: " + strategy + "）", e);
        }
    }

    private String resolveStrategyName(ILoggingEvent event) {
        if (markerStrategyRoutes.isEmpty() || event.getMarkerList() == null) {
            return strategy;
        }
        for (Marker marker : event.getMarkerList()) {
            String routed = matchRoute(marker);
            if (routed != null) {
                return routed;
            }
        }
        return strategy;
    }

    private String matchRoute(Marker marker) {
        if (marker == null) {
            return null;
        }
        String routed = markerStrategyRoutes.get(marker.getName());
        if (routed != null) {
            return routed;
        }
        Iterator<Marker> references = marker.iterator();
        while (references.hasNext()) {
            String childRouted = matchRoute(references.next());
            if (childRouted != null) {
                return childRouted;
            }
        }
        return null;
    }

    private LogOutputStrategy resolveStrategy(String name) {
        LogOutputStrategy cached = resolvedStrategies.get(name);
        if (cached != null) {
            return cached;
        }
        long now = System.currentTimeMillis();
        if (now - lastResolveAttempt < RESOLVE_RETRY_INTERVAL_MS) {
            return null;
        }
        lastResolveAttempt = now;
        LogOutputStrategy candidate = LogOutputStrategies.find(name);
        if (candidate == null) {
            if (!warnedStrategyMissing.containsKey(name)) {
                warnedStrategyMissing.put(name, Boolean.TRUE);
                addWarn("未找到日志输出策略: " + name + "，相关日志将被丢弃，直到策略注册");
            }
            return null;
        }
        try {
            candidate.start(getContext());
            resolvedStrategies.put(name, candidate);
            addInfo("日志输出策略已生效: " + name);
        } catch (Exception e) {
            addError("日志输出策略启动失败: " + name, e);
        }
        return resolvedStrategies.get(name);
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
        resolvedStrategies.values().forEach(LogOutputStrategy::stop);
        if (fileStrategy != null) {
            fileStrategy.stop();
        }
        super.stop();
    }

}
