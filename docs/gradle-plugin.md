# gradle-plugin

Plugin id `org.hanayori.aster`, published to `https://repo.hanayori.org/releases` (add `maven("https://repo.hanayori.org/releases")` to `pluginManagement.repositories`).

```kotlin
plugins {
    java
    id("org.hanayori.aster") version "VERSION"
}

dependencies {
    compileOnly("org.hanayori:aster-command")   // no version needed
}
```

What it does when the `java` plugin is applied:

1. **Versions** — any `org.hanayori:aster-*` dependency without a version gets the Gradle plugin's own version.
2. **Core** — adds `org.hanayori:aster-core` to `compileOnly`.
3. **No-shade check** (`checkAsterNotShaded`, before `compileJava`) — fails the build if any `aster-*` module is on the
   runtime classpath. Aster is provided by the server plugin and must stay `compileOnly`.
4. **`@Inject` weaving** (`weaveAsterInject`, after `compileJava`) — inserts `Aster.inject(this)` into constructors of
   classes with `@Inject` fields, so objects created with `new` get injected too.
