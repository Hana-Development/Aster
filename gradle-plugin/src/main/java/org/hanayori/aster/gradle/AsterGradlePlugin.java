package org.hanayori.aster.gradle;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.plugins.JavaPlugin;
import org.gradle.api.tasks.compile.JavaCompile;

public final class AsterGradlePlugin implements Plugin<Project> {

    private static final String GROUP = "org.hanayori";

    @Override
    public void apply(Project project) {
        String version = AsterGradlePlugin.class.getPackage().getImplementationVersion();
        project.getConfigurations().configureEach(configuration -> configuration.getResolutionStrategy().eachDependency(details -> {
            var requested = details.getRequested();
            if (requested.getGroup().equals(GROUP) && requested.getName().startsWith("aster-")
                && (requested.getVersion() == null || requested.getVersion().isEmpty())) {
                details.useVersion(version);
                details.because("Aster Gradle plugin version");
            }
        }));

        project.getPlugins().withType(JavaPlugin.class, java -> {
            // core is supplied by the Aster plugin at runtime
            project.getDependencies().add(JavaPlugin.COMPILE_ONLY_CONFIGURATION_NAME, GROUP + ":aster-core");

            project.getTasks().named(JavaPlugin.COMPILE_JAVA_TASK_NAME, JavaCompile.class,
                task -> {
                    // Aster is provided by the Aster plugin at runtime, never shade it
                    task.doFirst("checkAsterNotShaded", new NoShadeCheck(project.getConfigurations()
                        .getByName(JavaPlugin.RUNTIME_CLASSPATH_CONFIGURATION_NAME).getIncoming().getResolutionResult().getRootComponent()));
                    task.doLast("weaveAsterInject", new InjectWeaver());
                });
        });
    }
}
