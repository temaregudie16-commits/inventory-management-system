package com.university.inventory.shared.exception;

public class BusinessRuleException extends InventoryException {
    public BusinessRuleException(String ruleName, String message) {
        super("BUSINESS_RULE_VIOLATION",
            String.format("Business rule '%s' violated: %s", ruleName, message),
            ruleName, message);
    }
}