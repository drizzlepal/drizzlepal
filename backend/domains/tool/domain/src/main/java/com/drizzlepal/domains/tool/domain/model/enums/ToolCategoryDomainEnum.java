package com.drizzlepal.domains.tool.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

/** 工具类别：用于工具箱分组与筛选。 */
public enum ToolCategoryDomainEnum implements DomainEnum {

    /** 编码解码。 */
    ENCODING,

    /** 加密解密。 */
    CRYPTO,

    /** 格式化（JSON/XML/SQL）。 */
    FORMAT,

    /** 颜色处理。 */
    COLOR,

    /** 路径处理。 */
    PATH,

    /** 图片处理。 */
    IMAGE,

    /** 证件照处理。 */
    ID_PHOTO,

    /** 网络工具。 */
    NETWORK,

    /** 生活工具。 */
    LIFE

}
