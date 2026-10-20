package com.drizzlepal.domains.auth.application.backup;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import com.drizzlepal.domains.auth.application.exception.BackupExportFailedException;

/**
 * 备份 zip 写出器（纯静态工具）：结构为 manifest.json + sql/&lt;schema&gt;/&lt;table&gt;.sql
 * + objects/&lt;bucket&gt;/&lt;objectKey&gt;；脚本条目顺序即导入执行顺序（父表在前），
 * 对象条目跟在脚本之后；条目名做安全校验与清洗，防 Zip Slip。
 */
public final class BackupArchiveWriter {

    private static final String MANIFEST_ENTRY = "manifest.json";

    private static final String OBJECT_ENTRY_PREFIX = "objects/";

    private BackupArchiveWriter() { }

    /**
     * 把清单、各表脚本与对象文件写成单个 zip 字节流。
     *
     * @param manifest
     *        备份清单
     * @param files
     *        各表 SQL 脚本（按导出顺序）
     * @param objectFiles
     *        对象存储文件（可为 null 或空）
     * @return zip 字节内容
     * @throws BackupExportFailedException
     *         写 zip 失败
     */
    public static byte[] write(BackupManifest manifest, List<TableSqlFile> files, List<BackupObjectFile> objectFiles) {
        if (manifest == null) {
            throw new IllegalArgumentException("备份清单不能为空");
        }
        if (files == null) {
            throw new IllegalArgumentException("脚本文件列表不能为空");
        }
        List<BackupObjectFile> objects = objectFiles == null ? List.of() : objectFiles;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
            putEntry(zip, MANIFEST_ENTRY, manifest.toJson().getBytes(StandardCharsets.UTF_8));
            for (TableSqlFile file : files) {
                String entryName = "sql/" + sanitize(file.schema()) + "/" + sanitize(file.table()) + ".sql";
                String header = "-- " + file.schema() + "." + file.table() + " rows=" + file.rows() + "\n";
                putEntry(zip, entryName, (header + file.content()).getBytes(StandardCharsets.UTF_8));
            }
            for (BackupObjectFile objectFile : objects) {
                putEntry(zip, OBJECT_ENTRY_PREFIX + objectEntryName(objectFile), objectFile.content());
            }
        } catch (IOException e) {
            throw new BackupExportFailedException("生成备份压缩包失败: " + e.getMessage(), e);
        }
        return out.toByteArray();
    }

    /**
     * 拼接对象条目相对名（&lt;bucket&gt;/&lt;objectKey&gt;），并校验不包含路径逃逸片段。
     *
     * @param objectFile
     *        对象文件条目
     * @return 相对条目名
     */
    static String objectEntryName(BackupObjectFile objectFile) {
        String bucket = sanitize(objectFile.bucket());
        String key = objectFile.objectKey();
        if (key.startsWith("/") || key.contains("\\")) {
            throw new BackupExportFailedException("备份对象键非法: " + key);
        }
        String[] segments = key.split("/");
        for (String segment : segments) {
            if (segment.isEmpty() || ".".equals(segment) || "..".equals(segment)) {
                throw new BackupExportFailedException("备份对象键非法: " + key);
            }
        }
        return bucket + "/" + key;
    }

    private static void putEntry(ZipOutputStream zip, String name, byte[] content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content);
        zip.closeEntry();
    }

    /**
     * 条目文件名字符清洗：仅保留 ASCII 字母数字、下划线与连字符，其余替换为下划线；
     * 发生过替换时追加原名哈希后缀避免不同名称清洗后冲突。
     *
     * @param name
     *        原始 schema、表名或桶名
     * @return 清洗后的安全文件名
     */
    private static String sanitize(String name) {
        StringBuilder clean = new StringBuilder(name.length());
        for (char c : name.toCharArray()) {
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '-' || c == '_') {
                clean.append(c);
            } else {
                clean.append('_');
            }
        }
        String result = clean.toString();
        if (result.isBlank() || ".".equals(result) || "..".equals(result)) {
            return "_";
        }
        if (result.equals(name)) {
            return result;
        }
        return result + "_" + Integer.toHexString(name.hashCode());
    }

}
