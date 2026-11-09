package com.drizzlepal.domains.auth.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import com.drizzlepal.domains.auth.application.exception.BackupArchiveInvalidAppException;
import com.drizzlepal.domains.auth.application.model.BackupArchiveAppModel;
import com.drizzlepal.domains.auth.application.model.BackupManifestAppModel;
import com.drizzlepal.domains.auth.application.model.ObjectEntryAppModel;
import com.drizzlepal.domains.auth.application.model.BackupObjectFileAppModel;
import com.drizzlepal.domains.auth.application.port.BackupArchiveReaderAppPort;
import com.drizzlepal.domains.auth.domain.model.valueobject.ScriptFileDomainValueObj;

/**
 * 备份 zip 解析器（纯静态工具）：读取 manifest.json 并按条目顺序提取 sql/ 脚本与 objects/ 对象文件；对每个条目做 Zip
 * Slip 路径校验（规范化后必须位于目标目录内， 否则拒绝）；对象条目按清单内对象列表的同序配对并校验字节数一致。
 */
public final class BackupArchiveReaderImplInfraPort implements BackupArchiveReaderAppPort, InfrastructurePort {

    /** 备份清单条目名。 */
    private static final String MANIFEST_ENTRY = "manifest.json";

    /** SQL 脚本条目前缀。 */
    private static final String SQL_PREFIX = "sql/";

    /** 对象文件条目前缀。 */
    private static final String OBJECT_PREFIX = "objects/";

    /** 构造备份 zip 解析器（纯静态工具）：读取 manifest.json 并按条目顺序提取 sql/ 脚本与 objects/ 对象文件；对每个条目做 ZipSlip 路径校验（规范化后必须位于目标目录内， 否则拒绝）；对象条目按清单内对象列表的同序配对并校验字节数一致。 */
    public BackupArchiveReaderImplInfraPort() {}

