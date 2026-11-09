package com.drizzlepal.domains.auth.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import com.drizzlepal.domains.auth.application.exception.BackupExportFailedAppException;
import com.drizzlepal.domains.auth.application.model.BackupManifestAppModel;
import com.drizzlepal.domains.auth.application.model.BackupObjectFileAppModel;
import com.drizzlepal.domains.auth.application.model.TableSqlFileAppModel;
import com.drizzlepal.domains.auth.application.port.BackupArchiveWriterAppPort;

/**
 * 备份 zip 写出器（纯静态工具）：结构为 manifest.json + sql/&lt;schema&gt;/&lt;table&gt;.sql +
 * objects/&lt;bucket&gt;/&lt;objectKey&gt;；脚本条目顺序即导入执行顺序（父表在前），
 * 对象条目跟在脚本之后；条目名做安全校验与清洗，防 Zip Slip。
 */
public final class BackupArchiveWriterImplInfraPort implements BackupArchiveWriterAppPort, InfrastructurePort {

    /** 备份清单条目名。 */
    private static final String MANIFEST_ENTRY = "manifest.json";

    /** 对象条目前缀。 */
    private static final String OBJECT_ENTRY_PREFIX = "objects/";

    /** 构造备份 zip 写出器（纯静态工具）：结构为 manifest.json + sql/&lt;schema&gt;/&lt;table&gt;.sql +objects/&lt;bucket&gt;/&lt;objectKey&gt;；脚本条目顺序即导入执行顺序（父表在前），对象条目跟在脚本之后；条目名做安全校验与清洗，防 Zip Slip。 */
    public BackupArchiveWriterImplInfraPort() {}

    @Override
    public byte[] write(BackupManifestAppModel manifest, List<TableSqlFileAppModel> files,
            List<BackupObjectFileAppModel> objectFiles) {
        if (manifest == null) {
            throw new IllegalArgumentException("备份清单不能为空");
        }
        if (files == null) {
            throw new IllegalArgumentException("脚本文件列表不能为空");
        }
        List<BackupObjectFileAppModel> objects = objectFiles == null ? List.of() : objectFiles;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
            putEntry(zip, MANIFEST_ENTRY, manifest.toJson().getBytes(StandardCharsets.UTF_8));
            for (TableSqlFileAppModel file : files) {
                String entryName = "sql/" + sanitize(file.getSchema()) + "/" + sanitize(file.getTable()) + ".sql";
                String header = "-- " + file.getSchema() + "." + file.getTable() + " rows=" + file.getRows() + "\n";
                putEntry(zip, entryName, (header + file.getContent()).getBytes(StandardCharsets.UTF_8));
            }
            for (BackupObjectFileAppModel objectFile : objects) {
                putEntry(zip, OBJECT_ENTRY_PREFIX + objectEntryName(objectFile), objectFile.getContent());
            }
        } catch (IOException e) {
            throw new BackupExportFailedAppException("生成备份压缩包失败: " + e.getMessage(), e);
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
    static String objectEntryName(BackupObjectFileAppModel objectFile) {
        String bucket = sanitize(objectFile.getBucket());
        String key = objectFile.getObjectKey();
        if (key.startsWith("/") || key.contains("\\")) {
            throw new BackupExportFailedAppException("备份对象键非法: " + key);
        }
        String[] segments = key.split("/");
        for (String segment : segments) {
            if (segment.isEmpty() || ".".equals(segment) || "..".equals(segment)) {
                throw new BackupExportFailedAppException("备份对象键非法: " + key);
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
     * 条目文件名字符清洗：仅保留 ASCII 字母数字、下划线与连字符，其余替换为下划线； 发生过替换时追加原名哈希后缀避免不同名称清洗后冲突。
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
