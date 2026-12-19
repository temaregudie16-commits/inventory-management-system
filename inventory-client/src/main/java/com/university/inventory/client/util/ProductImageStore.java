package com.university.inventory.client.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/** Local product-photo storage; images are keyed by item ID and do not alter the API schema. */
public final class ProductImageStore {
    private static final Path DIRECTORY = Path.of(System.getProperty("user.home"), ".university-inventory", "product-images");

    private ProductImageStore() {}

    public static void save(UUID itemId, Path source) throws IOException {
        String extension = extension(source.getFileName().toString());
        Files.createDirectories(DIRECTORY);
        Path target = DIRECTORY.resolve(itemId + extension);
        Path temporary = DIRECTORY.resolve(itemId + ".tmp");
        try {
            Files.copy(source, temporary, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
        for (String previousExtension : new String[]{".png", ".jpg", ".jpeg", ".gif"}) {
            Path oldImage = DIRECTORY.resolve(itemId + previousExtension);
            if (!oldImage.equals(target)) Files.deleteIfExists(oldImage);
        }
    }

    public static Optional<Path> find(UUID itemId) {
        if (itemId == null || !Files.isDirectory(DIRECTORY)) return Optional.empty();
        for (String extension : new String[]{".png", ".jpg", ".jpeg", ".gif"}) {
            Path image = DIRECTORY.resolve(itemId + extension);
            if (Files.isRegularFile(image)) return Optional.of(image);
        }
        return Optional.empty();
    }

    private static String extension(String filename) {
        int dot = filename.lastIndexOf('.');
        String ext = dot < 0 ? "" : filename.substring(dot).toLowerCase(Locale.ROOT);
        if (!ext.matches("\\.(png|jpe?g|gif)")) throw new IllegalArgumentException("Choose a PNG, JPG, or GIF image.");
        return ext;
    }
}
