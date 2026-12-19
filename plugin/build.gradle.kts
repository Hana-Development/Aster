plugins {
    id("java")
    id("com.gradleup.shadow")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
}

dependencies {
    (rootProject.childProjects.keys - setOf("gradle-plugin", "plugin")).forEach { implementation(project(":$it")) }
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
}

tasks {
    jar {
        archiveClassifier.set("plain")
    }

    shadowJar {
        duplicatesStrategy = DuplicatesStrategy.INCLUDE

        archiveFileName.set("${rootProject.name}-${project.version}.jar")
        mergeServiceFiles()

        exclude("plugin.yml")

        append("META-INF/LICENSE")
        append("META-INF/LICENSE.txt")
        append("META-INF/NOTICE")
    }

    processResources {
        val props = mapOf("version" to version)
        // expand isn't tracked, so without this a version bump keeps the old file
        inputs.properties(props)
        filesMatching("paper-plugin.yml") {
            expand(props)
        }
    }
}
