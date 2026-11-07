package com.drizzlepal.domains.auth.application.model;

import java.util.List;

import com.drizzlepal.domains.auth.application.exception.BackupArchiveInvalidAppException;
import com.drizzlepal.domains.auth.application.exception.BackupExportFailedAppException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.drizzlepal.domains.common.application.model.ApplicationModel;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 备份清单（zip 内 manifest.json）：记录清单版本、导出时间、各表行数与合计， 以及纳入备份的对象存储对象条目与合计（版本 2
 * 起携带，解析旧版本 1 时对象区段为空）。
 */
@Data
@NoArgsConstructor
public class BackupManifestAppModel implements ApplicationModel {

    /** 当前清单格式版本。 */
    public static final int CURRENT_VERSION = 2;

    /** 旧格式（仅数据库、无对象区段）版本号，解析时仍然接受。 */
    public static final int LEGACY_VERSION = 1;

    /**
     * JSON 对象映射器
     */
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * 当前清单格式版本
     */
    private int version;

    /**
     * 创建时间
     */
    private String createdAt;

    /**
     * 表条目列表
     */
    private List<TableEntryAppModel> tables;

    /**
     * 表总数
     */
    private int totalTables;

    /**
     * 总行数
     */
    private long totalRows;

    /**
     * 对象条目列表
     */
    private List<ObjectEntryAppModel> objects;

    /**
     * 对象总数
     */
    private int totalObjects;

    /**
     * 对象总字节数
     */
    private long objectBytes;

    /**
     * 构造备份清单。
     *
     * @param version     清单格式版本
     * @param createdAt   创建时间
     * @param tables      表条目列表
     * @param totalTables 表总数
     * @param totalRows   总行数
     * @param objects     对象条目列表
     * @param totalObjects 对象总数
     * @param objectBytes 对象总字节数
     */
    public BackupManifestAppModel(int version, String createdAt, List<TableEntryAppModel> tables, int totalTables,
            long totalRows, List<ObjectEntryAppModel> objects, int totalObjects, long objectBytes) {
        this.version = version;
        this.createdAt = createdAt;
        this.tables = tables == null ? List.of() : List.copyOf(tables);
        this.totalTables = totalTables;
        this.totalRows = totalRows;
        this.objects = objects == null ? List.of() : List.copyOf(objects);
        this.totalObjects = totalObjects;
        this.objectBytes = objectBytes;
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
        if (manifest.version != CURRENT_VERSION && manifest.version != LEGACY_VERSION) {
            throw new BackupArchiveInvalidAppException("不支持的备份清单版本: " + manifest.version);
        }
        if (manifest.version == LEGACY_VERSION
                && (manifest.objects != null && !manifest.objects.isEmpty())) {
            throw new BackupArchiveInvalidAppException("旧版本清单不允许携带对象区段");
        }
        return manifest;
    }

}
