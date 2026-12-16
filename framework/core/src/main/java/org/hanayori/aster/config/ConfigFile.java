package org.hanayori.aster.config;

import lombok.Getter;
import org.hanayori.aster.component.Inject;
import org.jetbrains.annotations.NotNull;

public abstract class ConfigFile {

    @Getter
    private final transient String fileName;

    @Getter
    private final transient KeyStyle keyStyle;

    @Inject
    private transient ConfigService service;

    /**
     * @param fileName the file name in the plugin's data folder, {@code .yml} optional
     */
    protected ConfigFile(@NotNull String fileName) {
        this(fileName, KeyStyle.SNAKE_CASE);
    }

    /**
     * @param fileName the file name in the plugin's data folder, {@code .yml} optional
     * @param keyStyle how field names are written as keys, {@link KeyStyle#SNAKE_CASE} by default
     */
    protected ConfigFile(@NotNull String fileName, @NotNull KeyStyle keyStyle) {
        this.fileName = fileName.endsWith(".yml") ? fileName : fileName + ".yml";
        this.keyStyle = keyStyle;
    }

    /**
     * Re-reads this config from disk, see {@link ConfigService#load(ConfigFile)}.
     */
    public void load() {
        this.service.load(this);
    }

    /**
     * Writes this config to disk, see {@link ConfigService#save(ConfigFile)}.
     */
    public void save() {
        this.service.save(this);
    }
}
