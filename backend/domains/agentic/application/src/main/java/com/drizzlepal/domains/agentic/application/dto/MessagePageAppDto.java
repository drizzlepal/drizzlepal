package com.drizzlepal.domains.agentic.application.dto;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import java.util.List;
import lombok.Data;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 消息分页结果。 */
@Data
public class MessagePageAppDto extends PageResult<MessageAppDto> implements ApplicationDto {

    /** 构造消息分页结果。 */
    public MessagePageAppDto(List<MessageAppDto> records, long total, int page, int size) {
        super(records, total, page, size);
    }
}