package com.drizzlepal.domains.medgo.staffing.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

/** 医生职称。 */
public enum DoctorTitleDomainEnum implements DomainEnum {

    /** 主任医师。 */
    CHIEF("主任医师"),
    /** 副主任医师。 */
    ASSOCIATE_CHIEF("副主任医师"),
    /** 主治医师。 */
    ATTENDING("主治医师"),
    /** 住院医师。 */
    RESIDENT("住院医师");

    /** 职称中文名。 */
    private final String label;

    DoctorTitleDomainEnum(String label) {
        this.label = label;
    }

    /** 职称中文名。 */
    public String label() {
        return label;
    }

}