package com.drizzlepal.domains.auth.application.port;

import java.util.List;

import com.drizzlepal.domains.auth.application.model.BackupManifestAppModel;
import com.drizzlepal.domains.auth.application.model.BackupObjectFileAppModel;
import com.drizzlepal.domains.auth.application.model.TableSqlFileAppModel;
import com.drizzlepal.domains.common.application.port.ApplicationPort;

public interface BackupArchiveWriterAppPort extends ApplicationPort {

    /** 写入备份归档文件。 */
    byte[] write(BackupManifestAppModel manifest, List<TableSqlFileAppModel> sqlFiles,
            List<BackupObjectFileAppModel> objectFiles);

}
