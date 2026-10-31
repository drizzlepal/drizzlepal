package com.drizzlepal.domains.common.application.service;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

public final class TreeBuilder {

    private TreeBuilder() {}

    /**
     * 递归构建树形结构。
     *
     * @param all
     *        全部数据源
     * @param parentId
     *        当前层的父节点 ID
     * @param currentParentIdGetter
     *        获取当前节点父 ID 的函数
     * @param currentIdGetter
     *        获取当前节点 ID 的函数
     * @param nodeFactory
     *        节点工厂，接收当前源数据及其子节点列表，返回树节点
     * @return 树节点列表
     */
    public static <S, K, N> List<N> build(List<S> all, K parentId, Function<S, K> currentParentIdGetter,
            Function<S, K> currentIdGetter, BiFunction<S, List<N>, N> nodeFactory) {
        List<N> nodes = new ArrayList<>();
        for (S current : all) {
            if (sameParent(parentId, currentParentIdGetter.apply(current))) {
                List<N> children = build(all, currentIdGetter.apply(current), currentParentIdGetter, currentIdGetter,
                        nodeFactory);
                nodes.add(nodeFactory.apply(current, children));
            }
        }
        return nodes;
    }

    private static <K> boolean sameParent(K expectedParentId, K actualParentId) {
        return expectedParentId == null ? actualParentId == null : expectedParentId.equals(actualParentId);
    }

}
