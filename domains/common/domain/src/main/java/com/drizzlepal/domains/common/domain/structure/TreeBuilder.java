package com.drizzlepal.domains.common.domain.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

public final class TreeBuilder {

    private TreeBuilder() {}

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
