package org.hanayori.aster.component;

import org.bukkit.Bukkit;
import org.hanayori.aster.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComponentContainerTest {

    static final List<String> EVENTS = new ArrayList<>();

    interface Store {
    }

    @Service
    @Primary
    static class MemoryStore implements Store {
        MemoryStore() {
            EVENTS.add("memory");
        }

        @PreInit
        void onPreInit() {
            EVENTS.add("preInit");
        }

        @PreDestroy
        void onPreDestroy() {
            EVENTS.add("preDestroy");
        }

        @PostInit
        public void onPostInit() {
            EVENTS.add("setup");
        }

        @PostDestroy
        public void onPostDestroy() {
            EVENTS.add("teardown");
        }
    }

    @Bean
    @Qualifier("disk")
    static class DiskStore implements Store {
        DiskStore() {
            EVENTS.add("disk");
        }
    }

    @Singleton(binds = Runnable.class)
    static class Task implements Runnable {
        @Override
        public void run() {
        }
    }

    @Factory
    static class Ticket {
    }

    record Greeting(String text) {
    }

    @Configuration
    static class Greetings {
        @Bean
        @Qualifier("hello")
        Greeting hello(@Qualifier("disk") Store store) {
            return new Greeting("hello " + store.getClass().getSimpleName());
        }
    }

    static class Consumer {
        @Inject
        Store store;
        @Inject
        @Qualifier("disk")
        Store disk;
    }

    private static ComponentContainer container() {
        EVENTS.clear();
        return new ComponentContainer(null, null, List.of(MemoryStore.class, DiskStore.class, Task.class, Ticket.class, Greetings.class));
    }

    @Test
    void servicesAreEagerAndBeansLazy() {
        ComponentContainer container = container();
        container.start();
        assertEquals(List.of("memory", "preInit", "setup"), EVENTS);

        container.get(DiskStore.class);
        assertEquals(List.of("memory", "preInit", "setup", "disk"), EVENTS);

        container.stop();
        assertEquals(List.of("preDestroy", "teardown"), EVENTS.subList(4, 6));
    }

    @Test
    void primaryAndQualifierPick() {
        ComponentContainer container = container();
        assertSame(container.get(MemoryStore.class), container.get(Store.class));
        assertSame(container.get(DiskStore.class), container.get(Store.class, "disk"));

        Consumer consumer = container.injectFields(new Consumer());
        assertTrue(consumer.store instanceof MemoryStore);
        assertTrue(consumer.disk instanceof DiskStore);
    }

    @Test
    void bindsRestrictAndFactoriesAreFresh() {
        ComponentContainer container = container();
        assertSame(container.get(Runnable.class), container.get(Runnable.class));
        assertThrows(IllegalStateException.class, () -> container.get(Task.class));
        assertNotSame(container.get(Ticket.class), container.get(Ticket.class));
    }

    @Test
    void configurationMethodsProvideWithInjectedParameters() {
        ComponentContainer container = container();
        Greeting greeting = container.get(Greeting.class, "hello");
        assertEquals("hello DiskStore", greeting.text());
        assertSame(greeting, container.get(Greeting.class));
    }

    @Bean
    static class Left {
        @Inject
        Right right;
    }

    @Bean
    static class Right {
        @Inject
        Left left;
    }

    @Bean
    static class Ahead {
        Ahead(Behind behind) {
        }
    }

    @Bean
    static class Behind {
        Behind(Ahead ahead) {
        }
    }

    @Test
    void fieldCyclesResolveButConstructorCyclesFail() {
        ComponentContainer container = new ComponentContainer(null, null, List.of(Left.class, Right.class, Ahead.class, Behind.class));
        Left left = container.get(Left.class);
        assertSame(left, left.right.left);
        assertSame(left.right, container.get(Right.class));
        assertThrows(IllegalStateException.class, () -> container.get(Ahead.class));
    }

    @Test
    void findIsEmptyWhenMissing() {
        ComponentContainer container = container();
        assertSame(container.get(Store.class), container.find(Store.class, null).orElseThrow());
        assertTrue(container.find(Left.class, null).isEmpty());
    }

    static final class StaticUtility {
        @Inject
        private static Store store;
        @Inject
        @Qualifier("disk")
        private static Store disk;

        private StaticUtility() {
            throw new UnsupportedOperationException("utility class");
        }
    }

    static class MixedConsumer {
        @Inject
        static Store staticStore;
        @Inject
        Store instanceStore;
    }

    @Test
    void staticFieldsAreInjectedOnStartAndClearedOnStop() {
        StaticUtility.store = null;
        StaticUtility.disk = null;
        ComponentContainer container = new ComponentContainer(null, null,
            List.of(MemoryStore.class, DiskStore.class, StaticUtility.class));

        assertTrue(container.find(StaticUtility.class, null).isEmpty());
        assertNull(StaticUtility.store);
        assertNull(StaticUtility.disk);

        container.start();
        assertSame(container.get(MemoryStore.class), StaticUtility.store);
        assertSame(container.get(DiskStore.class), StaticUtility.disk);

        container.stop();
        assertNull(StaticUtility.store);
        assertNull(StaticUtility.disk);

        // re-starting re-injects static fields with fresh instances
        container.start();
        assertSame(container.get(MemoryStore.class), StaticUtility.store);
        assertSame(container.get(DiskStore.class), StaticUtility.disk);
        container.stop();
    }

    @Test
    void instanceInjectionSkipsStaticFieldsAndStaticInjectionFillsThem() {
        MixedConsumer.staticStore = null;
        ComponentContainer container = container();

        MixedConsumer consumer = container.injectFields(new MixedConsumer());
        assertTrue(consumer.instanceStore instanceof MemoryStore);
        assertNull(MixedConsumer.staticStore);

        container.injectStaticFields(MixedConsumer.class);
        assertSame(container.get(MemoryStore.class), MixedConsumer.staticStore);
        MixedConsumer.staticStore = null;
    }

    // Folia and Canvas enable plugins before the global region exists, so no thread is the global one yet
    @Test
    void singletonsAreCreatedOnTheEnablingThreadOnly() {
        ComponentContainer container = new ComponentContainer(Mockito.mock(Plugin.class), null, List.of(Task.class, DiskStore.class));

        assertTrue(getOffGlobalThread(container, Runnable.class) instanceof Task);
        CompletableFuture<Object> other = CompletableFuture.supplyAsync(() -> getOffGlobalThread(container, DiskStore.class));
        assertTrue(assertThrows(Exception.class, other::get).getCause() instanceof IllegalStateException);
    }

    private static Object getOffGlobalThread(ComponentContainer container, Class<?> type) {
        // static mocks only apply to the thread that opened them
        try (MockedStatic<Bukkit> bukkit = Mockito.mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::isGlobalTickThread).thenReturn(false);
            return container.get(type);
        }
    }
}
