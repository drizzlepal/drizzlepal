package com.drizzlepal.domains.agentic.application.dto;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import java.util.List;
import lombok.Data;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 会话分页结果。 */
@Data
public class SessionPageAppDto extends PageResult<SessionAppDto> implements ApplicationDto {

    public SessionPageAppDto(List<SessionAppDto> records, long total, int page, int size) {
        super(records, total, page, size);
    }
}