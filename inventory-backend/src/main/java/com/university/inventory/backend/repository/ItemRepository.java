
package com.university.inventory.backend.repository;

import com.university.inventory.backend.entity.Item;
import com.university.inventory.shared.enumtype.ItemStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ItemRepository extends JpaRepository<Item, UUID>,
        JpaSpecificationExecutor<Item> {

    interface CategoryInventorySummary {
        UUID getCategoryId();
        String getCategoryName();
        Long getItemCount();
        Long getLowStockCount();
        BigDecimal getTotalValue();
    }

    Optional<Item> findByItemCode(String itemCode);
    Optional<Item> findByBarcode(String barcode);
    List<Item> findByCategoryId(UUID categoryId);
    List<Item> findByStatus(ItemStatus status);

    @Query("""
        SELECT i FROM Item i
        WHERE i.isActive = true
        AND i.quantity > 0
        AND i.quantity <= i.reorderLevel
        AND i.reorderLevel > 0
        """)
    List<Item> findLowStockItems();

    @Query("""
        SELECT i FROM Item i
        WHERE i.isActive = true
        AND i.quantity = 0
        """)
    List<Item> findOutOfStockItems();

    @Query("""
        SELECT i FROM Item i
        WHERE i.isActive = true
        AND i.quantity <= i.reorderLevel
        AND i.reorderLevel > 0
        """)
    List<Item> findItemsNeedingReorder();

    @Query("""
        SELECT COUNT(i) FROM Item i
        WHERE i.isActive = true
        """)
    long countActiveItems();

    @Query("""
        SELECT c.id AS categoryId,
               c.name AS categoryName,
               COUNT(i.id) AS itemCount,
               COALESCE(SUM(
                   CASE
                       WHEN i.quantity > 0
                       AND i.quantity <= i.reorderLevel
                       AND i.reorderLevel > 0
                       THEN 1 ELSE 0
                   END
               ), 0) AS lowStockCount,
               COALESCE(SUM(i.unitPrice * i.quantity), 0) AS totalValue
        FROM Category c
        LEFT JOIN Item i ON i.category = c AND i.isActive = true
        GROUP BY c.id, c.name
        ORDER BY c.name
        """)
    List<CategoryInventorySummary> summarizeActiveInventoryByCategory();

    @Query("""
        SELECT COUNT(i) FROM Item i
        WHERE i.isActive = true
        AND i.quantity > 0
        AND i.quantity <= i.reorderLevel
        AND i.reorderLevel > 0
        """)
    long countLowStockItems();

    @Query("""
        SELECT COUNT(i) FROM Item i
        WHERE i.isActive = true
        AND i.quantity = 0
        """)
    long countOutOfStockItems();

    @Query("""
        SELECT SUM(i.unitPrice * i.quantity) FROM Item i
        WHERE i.isActive = true
        """)
    BigDecimal getTotalInventoryValue();

    @Query("""
        SELECT SUM(i.unitPrice * i.quantity) FROM Item i
        WHERE i.isActive = true AND i.isAsset = true
        """)
    BigDecimal getTotalAssetValue();

    boolean existsByItemCode(String itemCode);
    boolean existsByBarcode(String barcode);
    boolean existsByStorageLocation_IdAndIsActiveTrue(UUID storageLocationId);
}
