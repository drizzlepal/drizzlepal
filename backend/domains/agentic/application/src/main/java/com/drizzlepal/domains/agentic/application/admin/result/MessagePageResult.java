package com.drizzlepal.domains.agentic.application.admin.result;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import java.util.List;
import lombok.Data;

/** 消息分页结果。 */
@Data
public class MessagePageResult extends PageResult<MessageResult> {

    public MessagePageResult(List<MessageResult> records, long total, int page, int size) {
        super(records, total, page, size);
    }
}