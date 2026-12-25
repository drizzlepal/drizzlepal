package com.drizzlepal.domains.content.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

/** 公开内容排序策略。 */
public enum ContentSortDomainEnum implements DomainEnum {

    /** 热度优先（全站阅览次数）。 */
    HEAT,
    /** 最新优先（更新时间倒序）。 */
    LATEST,
    /** 费曼学习法：登录用户阅览次数与内容标签数之和优先。 */
    FEYNMAN

}
