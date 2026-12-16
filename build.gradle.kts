import com.vanniktech.maven.publish.MavenPublishBaseExtension

plugins {
    id("io.freefair.lombok") version "9.8.3" apply false
    id("com.gradleup.shadow") version "9.6.1" apply false
    id("com.vanniktech.maven.publish") version "0.37.0" apply false
}

val asterModules = listOf(
    "core",
    "command",
    "hologram",
    "nametag",
    "scoreboard",
    "database",
    "timer",
    "locale",
    "menu",
    "tab"
)

configure(asterModules.map { project(":$it") }) {
    pluginManager.apply("java-library")
    pluginManager.apply("io.freefair.lombok")
    pluginManager.apply("com.vanniktech.maven.publish")

    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion = JavaLanguageVersion.of(21)
    }

    dependencies {
        "compileOnly"("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
        when (name) {
            "core" -> {}
            else -> {
                "api"(project(":core"))
                // AsterTest and MockBukkitPatches live in core's tests
                "testImplementation"(rootProject.project(":core").extensions.getByType<SourceSetContainer>()["test"].output)
            }
        }
        "testImplementation"("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
        "testImplementation"("com.github.retrooper:packetevents-spigot:2.14.0")
        "testImplementation"("org.mockbukkit.mockbukkit:mockbukkit-v1.21:4.116.3")
        "testImplementation"("org.mockito:mockito-core:5.24.0")
        "testImplementation"("org.junit.jupiter:junit-jupiter:6.1.3")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    tasks.withType<Test> {
        useJUnitPlatform()
        // Mockito's inline mock maker, loaded as an agent instead of attached at runtime
        jvmArgs("-XX:+EnableDynamicAgentLoading")
    }

    tasks.withType<JavaCompile> {
        options.compilerArgs.add("-parameters")
    }

    extensions.configure<MavenPublishBaseExtension> {
        coordinates(group.toString(), "aster-$name", version.toString())
        pom { description = "Aster $name module." }
    }
}

val localPublishOnly = gradle.startParameter.taskNames.let { tasks ->
    tasks.isNotEmpty() && tasks.all { it.contains("MavenLocal") }
}

allprojects {
    // check Javadoc that exists, don't demand it on every member
    tasks.withType<Javadoc> {
        (options as StandardJavadocDocletOptions).addBooleanOption("Xdoclint:all,-missing", true)
    }

    plugins.withId("com.vanniktech.maven.publish") {
        extensions.configure<MavenPublishBaseExtension> {
            publishToMavenCentral(automaticRelease = true)
            if (!localPublishOnly) {
                signAllPublications()
            }

            pom {
                name = "Aster"
                url = "https://github.com/Hana-Development/Aster"

                licenses {
                    license {
                        name = "MIT License"
                        url = "https://opensource.org/licenses/MIT"
                    }
                }
                developers {
                    developer {
                        id = "Lotiny"
                        name = "Lotiny"
                        url = "https://github.com/Lotiny"
                    }
                }
                scm {
                    url = "https://github.com/Hana-Development/Aster"
                    connection = "scm:git:https://github.com/Hana-Development/Aster.git"
                    developerConnection = "scm:git:ssh://git@github.com/Hana-Development/Aster.git"
                }
            }
        }

        plugins.withId("signing") {
            if (!providers.gradleProperty("signingInMemoryKey").isPresent) {
                extensions.configure<SigningExtension> {
                    useGpgCmd()
                }
            }
        }
    }
}
