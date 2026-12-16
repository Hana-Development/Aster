# Aster

A Paper library plugin with ready-made services for other plugins: scoreboards, timers, configs, SQL and MongoDB storage, Redis
messaging, movement listeners and logging.

## Installation

Put the Aster jar in the server's `plugins/` folder: it ships every module. Your plugin uses the Aster Gradle
plugin, from `https://repo.hanayori.org/releases`. Replace `VERSION` with the
latest release.

### Gradle (Kotlin DSL)

```kotlin
plugins {
    java
    id("org.hanayori.aster") version "VERSION"
}

repositories {
    mavenCentral()
    maven("https://repo.hanayori.org/releases")
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")

    // the modules you use
    compileOnly("org.hanayori:aster-command")
    compileOnly("org.hanayori:aster-hologram")
    compileOnly("org.hanayori:aster-nametag")
    compileOnly("org.hanayori:aster-scoreboard")
    compileOnly("org.hanayori:aster-database")
    compileOnly("org.hanayori:aster-timer")
    compileOnly("org.hanayori:aster-locale")
    compileOnly("org.hanayori:aster-menu")
    compileOnly("org.hanayori:aster-tab")
}
```

### Gradle (Groovy)

```groovy
plugins {
    id 'java'
    id 'org.hanayori.aster' version 'VERSION'
}

repositories {
    mavenCentral()
    maven { url 'https://repo.hanayori.org/releases' }
    maven { url 'https://repo.papermc.io/repository/maven-public/' }
}

dependencies {
    compileOnly 'io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT'

    // the modules you use
    compileOnly 'org.hanayori:aster-command'
    compileOnly 'org.hanayori:aster-hologram'
    compileOnly 'org.hanayori:aster-nametag'
    compileOnly 'org.hanayori:aster-scoreboard'
    compileOnly 'org.hanayori:aster-database'
    compileOnly 'org.hanayori:aster-timer'
    compileOnly 'org.hanayori:aster-locale'
    compileOnly 'org.hanayori:aster-menu'
    compileOnly 'org.hanayori:aster-tab'
}
```

The plugin is hosted on `https://repo.hanayori.org/releases`, not the Gradle Plugin Portal, so add it to `settings.gradle(.kts)`:

```kotlin
pluginManagement {
    repositories {
        maven("https://repo.hanayori.org/releases")
        gradlePluginPortal()
    }
}
```

Build with `./gradlew build`.

### Plugin yml

`main` is your class extending `org.hanayori.aster.plugin.Plugin`. `plugin.yml`:

```yaml
main: com.example.MyPlugin
depend: [ Aster ]
```

or `paper-plugin.yml`:

```yaml
main: com.example.MyPlugin
dependencies:
  server:
    Aster:
      load: BEFORE
      required: true
      join-classpath: true
```

Aster cannot be shaded: every `aster-*` module must stay `compileOnly`, and the Aster plugin must
be installed on the server. The Gradle plugin fails the build if one ends up on the runtime classpath.
