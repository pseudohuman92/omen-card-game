package com.visitor.card.dsl;

import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types.Knowledge;

import static com.visitor.protocol.Types.Knowledge.*;

/**
 * Compact, type-safe builder for card knowledge requirements, bridging cleanly
 * to {@link CounterMap} without changing card constructor signatures.
 */
public final class KnowledgeCost {
    private KnowledgeCost() {}

    public static CounterMap<Knowledge> none() {
        return new CounterMap<>();
    }

    public static CounterMap<Knowledge> red(int count) {
        return of(RED, count);
    }

    public static CounterMap<Knowledge> blue(int count) {
        return of(BLUE, count);
    }

    public static CounterMap<Knowledge> green(int count) {
        return of(GREEN, count);
    }

    public static CounterMap<Knowledge> yellow(int count) {
        return of(YELLOW, count);
    }

    public static CounterMap<Knowledge> purple(int count) {
        return of(PURPLE, count);
    }

    public static CounterMap<Knowledge> of(Knowledge k1, int c1) {
        CounterMap<Knowledge> map = new CounterMap<>();
        if (k1 != null && c1 > 0) {
            map.add(k1, c1);
        }
        return map;
    }

    public static CounterMap<Knowledge> of(Knowledge k1, int c1, Knowledge k2, int c2) {
        CounterMap<Knowledge> map = of(k1, c1);
        if (k2 != null && c2 > 0) {
            map.add(k2, c2);
        }
        return map;
    }

    public static CounterMap<Knowledge> of(Knowledge k1, int c1, Knowledge k2, int c2, Knowledge k3, int c3) {
        CounterMap<Knowledge> map = of(k1, c1, k2, c2);
        if (k3 != null && c3 > 0) {
            map.add(k3, c3);
        }
        return map;
    }
}
