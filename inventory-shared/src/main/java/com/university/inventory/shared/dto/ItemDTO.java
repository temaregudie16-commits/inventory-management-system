
package com.university.inventory.shared.dto;

import com.university.inventory.shared.enumtype.ItemStatus;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.experimental.SuperBuilder;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class ItemDTO extends BaseDTO {

    @NotBlank(message = "Item code is required")
    @Size(max = 50, message = "Item code must not exceed 50 characters")
    private String itemCode;

    @NotBlank(message = "Item name is required")
    @Size(max = 200, message = "Item name must not exceed 200 characters")
    private String name;

    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    private String description;

    @NotNull(message = "Category is required")
    private UUID categoryId;

    private CategoryDTO category;

    @Size(max = 100, message = "Unit of measure must not exceed 100 characters")
    private String unitOfMeasure;

    @NotNull(message = "Unit price is required")
    @DecimalMin(
            value = "0.0",
            inclusive = true,
            message = "Unit price must be non-negative"
    )
    private BigDecimal unitPrice;

    @Builder.Default
    @PositiveOrZero(message = "Quantity must be non-negative")
    private Integer quantity = 0;

    @Builder.Default
    @PositiveOrZero(message = "Reorder level must be non-negative")
    private Integer reorderLevel = 10;

    @PositiveOrZero(message = "Max stock level must be non-negative")
    private Integer maxStockLevel;

    @Size(max = 100, message = "Location must not exceed 100 characters")
    private String location;

    // Optional structured location reference; legacy free-text location remains supported.
    private UUID storageLocationId;
    private String storageLocationName;

    @Size(max = 100, message = "Supplier must not exceed 100 characters")
    private String supplier;

    @Size(max = 100, message = "Manufacturer must not exceed 100 characters")
    private String manufacturer;

    private String barcode;

    private String serialNumber;

    @Builder.Default
    @NotNull(message = "Status is required")
    private ItemStatus status = ItemStatus.ACTIVE;

    @Builder.Default
    private Boolean isActive = true;

    @Builder.Default
    private Boolean isAsset = false;

    // Computed fields
    private Boolean isLowStock;

    private BigDecimal totalValue;

    public void computeDerivedFields() {

        this.isLowStock =
                quantity != null &&
                        reorderLevel != null &&
                        quantity <= reorderLevel;

        this.totalValue =
                unitPrice != null && quantity != null
                        ? unitPrice.multiply(BigDecimal.valueOf(quantity))
                        : BigDecimal.ZERO;

        if (quantity != null && quantity == 0) {
            this.status = ItemStatus.OUT_OF_STOCK;

        } else if (Boolean.TRUE.equals(isLowStock)) {
            this.status = ItemStatus.LOW_STOCK;

        } else if (Boolean.TRUE.equals(isActive)) {
            this.status = ItemStatus.ACTIVE;
        }
    }
}
