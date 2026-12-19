
package com.university.inventory.shared.dto;

import com.university.inventory.shared.enumtype.TransactionType;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.experimental.SuperBuilder;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class TransactionDTO extends BaseDTO {

    @NotNull(message = "Item is required")
    private UUID itemId;

    private ItemDTO item;

    @NotNull(message = "Transaction type is required")
    private TransactionType transactionType;

    @NotNull(message = "Quantity is required")
    @Positive(message = "Quantity must be positive")
    private Integer quantity;

    private BigDecimal unitCost;

    private BigDecimal totalCost;

    @Size(
            max = 200,
            message = "Reference number must not exceed 200 characters"
    )
    private String referenceNumber;

    @Size(
            max = 500,
            message = "Notes must not exceed 500 characters"
    )
    private String notes;

    private UUID sourceLocationId;

    private UUID destinationLocationId;

    private String sourceLocation;

    private String destinationLocation;

    @NotNull(message = "Transaction date is required")
    private LocalDateTime transactionDate;

    private UUID performedById;

    private String performedByName;

    private UUID approvedById;

    private String approvedByName;

    private LocalDateTime approvedAt;

    @lombok.Builder.Default
    private Boolean isApproved = false;
}
