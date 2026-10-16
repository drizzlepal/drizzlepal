package com.drizzlepal.domains.auth.application.backup;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import com.drizzlepal.domains.auth.application.exception.BackupExportFailedException;

/**
 * 备份 zip 写出器（纯静态工具）：结构为 manifest.json + sql/&lt;schema&gt;/&lt;table&gt;.sql，
 * 脚本条目顺序即导入执行顺序（父表在前），条目名做文件名字符清洗。
 */
public final class BackupArchiveWriter {

    private static final String MANIFEST_ENTRY = "manifest.json";

    private BackupArchiveWriter() { }

    /**
     * 把清单与各表脚本写成单个 zip 字节流。
     *
     * @param manifest
     *        备份清单
     * @param files
     *        各表 SQL 脚本（按导出顺序）
     * @return zip 字节内容
     * @throws BackupExportFailedException
     *         写 zip 失败
     */
    public static byte[] write(BackupManifest manifest, List<TableSqlFile> files) {
        if (manifest == null) {
            throw new IllegalArgumentException("备份清单不能为空");
        }
        if (files == null) {
            throw new IllegalArgumentException("脚本文件列表不能为空");
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
            putEntry(zip, MANIFEST_ENTRY, manifest.toJson().getBytes(StandardCharsets.UTF_8));
            for (TableSqlFile file : files) {
                String entryName = "sql/" + sanitize(file.schema()) + "/" + sanitize(file.table()) + ".sql";
                String header = "-- " + file.schema() + "." + file.table() + " rows=" + file.rows() + "\n";
                putEntry(zip, entryName, (header + file.content()).getBytes(StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new BackupExportFailedException("生成备份压缩包失败: " + e.getMessage(), e);
        }
        return out.toByteArray();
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
     *        原始 schema 或表名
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
