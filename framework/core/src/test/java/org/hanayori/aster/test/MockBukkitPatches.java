package org.hanayori.aster.test;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.bytebuddy.ByteBuddy;
import net.bytebuddy.agent.ByteBuddyAgent;
import net.bytebuddy.asm.Advice;
import net.bytebuddy.dynamic.loading.ClassReloadingStrategy;
import net.bytebuddy.implementation.bytecode.assign.Assigner;
import org.mockbukkit.mockbukkit.inventory.InventoryMock;
import org.mockbukkit.mockbukkit.scheduler.paper.PaperScheduledTask;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import static net.bytebuddy.matcher.ElementMatchers.named;
import static net.bytebuddy.matcher.ElementMatchers.takesArguments;

/**
 * Fills in MockBukkit methods Aster uses that throw {@code UnimplementedOperationException} (which JUnit reports
 * as skipped, not failed):
 * <ul>
 *     <li>Folia {@code ScheduledTask.cancel()}: the task keeps no handle to its Bukkit task, so cancel only marks it
 *     and {@code run()} skips marked tasks. A cancelled repeating task keeps firing as a no-op.</li>
 *     <li>{@code Inventory.getHolder(boolean)}: same as {@code getHolder()}.</li>
 * </ul>
 */
public final class MockBukkitPatches {

    public static final Set<Object> CANCELLED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static boolean installed;

    private MockBukkitPatches() {
    }

    static synchronized void install() {
        if (installed) {
            return;
        }
        ByteBuddyAgent.install();
        new ByteBuddy().redefine(PaperScheduledTask.class)
            .visit(Advice.to(Cancel.class).on(named("cancel")))
            .visit(Advice.to(Run.class).on(named("run")))
            .make()
            .load(PaperScheduledTask.class.getClassLoader(), ClassReloadingStrategy.fromInstalledAgent());
        new ByteBuddy().redefine(InventoryMock.class)
            .visit(Advice.to(Holder.class).on(named("getHolder").and(takesArguments(1))))
            .make()
            .load(InventoryMock.class.getClassLoader(), ClassReloadingStrategy.fromInstalledAgent());
        installed = true;
    }

    public static final class Cancel {
        @Advice.OnMethodEnter(skipOn = Advice.OnNonDefaultValue.class)
        public static boolean enter(@Advice.This Object task) {
            CANCELLED.add(task);
            return true;
        }

        @Advice.OnMethodExit
        public static void exit(@Advice.Return(readOnly = false, typing = Assigner.Typing.DYNAMIC) Object state) {
            state = ScheduledTask.CancelledState.CANCELLED_BY_CALLER;
        }
    }

    public static final class Run {
        @Advice.OnMethodEnter(skipOn = Advice.OnNonDefaultValue.class)
        public static boolean enter(@Advice.This Object task) {
            return CANCELLED.contains(task);
        }
    }

    public static final class Holder {
        @Advice.OnMethodEnter(skipOn = Advice.OnNonDefaultValue.class)
        public static boolean enter() {
            return true;
        }

        @Advice.OnMethodExit
        public static void exit(@Advice.This InventoryMock inventory,
                                @Advice.Return(readOnly = false, typing = Assigner.Typing.DYNAMIC) Object holder) {
            holder = inventory.getHolder();
        }
    }
}
