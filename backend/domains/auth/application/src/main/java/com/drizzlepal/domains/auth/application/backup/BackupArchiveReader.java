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
 * 备份 zip 解析器（纯静态工具）：读取 manifest.json 并按条目顺序提取 sql/ 脚本与
 * objects/ 对象文件；对每个条目做 Zip Slip 路径校验（规范化后必须位于目标目录内，
 * 否则拒绝）；对象条目按清单内对象列表的同序配对并校验字节数一致。
 */
public final class BackupArchiveReader {

    private static final String MANIFEST_ENTRY = "manifest.json";

    private static final String SQL_PREFIX = "sql/";

    private static final String OBJECT_PREFIX = "objects/";

    private BackupArchiveReader() { }

    /**
     * 解析备份 zip 字节流。
     *
     * @param zipBytes
     *        zip 字节内容
     * @return 备份归档（清单 + 按条目顺序的脚本列表 + 对象文件列表）
     * @throws BackupArchiveInvalidException
     *         内容为空、条目路径非法、缺少 manifest.json、清单格式错误或对象条目与清单不一致
     */
    public static BackupArchive read(byte[] zipBytes) {
        if (zipBytes == null || zipBytes.length == 0) {
            throw new BackupArchiveInvalidException("备份压缩包内容为空");
        }
        BackupManifest manifest = null;
        List<ScriptFile> scripts = new ArrayList<>();
        List<ObjectEntryBytes> rawObjects = new ArrayList<>();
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
                } else if (name.startsWith(OBJECT_PREFIX)) {
                    rawObjects.add(new ObjectEntryBytes(name.substring(OBJECT_PREFIX.length()), content));
                }
            }
        } catch (IOException e) {
            throw new BackupArchiveInvalidException("读取备份压缩包失败: " + e.getMessage());
        }
        if (manifest == null) {
            throw new BackupArchiveInvalidException("备份压缩包缺少 manifest.json");
        }
        List<BackupObjectFile> objects = pairObjects(manifest, rawObjects);
        return new BackupArchive(manifest, scripts, objects);
    }

    /**
     * 把 zip 内对象条目与清单对象列表按同序配对并校验一致性。
     *
     * @param manifest
     *        备份清单
     * @param rawObjects
     *        zip 内原始对象条目（相对名 + 内容）
     * @return 对象列表
     * @throws BackupArchiveInvalidException
     *         清单与对象条目数量或大小不一致、旧版本清单携带对象区段
     */
    private static List<BackupObjectFile> pairObjects(BackupManifest manifest, List<ObjectEntryBytes> rawObjects) {
        boolean legacy = manifest.version() == BackupManifest.LEGACY_VERSION;
        if (legacy && !rawObjects.isEmpty()) {
            throw new BackupArchiveInvalidException("旧版本备份包不允许携带对象条目");
        }
        if (manifest.objects().size() != rawObjects.size()) {
            throw new BackupArchiveInvalidException("备份压缩包对象条目数与清单不一致: 清单 "
                    + manifest.objects().size() + " / 压缩包 " + rawObjects.size());
        }
        List<BackupObjectFile> objects = new ArrayList<>(rawObjects.size());
        for (int i = 0; i < rawObjects.size(); i++) {
            BackupManifest.ObjectEntry entry = manifest.objects().get(i);
            ObjectEntryBytes raw = rawObjects.get(i);
            if (raw.content().length != entry.size()) {
                throw new BackupArchiveInvalidException("备份对象大小与清单不一致: " + entry.objectKey());
            }
            objects.add(new BackupObjectFile(entry.bucket(), entry.objectKey(), entry.contentType(), raw.content()));
        }
        return objects;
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
        for (String segment : name.split("/")) {
            if ("..".equals(segment)) {
                throw new BackupArchiveInvalidException("非法的压缩包条目路径(包含..): " + name);
            }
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

    private record ObjectEntryBytes(String relativeName, byte[] content) { }

}
