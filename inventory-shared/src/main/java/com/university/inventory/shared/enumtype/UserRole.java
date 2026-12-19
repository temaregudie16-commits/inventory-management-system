package com.university.inventory.shared.enumtype;

public enum UserRole {
    ADMIN("Administrator"),
    MANAGER("Inventory Manager"),
    STAFF("Warehouse Staff"),
    VIEWER("Read-only Viewer");

    private final String displayName;

    UserRole(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}