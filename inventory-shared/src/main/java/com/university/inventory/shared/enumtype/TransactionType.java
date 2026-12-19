package com.university.inventory.shared.enumtype;

public enum TransactionType {
    RECEIPT("Stock Receipt"),
    ISSUE("Stock Issue"),
    ADJUSTMENT_INCREASE("Adjustment Increase"),
    ADJUSTMENT_DECREASE("Adjustment Decrease"),
    TRANSFER_IN("Transfer In"),
    TRANSFER_OUT("Transfer Out"),
    RETURN("Return"),
    DAMAGE("Damage/Loss"),
    INITIAL_STOCK("Initial Stock Entry");

    private final String displayName;

    TransactionType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isInbound() {
        return this == RECEIPT || this == ADJUSTMENT_INCREASE || this == TRANSFER_IN || this == RETURN || this == INITIAL_STOCK;
    }

    public boolean isOutbound() {
        return this == ISSUE || this == ADJUSTMENT_DECREASE || this == TRANSFER_OUT || this == DAMAGE;
    }
}