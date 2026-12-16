package org.hanayori.aster.util;

import lombok.experimental.UtilityClass;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;

/**
 * File deletion that reports failure as {@code false} instead of throwing.
 */
@UtilityClass
public class FileUtil {

    /**
     * @param path the file to delete
     * @return {@code true} if the file existed and was deleted
     */
    public boolean deleteFile(@NotNull Path path) {
        try {
            return Files.deleteIfExists(path);
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Deletes a directory and everything in it.
     *
     * @param folder the directory to delete
     * @return {@code true} if it was deleted, {@code false} if it was {@code null}, missing, or could not be fully deleted
     */
    public boolean deleteDirectory(File folder) {
        if (folder == null || !folder.exists()) {
            return false;
        }

        try {
            Files.walkFileTree(folder.toPath(), new SimpleFileVisitor<>() {

                @Override
                public @NotNull FileVisitResult visitFile(@NotNull Path file, @NotNull BasicFileAttributes attrs) throws IOException {
                    Files.deleteIfExists(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public @NotNull FileVisitResult postVisitDirectory(@NotNull Path dir, IOException exc) throws IOException {
                    if (exc != null) {
                        throw exc;
                    }

                    Files.deleteIfExists(dir);
                    return FileVisitResult.CONTINUE;
                }
            });
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
