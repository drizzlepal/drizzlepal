package com.drizzlepal.commons.logging.sink;

import java.nio.charset.Charset;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Marker;

import com.drizzlepal.commons.logging.LogMarkers;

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
 *
 * <p>
 * 日志写入 {logPath}/{domain}/{fileName}.log，按天 + 大小滚动压缩，可配置保留天数与总量上限。带分类 Marker
 * 的日志 写入与 Marker 同名的文件（Marker 名小写），如 OPERATION → operation.log、AUDIT →
 * audit.log，也可通过 {@code markerFileNames} 映射指定自定义文件名；无 Marker 的日志写入默认
 * {@code fileName}.log。默认格式自带 [domain] 域标识与 [marker] 分类标识，便于多域、多分类日志区分。
 */
public class FileLogOutputStrategy implements LogOutputStrategy {

    /** 默认日志格式模板，无 Marker 时使用。 */
    private static final String BASE_PATTERN = "%d{yyyy-MM-dd HH:mm:ss.SSS} %5p [%domain%] "
            + "[%t] [%X{traceId:-}] [%X{LogContext.remoteClientIp:--}] %-40.40logger{39} : %m%n%ex";
    /** 带 Marker 分类标识的日志格式模板。 */
    private static final String MARKER_PATTERN = "%d{yyyy-MM-dd HH:mm:ss.SSS} %5p [%domain%] [%marker] "
            + "[%t] [%X{traceId:-}] [%X{LogContext.remoteClientIp:--}] %-40.40logger{39} : %m%n%ex";

    /** 日志域，用于日志目录隔离。 */
    private final String domain;
    /** 日志根路径。 */
    private final String logPath;
    /** 默认日志文件名，不含扩展名。 */
    private final String fileName;
    /** 单个日志文件最大体积。 */
    private final String maxFileSize;
    /** 保留的历史天数。 */
    private final int maxHistory;
    /** 总滚动体积上限。 */
    private final String totalSizeCap;
    /** 自定义日志格式模板，null 则使用内置默认格式。 */
    private final String pattern;
    /** 日志文件字符集。 */
    private final String charset;

    /** Logback 上下文。 */
    private Context context;
    /** 解析后的日志目录，即 logPath/domain。 */
    private String dir;
    /** 解析后的默认日志文件名。 */
    private String baseFileName;
    /** 按文件名缓存的滚动文件 Appender 映射。 */
    private final Map<String, RollingFileAppender<ILoggingEvent>> delegates = new ConcurrentHashMap<>();

    /**
     * 创建文件日志输出策略。
     *
     * @param domain       日志域（用于子目录隔离）
     * @param logPath      日志根路径
     * @param fileName     默认日志文件名（不含扩展名）
     * @param maxFileSize  单文件最大体积
     * @param maxHistory   保留天数
     * @param totalSizeCap 总滚动上限
     * @param pattern      自定义日志格式（null 使用内置默认格式）
     * @param charset      文件字符集
     */
    public FileLogOutputStrategy(String domain, String logPath, String fileName, String maxFileSize, int maxHistory,
            String totalSizeCap, String pattern, String charset) {
        this.domain = domain;
        this.logPath = logPath;
        this.fileName = fileName;
        this.maxFileSize = maxFileSize;
        this.maxHistory = maxHistory;
        this.totalSizeCap = totalSizeCap;
        this.pattern = pattern;
        this.charset = charset;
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
        if (targetFileName == null) {
            RollingFileAppender<ILoggingEvent> delegate = delegates.get(baseFileName);
            if (delegate != null) {
                delegate.doAppend(event);
            }
        } else {
            RollingFileAppender<ILoggingEvent> delegate = delegates.computeIfAbsent(targetFileName,
                    name -> createDelegate(name, true));
            if (delegate != null) {
                delegate.doAppend(event);
            }
            delegate = delegates.get(baseFileName);
            if (delegate != null) {
                delegate.doAppend(event);
            }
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
                return markerName;
            }
        }
        return null;
    }

    private String findMarker(Marker marker) {
        if (marker == null) {
            return null;
        }
        String name = marker.getName();
        if (LogMarkers.isKnownCategory(name)) {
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
