package com.drizzlepal.commons.logging;

import java.nio.charset.Charset;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Marker;

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.encoder.PatternLayoutEncoder;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.util.LogbackMDCAdapter;
import ch.qos.logback.core.Context;
import ch.qos.logback.core.rolling.RollingFileAppender;
import ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy;
import ch.qos.logback.core.util.FileSize;
import ch.qos.logback.core.util.OptionHelper;

/**
 * 默认输出策略：按域写入滚动日志文件，并按 {@link Marker} 分类拆分为不同文件。
 * <p>
 * 日志写入 {logPath}/{domain}/{fileName}.log，按天 + 大小滚动压缩，可配置保留天数与总量上限。带分类 Marker
 * 的日志 写入与 Marker 同名的文件（Marker 名小写），如 OPERATION → operation.log、AUDIT →
 * audit.log，也可通过 {@code markerFileNames} 映射指定自定义文件名；无 Marker 的日志写入默认
 * {@code fileName}.log。默认格式自带 [domain] 域标识与 [marker] 分类标识，便于多域、多分类日志区分。
 */
public class FileLogOutputStrategy implements LogOutputStrategy {

    private static final String BASE_PATTERN = "%d{yyyy-MM-dd HH:mm:ss.SSS} %5p [%domain%] "
            + "[%t] [%X{traceId:-}] %-40.40logger{39} : %m%n%ex";
    private static final String MARKER_PATTERN = "%d{yyyy-MM-dd HH:mm:ss.SSS} %5p [%domain%] [%marker] "
            + "[%t] [%X{traceId:-}] %-40.40logger{39} : %m%n%ex";

    private final String domain;
    private final String logPath;
    private final String fileName;
    private final String maxFileSize;
    private final int maxHistory;
    private final String totalSizeCap;
    private final String pattern;
    private final String charset;
    private final Map<String, String> markerFileNames;

    private Context context;
    private String dir;
    private String baseFileName;
    private final Map<String, RollingFileAppender<ILoggingEvent>> delegates = new ConcurrentHashMap<>();

    public FileLogOutputStrategy(String domain, String logPath, String fileName, String maxFileSize, int maxHistory,
            String totalSizeCap, String pattern, String charset, Map<String, String> markerFileNames) {
        this.domain = domain;
        this.logPath = logPath;
        this.fileName = fileName;
        this.maxFileSize = maxFileSize;
        this.maxHistory = maxHistory;
        this.totalSizeCap = totalSizeCap;
        this.pattern = pattern;
        this.charset = charset;
        this.markerFileNames = markerFileNames == null ? Map.of() : Map.copyOf(markerFileNames);
    }

    @Override
    public String name() {
        return "file";
    }

    @Override
    public void start(Context context) {
        if (context instanceof LoggerContext loggerContext && loggerContext.getMDCAdapter() == null) {
            loggerContext.setMDCAdapter(new LogbackMDCAdapter());
        }
        this.context = context;
        String resolvedLogPath;
        String resolvedFileName;
        try {
            resolvedLogPath = OptionHelper.substVars(logPath, context);
            resolvedFileName = OptionHelper.substVars(fileName, context);
        } catch (Exception e) {
            throw new IllegalStateException("解析日志路径失败: " + logPath, e);
        }
        this.dir = resolvedLogPath + "/" + domain;
        this.baseFileName = resolvedFileName;
        delegates.put(baseFileName, createDelegate(resolvedFileName, false));
    }

    @Override
    public void output(ILoggingEvent event) {
        String targetFileName = resolveFileName(event);
        RollingFileAppender<ILoggingEvent> delegate = targetFileName == null
                ? delegates.get(baseFileName)
                : delegates.computeIfAbsent(targetFileName, name -> createDelegate(name, true));
        if (delegate != null) {
            delegate.doAppend(event);
        }
    }

    @Override
    public void stop() {
        delegates.values().forEach(RollingFileAppender::stop);
        delegates.clear();
    }

    private String resolveFileName(ILoggingEvent event) {
        if (event.getMarkerList() == null) {
            return null;
        }
        for (Marker marker : event.getMarkerList()) {
            String markerName = findMarker(marker);
            if (markerName != null) {
                String override = markerFileNames.get(markerName);
                if (override != null) {
                    return override;
                }
                return sanitize(markerName.toLowerCase(Locale.ROOT));
            }
        }
        return null;
    }

    private String findMarker(Marker marker) {
        if (marker == null) {
            return null;
        }
        String name = marker.getName();
        if (markerFileNames.containsKey(name) || isKnownCategory(name)) {
            return name;
        }
        Iterator<Marker> references = marker.iterator();
        while (references.hasNext()) {
            String child = findMarker(references.next());
            if (child != null) {
                return child;
            }
        }
        return null;
    }

    private boolean isKnownCategory(String markerName) {
        return LogMarkers.OPERATION_NAME.equals(markerName) || LogMarkers.INTERFACE_NAME.equals(markerName)
                || LogMarkers.AUDIT_NAME.equals(markerName);
    }

    private static String sanitize(String name) {
        return name.replaceAll("[^a-z0-9._-]", "_");
    }

    private RollingFileAppender<ILoggingEvent> createDelegate(String targetFileName, boolean isMarkerFile) {
        PatternLayoutEncoder encoder = new PatternLayoutEncoder();
        encoder.setContext(context);
        encoder.setCharset(Charset.forName(charset));
        String base = isMarkerFile ? MARKER_PATTERN : BASE_PATTERN;
        encoder.setPattern(OptionHelper.isNullOrEmpty(pattern) ? base.replace("%domain%", domain) : pattern);
        encoder.start();

        RollingFileAppender<ILoggingEvent> delegate = new RollingFileAppender<>();
        delegate.setContext(context);
        delegate.setFile(dir + "/" + targetFileName + ".log");
        delegate.setEncoder(encoder);

        SizeAndTimeBasedRollingPolicy<ILoggingEvent> policy = new SizeAndTimeBasedRollingPolicy<>();
        policy.setContext(context);
        policy.setParent(delegate);
        policy.setFileNamePattern(dir + "/" + targetFileName + ".%d{yyyy-MM-dd}.%i.log.gz");
        policy.setMaxFileSize(FileSize.valueOf(maxFileSize));
        policy.setMaxHistory(maxHistory);
        policy.setTotalSizeCap(FileSize.valueOf(totalSizeCap));
        policy.start();

        delegate.setRollingPolicy(policy);
        delegate.start();
        return delegate;
    }

}
