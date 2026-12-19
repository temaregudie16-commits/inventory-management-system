package com.university.inventory.backend.repository;

import com.university.inventory.backend.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID>, JpaSpecificationExecutor<Transaction> {
    List<Transaction> findByItemIdOrderByTransactionDateDesc(UUID itemId);

    List<Transaction> findByPerformedByIdOrderByTransactionDateDesc(UUID performedById);

    @Query("""
        SELECT t.transactionType, COUNT(t), SUM(t.totalCost), SUM(t.quantity)
        FROM Transaction t
        WHERE t.transactionDate >= COALESCE(:startDate, t.transactionDate)
        AND t.transactionDate <= COALESCE(:endDate, t.transactionDate)
        GROUP BY t.transactionType
        """)
    List<Object[]> getTransactionTypeSummary(
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate
    );

    @Query("""
        SELECT DATE(t.transactionDate), COUNT(t), SUM(t.totalCost),
               SUM(CASE WHEN t.transactionType IN ('RECEIPT', 'ADJUSTMENT_INCREASE', 'TRANSFER_IN', 'RETURN', 'INITIAL_STOCK') THEN 1 ELSE 0 END),
               SUM(CASE WHEN t.transactionType IN ('ISSUE', 'ADJUSTMENT_DECREASE', 'TRANSFER_OUT', 'DAMAGE') THEN 1 ELSE 0 END)
        FROM Transaction t
        WHERE t.transactionDate >= COALESCE(:startDate, t.transactionDate)
        AND t.transactionDate <= COALESCE(:endDate, t.transactionDate)
        GROUP BY DATE(t.transactionDate)
        ORDER BY DATE(t.transactionDate)
        """)
    List<Object[]> getDailyTransactionSummary(
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate
    );

    @Query("""
        SELECT t.item.id, t.item.itemCode, t.item.name, COUNT(t), SUM(t.totalCost)
        FROM Transaction t
        WHERE t.transactionDate >= COALESCE(:startDate, t.transactionDate)
        AND t.transactionDate <= COALESCE(:endDate, t.transactionDate)
        GROUP BY t.item.id, t.item.itemCode, t.item.name
        ORDER BY COUNT(t) DESC
        """)
    List<Object[]> getTopItemsByTransactionCount(
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate,
        Pageable pageable
    );
}
