package com.drizzlepal.commons.logging;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Context;

import com.drizzlepal.commons.logging.sink.AsyncLogAppender;
import com.drizzlepal.commons.logging.sink.LogOutputStrategies;
import com.drizzlepal.commons.logging.sink.LogOutputStrategy;
import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class AsyncLogAppenderTest {

    @TempDir
    Path tempDir;

    private LoggerContext newContext(String name) {
        LoggerContext context = new LoggerContext();
        context.setName(name);
        context.start();
        return context;
    }

    private Logger attach(LoggerContext context, AsyncLogAppender appender, String loggerName) {
        Logger logger = context.getLogger(loggerName);
        logger.addAppender(appender);
        logger.setLevel(Level.INFO);
        return logger;
    }

    @Test
    void shouldWritePerDomainLogFileByDefault() throws Exception {
        LoggerContext context = newContext("AsyncLogAppenderTest-file");
        AsyncLogAppender appender = new AsyncLogAppender();
        appender.setContext(context);
        appender.setDomain("auth");
        appender.setLogPath(tempDir.toString());
        appender.setFileName("app");
        appender.start();

        assertTrue(appender.isStarted());

        Logger logger = attach(context, appender, "com.drizzlepal.commons.logging.test");
        logger.info("hello {}", "drizzlepal");
        logger.warn("domain log");
        appender.stop();

        Path logFile = tempDir.resolve("auth/app.log");
        boolean exists = Files.exists(logFile);
        String content = exists ? Files.readString(logFile, StandardCharsets.UTF_8) : "";
        TestIo.input("domain", "auth");
        TestIo.output("logFileExists", exists);
        TestIo.output("content", content);
        assertTrue(exists, "按域日志文件应已生成: " + logFile);
        assertTrue(content.contains("[auth]"), "日志内容应包含域标识: " + content);
        assertTrue(content.contains("hello drizzlepal"), "日志内容应包含消息体: " + content);
    }

    @Test
    void shouldDeliverToRegisteredCustomStrategy() {
        RecordingLogOutputStrategy recording = new RecordingLogOutputStrategy();
        LogOutputStrategies.register(recording);
        try {
            LoggerContext context = newContext("AsyncLogAppenderTest-recording");
            AsyncLogAppender appender = new AsyncLogAppender();
            appender.setContext(context);
            appender.setDomain("auth");
            appender.setLogPath(tempDir.toString());
            appender.setStrategy("recording");
            appender.start();

            assertTrue(appender.isStarted());

            Logger logger = attach(context, appender, "com.drizzlepal.commons.logging.custom");
            logger.info("first {}", "message");
            logger.info("second");
            appender.stop();

            TestIo.input("strategy", "recording");
            TestIo.output("recordedMessages", new ArrayList<>(recording.messages));
            assertEquals(List.of("first message", "second"), recording.messages, "自定义策略应收到异步投递的日志事件");
        } finally {
            LogOutputStrategies.unregister(recording.name());
        }
    }

    @Test
    void shouldRouteMarkedEventsToConfiguredStrategy() throws Exception {
        RecordingLogOutputStrategy recording = new RecordingLogOutputStrategy();
        LogOutputStrategies.register(recording);
        try {
            LoggerContext context = newContext("AsyncLogAppenderTest-route");
            AsyncLogAppender appender = new AsyncLogAppender();
            appender.setContext(context);
            appender.setDomain("auth");
            appender.setLogPath(tempDir.toString());
            appender.setStrategy("file");
            appender.setMarkerStrategies(LogMarkers.AUDIT_NAME + ":recording");
            appender.start();

            Logger logger = attach(context, appender, "com.drizzlepal.commons.logging.route");
            logger.info("normal event");
            logger.info(LogMarkers.AUDIT, "audit event");
            appender.stop();

            Path logFile = tempDir.resolve("auth/app.log");
            String content = Files.readString(logFile, StandardCharsets.UTF_8);
            TestIo.input("markerStrategies", LogMarkers.AUDIT_NAME + ":recording");
            TestIo.output("recordedMessages", new ArrayList<>(recording.messages));
            TestIo.output("fileContent", content);
            assertEquals(List.of("audit event"), recording.messages, "带 AUDIT Marker 的日志应路由到 recording 策略");
            assertTrue(content.contains("normal event"), "未带 Marker 的日志应写入文件");
            assertFalse(content.contains("audit event"), "带 AUDIT Marker 的日志不应写入默认文件");
        } finally {
            LogOutputStrategies.unregister(recording.name());
        }
    }

    @Test
    void shouldLogOperationWithMarkerViaLogUtils() throws Exception {
        LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
        context.start();
        RecordingLogOutputStrategy recording = new RecordingLogOutputStrategy();
        LogOutputStrategies.register(recording);
        try {
            AsyncLogAppender appender = new AsyncLogAppender();
            appender.setContext(context);
            appender.setDomain("auth");
            appender.setLogPath(tempDir.toString());
            appender.setStrategy("file");
            appender.setMarkerStrategies(LogMarkers.TRACE_NAME + ":recording");
            appender.start();

            Logger logger = (Logger) LoggerFactory.getLogger(AsyncLogAppenderTest.class);
            logger.addAppender(appender);
            logger.setLevel(Level.INFO);

            LogUtils.trace("user {} logged in", "songyu");
            logger.info("plain message");
            appender.stop();
            logger.detachAppender(appender);

            Path logFile = tempDir.resolve("auth/app.log");
            String content = Files.readString(logFile, StandardCharsets.UTF_8);
            TestIo.input("category", LogMarkers.TRACE_NAME);
            TestIo.output("recordedMessages", new ArrayList<>(recording.messages));
            TestIo.output("fileContent", content);
            assertEquals(List.of("user songyu logged in"), recording.messages, "带 TRACE Marker 的日志应路由到 recording 策略");
            assertTrue(content.contains("plain message"), "常规日志应写入文件");
            assertFalse(content.contains("user songyu logged in"), "追踪日志不应写入默认文件");
        } finally {
            LogOutputStrategies.unregister(recording.name());
        }
    }

    @Test
    void shouldSplitMarkerEventsIntoMarkerNamedFiles() throws Exception {
        LoggerContext context = newContext("AsyncLogAppenderTest-marker-files");
        AsyncLogAppender appender = new AsyncLogAppender();
        appender.setContext(context);
        appender.setDomain("auth");
        appender.setLogPath(tempDir.toString());
        appender.setFileName("app");
        appender.start();

        assertTrue(appender.isStarted());

        Logger logger = attach(context, appender, "com.drizzlepal.commons.logging.markerfile");
        logger.info("plain message");
        logger.info(LogMarkers.TRACE, "trace happened");
        logger.info(LogMarkers.AUDIT, "audit happened");
        appender.stop();

        String appContent = Files.readString(tempDir.resolve("auth/app.log"), StandardCharsets.UTF_8);
        String operationContent = Files.readString(tempDir.resolve("auth/operation.log"), StandardCharsets.UTF_8);
        String auditContent = Files.readString(tempDir.resolve("auth/audit.log"), StandardCharsets.UTF_8);
        TestIo.input("markers", LogMarkers.TRACE_NAME + ";" + LogMarkers.AUDIT_NAME);
        TestIo.output("appContent", appContent);
        TestIo.output("operationContent", operationContent);
        TestIo.output("auditContent", auditContent);
        assertTrue(appContent.contains("plain message"), "无 Marker 日志应写入默认 app.log");
        assertFalse(appContent.contains("operation happened"), "OPERATION 日志不应写入默认 app.log");
        assertFalse(appContent.contains("audit happened"), "AUDIT 日志不应写入默认 app.log");
        assertTrue(operationContent.contains("operation happened"), "OPERATION 日志应写入 operation.log");
        assertTrue(operationContent.contains("[OPERATION]"), "operation.log 应含 OPERATION 标记标识");
        assertTrue(auditContent.contains("audit happened"), "AUDIT 日志应写入 audit.log");
    }

    @Test
    void shouldNotFailWhenStrategyMissing() {
        LoggerContext context = newContext("AsyncLogAppenderTest-missing");
        AsyncLogAppender appender = new AsyncLogAppender();
        appender.setContext(context);
        appender.setDomain("auth");
        appender.setLogPath(tempDir.toString());
        appender.setStrategy("not-exists");
        appender.start();

        assertTrue(appender.isStarted());

        Logger logger = attach(context, appender, "com.drizzlepal.commons.logging.missing");
        logger.info("dropped");
        appender.stop();

        TestIo.input("strategy", "not-exists");
        TestIo.output("isStartedAfterStop", appender.isStarted());
        assertFalse(appender.isStarted(), "停止后 Appender 应处于未启动状态");
    }

    @Test
    void shouldWriteTraceIdIntoFileOutput() throws Exception {
        LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
        context.start();
        AsyncLogAppender appender = new AsyncLogAppender();
        appender.setContext(context);
        appender.setDomain("auth");
        appender.setLogPath(tempDir.toString());
        appender.setFileName("app");
        appender.start();

        Logger logger = (Logger) LoggerFactory.getLogger(AsyncLogAppenderTest.class);
        logger.addAppender(appender);
        logger.setLevel(Level.INFO);
        try {
            MDC.put(TraceId.KEY, "trace-12345");
            logger.info("request with trace");
        } finally {
            MDC.remove(TraceId.KEY);
            appender.stop();
            logger.detachAppender(appender);
        }

        Path logFile = tempDir.resolve("auth/app.log");
        String content = Files.readString(logFile, StandardCharsets.UTF_8);
        TestIo.input("traceId", "trace-12345");
        TestIo.output("fileContent", content);
        assertTrue(content.contains("trace-12345"), "文件日志应包含 MDC 中的 traceId: " + content);
    }

    @Test
    void shouldRefuseToStartWithoutDomain() {
        LoggerContext context = newContext("AsyncLogAppenderTest-no-domain");
        AsyncLogAppender appender = new AsyncLogAppender();
        appender.setContext(context);
        appender.start();

        TestIo.input("domain", (Object) null);
        TestIo.output("isStarted", appender.isStarted());
        assertFalse(appender.isStarted(), "未配置 domain 时不应启动");
    }

    static class RecordingLogOutputStrategy implements LogOutputStrategy {

        final List<String> messages = Collections.synchronizedList(new ArrayList<>());

        @Override
        public String name() {
            return "recording";
        }

        @Override
        public void start(Context context) {}

        @Override
        public void output(ILoggingEvent event) {
            messages.add(event.getFormattedMessage());
        }
    }

}
