package com.drizzlepal.commons.utils;

import java.util.Collection;

public class CollectionUtils {

    /**
     * 判断集合是否为空。
     *
     * @param c
     *        集合对象，可以为 null
     * @return 如果集合为 null 或者大小为 0，则返回 true；否则返回 false
     */
    public static boolean isEmpty(Collection<?> c) {
        return c == null || c.size() == 0;
    }

    /**
     * 判断集合是否非空。
     *
     * @param c
     *        集合对象，可以为 null
     * @return 如果集合不为 null 并且大小大于 0，则返回 true；否则返回 false
     */
    public static boolean isNotEmpty(Collection<?> c) {
        return !isEmpty(c);
    }

}
