package com.drizzlepal.domains.auth.application.model;

import java.util.List;

import com.drizzlepal.domains.auth.domain.model.valueobject.ScriptFileDomainValueObj;
import com.drizzlepal.domains.common.application.model.ApplicationModel;

import lombok.Data;

/**
 * 备份归档（清单 + 按条目顺序的脚本列表 + 对象文件列表，均从 zip 内解析）。
 */
@Data
public class BackupArchiveAppModel implements ApplicationModel {

    /** 备份清单。 */
    BackupManifestAppModel manifest;

    /** 脚本文件列表。 */
    List<ScriptFileDomainValueObj> scripts;

    /** 对象文件列表。 */
    List<BackupObjectFileAppModel> objects;

    /**
     * 构造备份归档。
     *
     * @param manifest 备份清单
     * @param scripts  脚本文件列表
     * @param objects  对象文件列表
     */
    public BackupArchiveAppModel(BackupManifestAppModel manifest, List<ScriptFileDomainValueObj> scripts,
            List<BackupObjectFileAppModel> objects) {
        this.manifest = manifest;
        this.scripts = scripts == null ? List.of() : List.copyOf(scripts);
        this.objects = objects == null ? List.of() : List.copyOf(objects);
    }

}
