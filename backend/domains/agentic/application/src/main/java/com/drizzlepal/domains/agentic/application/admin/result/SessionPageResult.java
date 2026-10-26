package com.drizzlepal.domains.agentic.application.admin.result;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import java.util.List;
import lombok.Data;

/** 会话分页结果。 */
@Data
public class SessionPageResult extends PageResult<SessionResult> {

    public SessionPageResult(List<SessionResult> records, long total, int page, int size) {
        super(records, total, page, size);
    }
}