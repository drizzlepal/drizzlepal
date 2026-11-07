package com.drizzlepal.commons.agent.session;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 基于文件的会话持久化存储（JSONL 格式）。
 *
 * <p>
 * 每个会话对应一个文件，每行一个 JSON 事件。 支持跨进程恢复和增量追加。
 * </p>
 *
 * <p>
 * 目录结构：
 * 
 * <pre>
 * {baseDir}/
 *   sessions.json                  # 会话索引（ID → 元数据）
 *   {sessionId}.jsonl              # 会话事件日志
 * </pre>
 * </p>
 */
public class FileSessionStore {

    /** 日志记录器。 */
    private static final Logger log = LoggerFactory.getLogger(FileSessionStore.class);
    /** 通用 JSON 对象类型引用，用于反序列化任意 JSON 对象。 */
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    /** 会话文件存储的根目录。 */
    private final Path baseDir;
    /** JSON 对象映射器，用于会话记录的序列化与反序列化。 */
    private final ObjectMapper objectMapper;

    /**
     * 构造文件会话存储。
     *
     * @param baseDir
     *        存储根目录
     * @param objectMapper
     *        JSON 序列化器
     */
    public FileSessionStore(Path baseDir, ObjectMapper objectMapper) {
        this.baseDir = baseDir;
        this.objectMapper = objectMapper;
    }

    /**
     * 保存会话（完整写入）。
     *
     * @param session
     *        会话
     */
    public void save(Session session) {
        try {
            Files.createDirectories(baseDir);
            Path sessionFile = baseDir.resolve(session.getId() + ".jsonl");

            try (BufferedWriter writer = Files.newBufferedWriter(sessionFile, StandardCharsets.UTF_8)) {
                for (SessionEvent event : session.getEvents()) {
                    Map<String, Object> record = new LinkedHashMap<>();
                    record.put("type", event.getType().name());
                    record.put("timestamp", event.getTimestamp().toString());
                    record.put("data", event.getData());
                    writer.write(objectMapper.writeValueAsString(record));
                    writer.newLine();
                }
            }

            // 更新索引
            updateIndex(session);
            log.debug("会话已保存 id={} events={}", session.getId(), session.size());
        } catch (IOException e) {
            log.error("保存会话失败 id={}", session.getId(), e);
            throw new RuntimeException("保存会话失败: " + e.getMessage(), e);
        }
    }

    /**
     * 追加单个事件到会话文件。
     *
     * @param session
     *        会话
     * @param event
     *        新事件
     */
    public void append(Session session, SessionEvent event) {
        try {
            Files.createDirectories(baseDir);
            Path sessionFile = baseDir.resolve(session.getId() + ".jsonl");

            Map<String, Object> record = new LinkedHashMap<>();
            record.put("type", event.getType().name());
            record.put("timestamp", event.getTimestamp().toString());
            record.put("data", event.getData());

            try (BufferedWriter writer = Files.newBufferedWriter(sessionFile, StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND)) {
                writer.write(objectMapper.writeValueAsString(record));
                writer.newLine();
            }
        } catch (IOException e) {
            log.error("追加会话事件失败 id={}", session.getId(), e);
            throw new RuntimeException("追加会话事件失败: " + e.getMessage(), e);
        }
    }

    /**
     * 加载会话。
     *
     * @param sessionId
     *        会话 ID
     * @return 会话，不存在返回 null
     */
    public Session load(String sessionId) {
        Path sessionFile = baseDir.resolve(sessionId + ".jsonl");
        if (!Files.exists(sessionFile)) {
            return null;
        }

        Session session = new Session(sessionId);
        try (BufferedReader reader = Files.newBufferedReader(sessionFile, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                Map<String, Object> record = objectMapper.readValue(line, MAP_TYPE);
                SessionEvent.EventType type = SessionEvent.EventType.valueOf((String) record.get("type"));
                Instant timestamp = Instant.parse((String) record.get("timestamp"));
                Object data = record.get("data");
                session.append(new SessionEvent(type, timestamp, data));
            }
        } catch (IOException e) {
            log.error("加载会话失败 id={}", sessionId, e);
            throw new RuntimeException("加载会话失败: " + e.getMessage(), e);
        }
        return session;
    }

    /**
     * 列出所有会话 ID。
     *
     * @return 会话 ID 列表
     */
    public List<String> listSessionIds() {
        Path indexPath = baseDir.resolve("sessions.json");
        if (!Files.exists(indexPath)) {
            return List.of();
        }
        try {
            String content = Files.readString(indexPath, StandardCharsets.UTF_8);
            Map<String, Object> index = objectMapper.readValue(content, MAP_TYPE);
            return new ArrayList<>(index.keySet());
        } catch (IOException e) {
            log.warn("读取会话索引失败", e);
            return List.of();
        }
    }

    private void updateIndex(Session session) throws IOException {
        Files.createDirectories(baseDir);
        Path indexPath = baseDir.resolve("sessions.json");

        Map<String, Object> index;
        if (Files.exists(indexPath)) {
            String content = Files.readString(indexPath, StandardCharsets.UTF_8);
            index = objectMapper.readValue(content, MAP_TYPE);
        } else {
            index = new LinkedHashMap<>();
        }

        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("id", session.getId());
        meta.put("events", session.size());
        meta.putAll(session.getMetadata());
        index.put(session.getId(), meta);

        Files.writeString(indexPath, objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(index));
    }
}
