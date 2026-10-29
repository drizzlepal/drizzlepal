package com.drizzlepal.domains.tag.application.model;

import com.drizzlepal.domains.common.application.model.ApplicationModel;

/** 标签缓存区域名常量。 */
public final class TagCacheNamesAppModel implements ApplicationModel {

    /** 标签单项（key=operatorId:tagId）。 */
    public static final String TAG_ITEM = "tag-item";

    /** 类别树（key=operatorId，结果随数据权限按用户固化）。 */
    public static final String CATEGORY_TREE = "tag-category-tree";

    /** 类别+标签树（key=operatorId；schedule 跨域高频消费）。 */
    public static final String TAG_TREE = "tag-tag-tree";

    private TagCacheNamesAppModel() {}

}
