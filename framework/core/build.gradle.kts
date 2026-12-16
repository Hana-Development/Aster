dependencies {
    compileOnlyApi("com.github.retrooper:packetevents-spigot:2.14.0") {
        exclude(group = "net.kyori", module = "adventure-api")
        exclude(group = "net.kyori", module = "adventure-key")
        exclude(group = "net.kyori", module = "examination-api")
        exclude(group = "net.kyori", module = "examination-string")
    }
}

dependencies {
    compileOnly("me.clip:placeholderapi:2.11.6")
}
