package org.hanayori.aster.gradle;

import org.gradle.api.Action;
import org.gradle.api.GradleException;
import org.gradle.api.Task;
import org.gradle.api.artifacts.component.ModuleComponentIdentifier;
import org.gradle.api.artifacts.result.ResolvedComponentResult;
import org.gradle.api.artifacts.result.ResolvedDependencyResult;
import org.gradle.api.provider.Provider;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * Fails the build if an aster-* module is on the runtime classpath, where it would be shaded.
 */
final class NoShadeCheck implements Action<Task> {

    private final Provider<ResolvedComponentResult> root;

    NoShadeCheck(Provider<ResolvedComponentResult> root) {
        this.root = root;
    }

    @Override
    public void execute(Task task) {
        Set<ResolvedComponentResult> seen = new HashSet<>();
        Deque<ResolvedComponentResult> queue = new ArrayDeque<>();
        queue.add(this.root.get());
        while (!queue.isEmpty()) {
            ResolvedComponentResult component = queue.poll();
            if (!seen.add(component)) {
                continue;
            }
            if (component.getId() instanceof ModuleComponentIdentifier id && id.getGroup().equals("org.hanayori")
                && id.getModule().startsWith("aster-")) {
                throw new GradleException(id.getModule() + " must be compileOnly: Aster is provided by the Aster plugin "
                    + "and must not be shaded into your plugin");
            }
            component.getDependencies().forEach(dependency -> {
                if (dependency instanceof ResolvedDependencyResult resolved) {
                    queue.add(resolved.getSelected());
                }
            });
        }
    }
}
