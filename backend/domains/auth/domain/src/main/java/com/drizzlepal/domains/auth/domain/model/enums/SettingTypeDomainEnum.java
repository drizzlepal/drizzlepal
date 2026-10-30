package com.drizzlepal.domains.auth.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

/** 设置项类型枚举。 */
public enum SettingTypeDomainEnum implements DomainEnum  {

    /** 字符串 */
    STRING,

    /** 数字 */
    NUMBER,

    /** 布尔值 */
    BOOLEAN,

    /** 颜色 */
    COLOR,

    /** 下拉选择 */
    SELECT,

    /** JSON 对象 */
    JSON

}
