plugins {
    id("java-gradle-plugin")
    id("maven-publish")
}

java {
    withSourcesJar()
    withJavadocJar()
}

dependencies {
    implementation("org.ow2.asm:asm-commons:9.11.1")
    testImplementation("org.junit.jupiter:junit-jupiter:6.1.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile> {
    options.release = 17
}

tasks.jar {
    // read by the plugin to version the aster-* dependencies
    manifest.attributes("Implementation-Version" to version)
}

tasks.test {
    useJUnitPlatform()
}

gradlePlugin {
    plugins.create("aster") {
        id = "org.hanayori.aster"
        implementationClass = "org.hanayori.aster.gradle.AsterGradlePlugin"
    }
}

publishing {
    publications.withType<MavenPublication>().configureEach {
        if (name == "pluginMaven") {
            artifactId = "aster-gradle-plugin"
        }
        pom {
            description = "Fills @Inject fields of objects made with new, without calling Aster.inject()."
        }
    }
}
