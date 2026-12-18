package org.hanayori.aster.gradle;

import org.hanayori.aster.Aster;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class InjectWeaverTest {

    @Test
    void injectsOnNewAndWeavesOnce() throws Exception {
        byte[] woven;
        try (InputStream in = Sample.class.getResourceAsStream("Sample.class")) {
            woven = InjectWeaver.weave(in.readAllBytes());
        }
        assertNotNull(woven);
        assertNull(InjectWeaver.weave(woven));

        Class<?> type = new ClassLoader(getClass().getClassLoader()) {
            Class<?> define() {
                return defineClass(Sample.class.getName(), woven, 0, woven.length);
            }
        }.define();

        Aster.INJECTED.clear();
        Object first = type.getConstructor().newInstance();
        Object second = type.getConstructor(String.class).newInstance("x");
        // this(...) delegates to a constructor that injects, so only once
        Object third = type.getConstructor(int.class).newInstance(1);
        assertEquals(java.util.List.of(first, second, third), Aster.INJECTED);
    }

    @Test
    void skipsClassesWithoutInject() throws Exception {
        try (InputStream in = InjectWeaverTest.class.getResourceAsStream("InjectWeaverTest.class")) {
            assertNull(InjectWeaver.weave(in.readAllBytes()));
        }
    }

    static final class StaticOnlySample {
        @org.hanayori.aster.component.Inject
        private static Object service;
    }

    @Test
    void skipsClassesWithOnlyStaticInject() throws Exception {
        try (InputStream in = StaticOnlySample.class.getResourceAsStream("InjectWeaverTest$StaticOnlySample.class")) {
            assertNull(InjectWeaver.weave(in.readAllBytes()));
        }
    }
}