    @Override
    public BackupArchiveAppModel read(byte[] zipBytes) {
        if (zipBytes == null || zipBytes.length == 0) {
            throw new BackupArchiveInvalidAppException("备份压缩包内容为空");
        }
        BackupManifestAppModel manifest = null;
        List<ScriptFileDomainValueObj> scripts = new ArrayList<>();
        List<ObjectEntryBytesInfraPort> rawObjects = new ArrayList<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(zipBytes), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();
                validateEntryName(name);
                if (entry.isDirectory()) {
                    continue;
                }
                byte[] content = zip.readAllBytes();
                if (MANIFEST_ENTRY.equals(name)) {
                    manifest = BackupManifestAppModel.fromJson(new String(content, StandardCharsets.UTF_8));
                } else if (name.startsWith(SQL_PREFIX) && name.endsWith(".sql")) {
                    List<String> statements = split(new String(content, StandardCharsets.UTF_8));
                    if (!statements.isEmpty()) {
                        scripts.add(new ScriptFileDomainValueObj(name, statements));
                    }
                } else if (name.startsWith(OBJECT_PREFIX)) {
                    rawObjects.add(new ObjectEntryBytesInfraPort(name.substring(OBJECT_PREFIX.length()), content));
                }
            }
        } catch (IOException e) {
            throw new BackupArchiveInvalidAppException("读取备份压缩包失败: " + e.getMessage());
        }
        if (manifest == null) {
            throw new BackupArchiveInvalidAppException("备份压缩包缺少 manifest.json");
        }
        List<BackupObjectFileAppModel> objects = pairObjects(manifest, rawObjects);
        return new BackupArchiveAppModel(manifest, scripts, objects);
    }

    /**
     * 按分号把 SQL 脚本拆分为语句列表（保持原有顺序）。
     *
     * @param script
     *        SQL 脚本全文
     * @return 拆分后的语句列表（不含结尾分号）；脚本为空返回空列表
     */
    public static List<String> split(String script) {
        List<String> statements = new ArrayList<>();
        if (script == null || script.isEmpty()) {
            return statements;
        }
        StringBuilder current = new StringBuilder();
        boolean hasContent = false;
        int i = 0;
        while (i < script.length()) {
            char c = script.charAt(i);
            if (c == '-' && i + 1 < script.length() && script.charAt(i + 1) == '-') {
                i = appendLineComment(script, i, current);
                continue;
            }
            if (c == '/' && i + 1 < script.length() && script.charAt(i + 1) == '*') {
                i = appendBlockComment(script, i, current);
                continue;
            }
            if (c == '\'') {
                int end = scanString(script, i, isEscapeString(script, i));
                current.append(script, i, end);
                hasContent = true;
                i = end;
                continue;
            }
            if (c == '"') {
                int end = scanQuotedIdentifier(script, i);
                current.append(script, i, end);
                hasContent = true;
                i = end;
                continue;
            }
            if (c == ';') {
                if (hasContent) {
                    String statement = current.toString().trim();
                    if (!statement.isEmpty()) {
                        statements.add(statement);
                    }
                }
                current.setLength(0);
                hasContent = false;
                i++;
                continue;
            }
            if (!Character.isWhitespace(c)) {
                hasContent = true;
            }
            current.append(c);
            i++;
        }
        if (hasContent) {
            String statement = current.toString().trim();
            if (!statement.isEmpty()) {
                statements.add(statement);
            }
        }
        return statements;
    }

    private static int appendLineComment(String script, int start, StringBuilder current) {
        int lineEnd = script.indexOf('\n', start);
        int end = lineEnd < 0 ? script.length() : lineEnd;
        current.append(script, start, end);
        return end;
    }

    private static int appendBlockComment(String script, int start, StringBuilder current) {
        int marker = script.indexOf("*/", start + 2);
        int end = marker < 0 ? script.length() : marker + 2;
        current.append(script, start, end);
        return end;
    }

    private static boolean isEscapeString(String script, int quoteIndex) {
        int before = quoteIndex - 1;
        if (before < 0 || (script.charAt(before) != 'E' && script.charAt(before) != 'e')) {
            return false;
        }
        int twoBefore = before - 1;
        return twoBefore < 0 || !isIdentifierChar(script.charAt(twoBefore));
    }

    private static boolean isIdentifierChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_' || c == '$';
    }

    private static int scanString(String script, int start, boolean escapeString) {
        int i = start + 1;
        while (i < script.length()) {
            char c = script.charAt(i);
            if (escapeString && c == '\\') {
                i += 2;
                continue;
            }
            if (c == '\'') {
                if (i + 1 < script.length() && script.charAt(i + 1) == '\'') {
                    i += 2;
                    continue;
                }
                return i + 1;
            }
            i++;
        }
        return script.length();
    }

    private static int scanQuotedIdentifier(String script, int start) {
        int i = start + 1;
        while (i < script.length()) {
            char c = script.charAt(i);
            if (c == '"') {
                if (i + 1 < script.length() && script.charAt(i + 1) == '"') {
                    i += 2;
                    continue;
                }
                return i + 1;
            }
            i++;
        }
        return script.length();
    }

    /**
     * 把 zip 内对象条目与清单对象列表按同序配对并校验一致性。
     *
     * @param manifest
     *        备份清单
     * @param rawObjects
     *        zip 内原始对象条目（相对名 + 内容）
     * @return 对象列表
     * @throws BackupArchiveInvalidAppException
     *         清单与对象条目数量或大小不一致、旧版本清单携带对象区段
     */
    private static List<BackupObjectFileAppModel> pairObjects(BackupManifestAppModel manifest,
            List<ObjectEntryBytesInfraPort> rawObjects) {
        boolean legacy = manifest.getVersion() == BackupManifestAppModel.LEGACY_VERSION;
        if (legacy && !rawObjects.isEmpty()) {
            throw new BackupArchiveInvalidAppException("旧版本备份包不允许携带对象条目");
        }
        if (manifest.getObjects().size() != rawObjects.size()) {
            throw new BackupArchiveInvalidAppException(
                    "备份压缩包对象条目数与清单不一致: 清单 " + manifest.getObjects().size() + " / 压缩包 " + rawObjects.size());
        }
        List<BackupObjectFileAppModel> objects = new ArrayList<>(rawObjects.size());
        for (int i = 0; i < rawObjects.size(); i++) {
            ObjectEntryAppModel entry = manifest.getObjects().get(i);
            ObjectEntryBytesInfraPort raw = rawObjects.get(i);
            if (raw.getContent().length != entry.getSize()) {
                throw new BackupArchiveInvalidAppException("备份对象大小与清单不一致: " + entry.getObjectKey());
            }
            objects.add(new BackupObjectFileAppModel(entry.getBucket(), entry.getObjectKey(), entry.getContentType(),
                    raw.getContent()));
        }
        return objects;
    }

    /**
     * 校验 zip 条目路径安全（防 Zip Slip）：相对目标目录解析并规范化后必须仍位于目标目录内。
     *
     * @param name
     *        条目名
     * @throws BackupArchiveInvalidAppException
     *         条目名为空、非法路径或越出目标目录
     */
    static void validateEntryName(String name) {
        if (name == null || name.isBlank()) {
            throw new BackupArchiveInvalidAppException("备份压缩包存在空条目名");
        }
        for (String segment : name.split("/")) {
            if ("..".equals(segment)) {
                throw new BackupArchiveInvalidAppException("非法的压缩包条目路径(包含..): " + name);
            }
        }
        Path targetDir = Paths.get("backup-archive").toAbsolutePath().normalize();
        Path resolved;
        try {
            resolved = targetDir.resolve(name).normalize();
        } catch (InvalidPathException e) {
            throw new BackupArchiveInvalidAppException("非法的压缩包条目路径: " + name);
        }
        if (resolved.equals(targetDir) || !resolved.startsWith(targetDir)) {
            throw new BackupArchiveInvalidAppException("非法的压缩包条目路径: " + name);
        }
    }

}

/**
 * 备份压缩包内的对象存储条目（文件名 + 字节内容），仅供 {@link BackupArchiveReaderImplInfraPort} 内部使用。
 */
class ObjectEntryBytesInfraPort implements InfrastructurePort {

    /** 对象相对路径（zip 内条目名）。 */
    private final String relativeName;

    /** 对象内容字节。 */
    private final byte[] content;

    /**
     * 构造对象存储条目。
     *
     * @param relativeName
     *        对象相对路径
     * @param content
     *        对象内容字节
     */
    ObjectEntryBytesInfraPort(String relativeName, byte[] content) {
        this.relativeName = relativeName;
        this.content = content;
    }

    /**
     * 返回对象相对路径。
     *
     * @return 对象相对路径
     */
    public String getRelativeName() {
        return relativeName;
    }

    /**
     * 返回对象内容字节。
     *
     * @return 对象内容字节
     */
    public byte[] getContent() {
        return content;
    }

}
