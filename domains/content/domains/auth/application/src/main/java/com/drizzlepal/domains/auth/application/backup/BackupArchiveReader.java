package com.drizzlepal.domains.auth.application.backup;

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

import com.drizzlepal.domains.auth.application.exception.BackupArchiveInvalidException;
import com.drizzlepal.domains.auth.domain.port.ScriptFile;
import com.drizzlepal.domains.auth.domain.service.SqlStatementSplitter;

/**
 * 备份 zip 解析器（纯静态工具）：读取 manifest.json 并按条目顺序提取 sql/ 脚本，
 * 对每个条目做 Zip Slip 路径校验（规范化后必须位于目标目录内，否则拒绝）。
 */
public final class BackupArchiveReader {

    private static final String MANIFEST_ENTRY = "manifest.json";

    private static final String SQL_PREFIX = "sql/";

    private BackupArchiveReader() { }

    /**
     * 解析备份 zip 字节流。
     *
     * @param zipBytes
     *        zip 字节内容
     * @return 备份归档（清单 + 按条目顺序的脚本列表）
     * @throws BackupArchiveInvalidException
     *         内容为空、条目路径非法、缺少 manifest.json 或清单格式错误
     */
    public static BackupArchive read(byte[] zipBytes) {
        if (zipBytes == null || zipBytes.length == 0) {
            throw new BackupArchiveInvalidException("备份压缩包内容为空");
        }
        BackupManifest manifest = null;
        List<ScriptFile> scripts = new ArrayList<>();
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
                    manifest = BackupManifest.fromJson(new String(content, StandardCharsets.UTF_8));
                } else if (name.startsWith(SQL_PREFIX) && name.endsWith(".sql")) {
                    List<String> statements = SqlStatementSplitter
                            .split(new String(content, StandardCharsets.UTF_8));
                    if (!statements.isEmpty()) {
                        scripts.add(new ScriptFile(name, statements));
                    }
                }
            }
        } catch (IOException e) {
            throw new BackupArchiveInvalidException("读取备份压缩包失败: " + e.getMessage());
        }
        if (manifest == null) {
            throw new BackupArchiveInvalidException("备份压缩包缺少 manifest.json");
        }
        return new BackupArchive(manifest, scripts);
    }

    /**
     * 校验 zip 条目路径安全（防 Zip Slip）：相对目标目录解析并规范化后必须仍位于目标目录内。
     *
     * @param name
     *        条目名
     * @throws BackupArchiveInvalidException
     *         条目名为空、非法路径或越出目标目录
     */
    static void validateEntryName(String name) {
        if (name == null || name.isBlank()) {
            throw new BackupArchiveInvalidException("备份压缩包存在空条目名");
        }
        Path targetDir = Paths.get("backup-archive").toAbsolutePath().normalize();
        Path resolved;
        try {
            resolved = targetDir.resolve(name).normalize();
        } catch (InvalidPathException e) {
            throw new BackupArchiveInvalidException("非法的压缩包条目路径: " + name);
        }
        if (resolved.equals(targetDir) || !resolved.startsWith(targetDir)) {
            throw new BackupArchiveInvalidException("非法的压缩包条目路径: " + name);
        }
    }

}
