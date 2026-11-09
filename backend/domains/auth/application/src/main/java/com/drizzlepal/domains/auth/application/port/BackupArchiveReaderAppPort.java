package com.drizzlepal.domains.auth.application.port;

import com.drizzlepal.domains.auth.application.model.BackupArchiveAppModel;
import com.drizzlepal.domains.common.application.port.ApplicationPort;

public interface BackupArchiveReaderAppPort extends ApplicationPort {

    /** 读取。 */
    BackupArchiveAppModel read(byte[] zipBytes);

}
