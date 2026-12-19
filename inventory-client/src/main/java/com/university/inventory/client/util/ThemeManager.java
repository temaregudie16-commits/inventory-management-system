package com.university.inventory.client.util;

import javafx.scene.Parent;

import java.util.List;
import java.util.prefs.Preferences;

/** Stores the administrator-selected desktop theme without changing the API or database. */
public final class ThemeManager {
    public record Theme(String id, String label) {
        @Override public String toString() { return label; }
    }

    private static final String KEY = "application-theme";
    private static final Preferences PREFERENCES = Preferences.userNodeForPackage(ThemeManager.class);
    private static final List<Theme> THEMES = List.of(
            new Theme("ocean", "Ocean Blue"),
            new Theme("emerald", "Emerald Green"),
            new Theme("plum", "Royal Plum")
    );

    private ThemeManager() {}

    public static List<Theme> getThemes() { return THEMES; }

    public static Theme getCurrentTheme() {
        String id = PREFERENCES.get(KEY, "ocean");
        return THEMES.stream().filter(theme -> theme.id().equals(id)).findFirst().orElse(THEMES.getFirst());
    }

    public static void apply(Parent root, Theme theme) {
        if (root == null || theme == null) return;
        root.getStyleClass().removeIf(style -> style.startsWith("theme-"));
        root.getStyleClass().add("theme-" + theme.id());
        PREFERENCES.put(KEY, theme.id());
    }
}
