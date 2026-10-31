package com.drizzlepal.domains.auth.application.model;

import java.util.List;

import com.drizzlepal.domains.auth.application.exception.BackupArchiveInvalidAppException;
import com.drizzlepal.domains.auth.application.exception.BackupExportFailedAppException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.drizzlepal.domains.common.application.model.ApplicationModel;

/**
 * 备份清单（zip 内 manifest.json）：记录清单版本、导出时间、各表行数与合计， 以及纳入备份的对象存储对象条目与合计（版本 2
 * 起携带，解析旧版本 1 时对象区段为空）。
 *
 * @param version
 *        清单格式版本（当前为 2；版本 1 为仅数据库备份的旧格式）
 * @param createdAt
 *        导出时间（ISO 文本）
 * @param tables
 *        各表条目（按导出顺序，父表在前）
 * @param totalTables
 *        备份表总数
 * @param totalRows
 *        备份行总数
 * @param objects
 *        对象存储条目列表（可能为空，旧格式无此区段）
 * @param totalObjects
 *        备份对象总数
 * @param objectBytes
 *        备份对象字节总量
 */
public record BackupManifestAppModel(int version, String createdAt, List<TableEntryAppModel> tables, int totalTables,
        long totalRows, List<ObjectEntryAppModel> objects, int totalObjects,
        long objectBytes) implements ApplicationModel {

    /** 当前清单格式版本。 */
    public static final int CURRENT_VERSION = 2;

    /** 旧格式（仅数据库、无对象区段）版本号，解析时仍然接受。 */
    public static final int LEGACY_VERSION = 1;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * 清单内的表级条目。
     *
     * @param schema
     *        schema 名
     * @param table
     *        表名
     * @param rows
     *        该表导出行数
     */
    public record TableEntryAppModel(String schema, String table, long rows) implements ApplicationModel { }

    /**
     * 清单内的对象存储条目。
     *
     * @param bucket
     *        桶名
     * @param objectKey
     *        对象键
     * @param contentType
     *        内容类型（可能为 null）
     * @param size
     *        字节数
     */
    public record ObjectEntryAppModel(String bucket, String objectKey, String contentType,
            long size) implements ApplicationModel {

        /**
         * 构造对象条目并校验必填字段。
         *
         * @param bucket
         *        桶名
         * @param objectKey
         *        对象键
         * @param contentType
         *        内容类型
         * @param size
         *        字节数
         */
        public ObjectEntryAppModel {
            if (bucket == null || bucket.isBlank()) {
                throw new IllegalArgumentException("备份清单对象桶名不能为空");
            }
            if (objectKey == null || objectKey.isBlank()) {
                throw new IllegalArgumentException("备份清单对象键不能为空");
            }
            if (size < 0) {
                throw new IllegalArgumentException("备份清单对象大小不能为负数");
            }
        }

    }

    /**
     * 构造清单并归一化条目列表（表与对象均可为 null，统一收口为空列表）。
     *
     * @param version
     *        清单格式版本
     * @param createdAt
     *        导出时间（ISO 文本）
     * @param tables
     *        表级条目列表
     * @param totalTables
     *        备份表总数
     * @param totalRows
     *        备份行总数
     * @param objects
     *        对象条目列表
     * @param totalObjects
     *        备份对象总数
     * @param objectBytes
     *        备份对象字节总量
     */
    public BackupManifestAppModel {
        tables = tables == null ? List.of() : List.copyOf(tables);
        objects = objects == null ? List.of() : List.copyOf(objects);
        if (totalObjects < 0 || objectBytes < 0) {
            throw new IllegalArgumentException("备份清单对象统计不能为负数");
        }
    }

    /**
     * 序列化为 manifest.json 文本。
     *
     * @return JSON 文本
     */
    public String toJson() {
        try {
            return MAPPER.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            throw new BackupExportFailedAppException("序列化备份清单失败: " + e.getMessage(), e);
        }
    }

    /**
     * 从 manifest.json 文本反序列化并校验格式（版本 1 与 2 受支持）。
     *
     * @param json
     *        JSON 文本
     * @return 备份清单
     * @throws BackupArchiveInvalidAppException
     *         JSON 解析失败或版本不受支持
     */
    public static BackupManifestAppModel fromJson(String json) {
        BackupManifestAppModel manifest;
        try {
            manifest = MAPPER.readValue(json, BackupManifestAppModel.class);
        } catch (JsonProcessingException | IllegalArgumentException e) {
            throw new BackupArchiveInvalidAppException("备份清单 JSON 解析失败: " + e.getMessage());
        }
        if (manifest.version() != CURRENT_VERSION && manifest.version() != LEGACY_VERSION) {
            throw new BackupArchiveInvalidAppException("不支持的备份清单版本: " + manifest.version());
        }
        if (manifest.version() == LEGACY_VERSION && (manifest.objects() != null && !manifest.objects().isEmpty())) {
            throw new BackupArchiveInvalidAppException("旧版本清单不允许携带对象区段");
        }
        return manifest;
    }

}
