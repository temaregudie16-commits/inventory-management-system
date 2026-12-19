package com.university.inventory.client.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/** Local image storage for category records, keyed by their existing IDs. */
public final class CategoryImageStore {
    private static final Path DIRECTORY = Path.of(System.getProperty("user.home"), ".university-inventory", "category-images");

    private CategoryImageStore() {}

    public static void save(UUID categoryId, Path source) throws IOException {
        if (categoryId == null) throw new IllegalArgumentException("A saved category is required for its image.");
        int dot = source.getFileName().toString().lastIndexOf('.');
        String extension = dot < 0 ? "" : source.getFileName().toString().substring(dot).toLowerCase(Locale.ROOT);
        if (!extension.matches("\\.(png|jpe?g|gif)")) throw new IllegalArgumentException("Choose a PNG, JPG, or GIF image.");
        Files.createDirectories(DIRECTORY);
        Path target = DIRECTORY.resolve(categoryId + extension);
        Path temporary = DIRECTORY.resolve(categoryId + ".tmp");
        try {
            Files.copy(source, temporary, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
        for (String previous : new String[]{".png", ".jpg", ".jpeg", ".gif"}) {
            Path oldImage = DIRECTORY.resolve(categoryId + previous);
            if (!oldImage.equals(target)) Files.deleteIfExists(oldImage);
        }
    }

    public static Optional<Path> find(UUID categoryId) {
        if (categoryId == null || !Files.isDirectory(DIRECTORY)) return Optional.empty();
        for (String extension : new String[]{".png", ".jpg", ".jpeg", ".gif"}) {
            Path image = DIRECTORY.resolve(categoryId + extension);
            if (Files.isRegularFile(image)) return Optional.of(image);
        }
        return Optional.empty();
    }
}
