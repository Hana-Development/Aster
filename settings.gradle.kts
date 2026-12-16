@file:Suppress("UnstableApiUsage")

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://repo.codemc.io/repository/maven-public/")
        maven("https://repo.extendedclip.com/releases/")
    }
}

rootProject.name = "Aster"

val modules = listOf(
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
modules.forEach {
    include(it)
    project(":$it").projectDir = file("framework/$it")
}
include("gradle-plugin")
include("plugin")
