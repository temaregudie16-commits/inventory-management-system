package com.university.inventory.client.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/** Stores profile photos locally by user ID, without changing the server schema. */
public final class ProfileImageStore {
    private static final Path DIRECTORY = Path.of(System.getProperty("user.home"), ".university-inventory", "profile-images");

    private ProfileImageStore() {}

    public static void save(UUID userId, Path source) throws IOException {
        if (userId == null) throw new IllegalArgumentException("A user account is required for a profile photo.");
        String extension = extension(source.getFileName().toString());
        Files.createDirectories(DIRECTORY);
        Path target = DIRECTORY.resolve(userId + extension);
        Path temporary = DIRECTORY.resolve(userId + ".tmp");
        try {
            Files.copy(source, temporary, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
        for (String previous : new String[]{".png", ".jpg", ".jpeg", ".gif"}) {
            Path oldImage = DIRECTORY.resolve(userId + previous);
            if (!oldImage.equals(target)) Files.deleteIfExists(oldImage);
        }
    }

    public static Optional<Path> find(UUID userId) {
        if (userId == null || !Files.isDirectory(DIRECTORY)) return Optional.empty();
        for (String extension : new String[]{".png", ".jpg", ".jpeg", ".gif"}) {
            Path image = DIRECTORY.resolve(userId + extension);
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
