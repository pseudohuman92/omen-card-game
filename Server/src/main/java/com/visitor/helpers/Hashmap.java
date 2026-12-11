/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.helpers;

import java.util.LinkedHashMap;

/**
 * @param <Key>
 * @param <Value>
 * @deprecated Use {@link LinkedHashMap} directly. Retained temporarily only for {@code com.visitor.server} compatibility.
 */
@Deprecated
public class Hashmap<Key, Value> extends LinkedHashMap<Key, Value> {


    /**
     *
     */
    public Hashmap() {
    }

    /**
     * @param key
     * @param value
     */
    public Hashmap(Key key, Value value) {
        super.put(key, value);
    }

    /**
     * @param key
     * @param value
     * @return
     */
    public Hashmap<Key, Value> putIn(Key key, Value value) {
        super.put(key, value);
        return this;
    }


    /**
     * @param key
     * @return
     */
    public Hashmap<Key, Value> removeFrom(Key key) {
        super.remove(key);
        return this;
    }

    //This is not random
    public Key getArbitraryKey() {
        if (!isEmpty()) {
            return (Key) keySet().toArray()[0];
        }
        return null;
    }
}
