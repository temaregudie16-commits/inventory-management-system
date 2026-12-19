
package com.university.inventory.backend.entity;

import com.university.inventory.shared.enumtype.ItemStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "items")
@EntityListeners(AuditingEntityListener.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Item {

    @Id
    @EqualsAndHashCode.Include
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "item_code", nullable = false, unique = true, length = 50)
    private String itemCode;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "description", length = 1000)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "category_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_items_category")
    )
    private Category category;

    @Column(name = "unit_of_measure", length = 100)
    private String unitOfMeasure;

    @Builder.Default
    @Column(name = "unit_price", nullable = false, precision = 15, scale = 4)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "quantity", nullable = false)
    private Integer quantity = 0;

    @Builder.Default
    @Column(name = "reorder_level", nullable = false)
    private Integer reorderLevel = 10;

    @Column(name = "max_stock_level")
    private Integer maxStockLevel;

    @Column(name = "location", length = 100)
    private String location;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "storage_location_id", foreignKey = @ForeignKey(name = "fk_items_storage_location"))
    private StorageLocation storageLocation;

    @Column(name = "supplier", length = 100)
    private String supplier;

    @Column(name = "manufacturer", length = 100)
    private String manufacturer;

    @Column(name = "barcode", length = 100)
    private String barcode;

    @Column(name = "serial_number", length = 100)
    private String serialNumber;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ItemStatus status = ItemStatus.ACTIVE;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Builder.Default
    @Column(name = "is_asset", nullable = false)
    private Boolean isAsset = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @CreatedBy
    @Column(name = "created_by", length = 100)
    private String createdBy;

    @LastModifiedBy
    @Column(name = "updated_by", length = 100)
    private String updatedBy;

    @Builder.Default
    @Version
    @Column(name = "version", nullable = false)
    private Integer version = 0;

    @PrePersist
    public void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        computeDerivedFields();
    }

    @PreUpdate
    public void preUpdate() {
        computeDerivedFields();
    }

    public void computeDerivedFields() {
        boolean lowStock = quantity != null
                && reorderLevel != null
                && quantity <= reorderLevel;

        if (quantity != null && quantity == 0) {
            this.status = ItemStatus.OUT_OF_STOCK;
        } else if (lowStock) {
            this.status = ItemStatus.LOW_STOCK;
        } else if (Boolean.TRUE.equals(isActive)
                && (status == ItemStatus.OUT_OF_STOCK
                || status == ItemStatus.LOW_STOCK)) {
            this.status = ItemStatus.ACTIVE;
        }
    }

    public BigDecimal getTotalValue() {
        return unitPrice != null && quantity != null
                ? unitPrice.multiply(BigDecimal.valueOf(quantity))
                : BigDecimal.ZERO;
    }

    public boolean isLowStock() {
        return quantity != null
                && reorderLevel != null
                && quantity <= reorderLevel;
    }
}
