package com.university.inventory.shared.enumtype;

public enum ItemStatus {
    ACTIVE("Active"),
    LOW_STOCK("Low Stock"),
    OUT_OF_STOCK("Out of Stock"),
    DISCONTINUED("Discontinued"),
    PENDING_REORDER("Pending Reorder");

    private final String displayName;

    ItemStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}