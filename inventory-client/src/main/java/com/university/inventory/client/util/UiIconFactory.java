package com.university.inventory.client.util;

import javafx.scene.shape.SVGPath;

import java.util.Map;

/** Small dependency-free vector icon set used by the JavaFX shell and dashboard. */
public final class UiIconFactory {
    private static final Map<String, String> PATHS = Map.ofEntries(
            Map.entry("dashboard", "M3 3h8v8H3z M13 3h8v5h-8z M13 10h8v11h-8z M3 13h8v8H3z"),
            Map.entry("items", "M4 4h16v16H4z M8 8h8v2H8z M8 12h8v2H8z M8 16h5v1H8z"),
            Map.entry("categories", "M4 4h6v6H4z M14 4h6v6h-6z M4 14h6v6H4z M14 14h6v6h-6z"),
            Map.entry("transactions", "M4 7h13l-3-3 1.4-1.4L21 8l-5.6 5.4L14 12l3-3H4z M20 17H7l3 3-1.4 1.4L3 16l5.6-5.4L10 12l-3 3h13z"),
            Map.entry("stock-in", "M11 3h2v12l4-4 1.4 1.4L12 19l-6.4-6.6L7 11l4 4z M4 20h16v2H4z"),
            Map.entry("stock-out", "M11 21h2V9l4 4 1.4-1.4L12 5l-6.4 6.6L7 13l4-4z M4 2h16v2H4z"),
            Map.entry("alerts", "M12 2 1.5 21h21L12 2zm0 5 1 7h-2l1-7zm0 10a1.3 1.3 0 1 0 0 2.6 1.3 1.3 0 0 0 0-2.6z"),
            Map.entry("users", "M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zm-8 9a8 8 0 0 1 16 0z"),
            Map.entry("reports", "M4 3h16v18H4z M7 7h10v2H7z M7 11h10v2H7z M7 15h6v2H7z"),
            Map.entry("settings", "M19.4 13a7.8 7.8 0 0 0 0-2l2-1.5-2-3.5-2.4 1a7.8 7.8 0 0 0-1.7-1L15 3h-6l-.4 3a7.8 7.8 0 0 0-1.7 1l-2.4-1-2 3.5 2 1.5a7.8 7.8 0 0 0 0 2l-2 1.5 2 3.5 2.4-1a7.8 7.8 0 0 0 1.7 1L9 22h6l.4-3a7.8 7.8 0 0 0 1.7-1l2.4 1 2-3.5z M12 15.5a3.5 3.5 0 1 1 0-7 3.5 3.5 0 0 1 0 7z"),
            Map.entry("search", "M10 3a7 7 0 1 0 4.4 12.4l5.1 5.1 1.4-1.4-5.1-5.1A7 7 0 0 0 10 3zm0 2a5 5 0 1 1 0 10 5 5 0 0 1 0-10z"),
            Map.entry("bell", "M12 22a2.5 2.5 0 0 0 2.4-2h-4.8a2.5 2.5 0 0 0 2.4 2zm7-5-2-2v-5a5 5 0 0 0-4-4.9V4a1 1 0 0 0-2 0v1.1A5 5 0 0 0 7 10v5l-2 2v1h14z"),
            Map.entry("eye", "M12 5c-5 0-9.2 3.1-11 7 1.8 3.9 6 7 11 7s9.2-3.1 11-7c-1.8-3.9-6-7-11-7zm0 12a5 5 0 1 1 0-10 5 5 0 0 1 0 10zm0-2.2a2.8 2.8 0 1 0 0-5.6 2.8 2.8 0 0 0 0 5.6z"),
            Map.entry("eye-off", "M2 3.4 3.4 2 22 20.6 20.6 22l-3.1-3.1A12.5 12.5 0 0 1 12 20C7 20 2.8 16.9 1 13c.8-1.8 2.2-3.4 3.9-4.6L2 3.4zM8 10.4a4 4 0 0 0 5.6 5.6L8 10.4zM12 6c5 0 9.2 3.1 11 7-.7 1.5-1.7 2.8-3 3.9l-2.2-2.2a6 6 0 0 0-8.5-8.5L7.8 4.7A13 13 0 0 1 12 6z"),
            Map.entry("refresh", "M17.7 6.3A8 8 0 0 0 4 9H1l4 4 4-4H6a6 6 0 0 1 10.3-1.3z M19 11l-4 4h3a6 6 0 0 1-10.3 1.3l-1.4 1.4A8 8 0 0 0 20 15h3z"),
            Map.entry("logout", "M10 3H4v18h6v-2H6V5h4z M16 7l-1.4 1.4 2.6 2.6H9v2h8.2l-2.6 2.6L16 17l5-5z"),
            Map.entry("value", "M12 2v20m5-15c0-1.7-2-3-5-3s-5 1.3-5 3 1.5 2.5 5 3 5 1.3 5 3-2 3-5 3-5-1.3-5-3"),
            Map.entry("active", "M9 16.2 4.8 12 3.4 13.4 9 19l12-12-1.4-1.4z"),
            Map.entry("count", "M4 4h16v16H4z M8 8h8v2H8z M8 12h8v2H8z"));

    private UiIconFactory() {}

    public static SVGPath create(String name, String styleClass) {
        SVGPath icon = new SVGPath();
        icon.setContent(PATHS.getOrDefault(name, PATHS.get("items")));
        icon.setFillRule(javafx.scene.shape.FillRule.EVEN_ODD);
        icon.setMouseTransparent(true);
        if (styleClass != null && !styleClass.isBlank()) icon.getStyleClass().add(styleClass);
        return icon;
    }
}
