package org.hanayori.aster;

import java.util.ArrayList;
import java.util.List;

/**
 * Test stand-in for Aster, records what it injects.
 */
public final class Aster {

    public static final List<Object> INJECTED = new ArrayList<>();

    public static Object inject(Object instance) {
        INJECTED.add(instance);
        return instance;
    }
}
