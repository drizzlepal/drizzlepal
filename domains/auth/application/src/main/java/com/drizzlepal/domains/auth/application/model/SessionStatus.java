package com.drizzlepal.domains.auth.application.model;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

public enum SessionStatus implements DomainEnum {

    ACTIVE, REVOKED, EXPIRED

}
