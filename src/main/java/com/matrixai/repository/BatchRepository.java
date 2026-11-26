package com.matrixai.repository;

import com.matrixai.entity.Batch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface BatchRepository extends JpaRepository<Batch, String> {

    @Query("SELECT b FROM Batch b JOIN FETCH b.product WHERE b.product.id = :productId AND b.currentStock > 0 AND b.expiryDate > :currentDate ORDER BY b.expiryDate ASC, b.createdAt ASC")
    List<Batch> findActiveUnexpiredBatchesFifo(@Param("productId") String productId, @Param("currentDate") LocalDateTime currentDate);

    @Query("SELECT b FROM Batch b JOIN FETCH b.product WHERE b.currentStock > 0 AND b.expiryDate <= :currentDate ORDER BY b.expiryDate ASC")
    List<Batch> findExpiredBatchesWithStock(@Param("currentDate") LocalDateTime currentDate);

    @Query("SELECT b FROM Batch b JOIN FETCH b.product WHERE b.currentStock > 0 AND b.expiryDate > :currentDate AND b.expiryDate <= :thresholdDate ORDER BY b.expiryDate ASC")
    List<Batch> findNearExpiryBatchesWithStock(@Param("currentDate") LocalDateTime currentDate, @Param("thresholdDate") LocalDateTime thresholdDate);

    @Query("SELECT b FROM Batch b JOIN FETCH b.product")
    List<Batch> findAllWithProduct();

    @Modifying
    @Query("UPDATE Batch b SET b.currentStock = b.currentStock - :qty, b.updatedAt = CURRENT_TIMESTAMP WHERE b.id = :batchId AND b.currentStock >= :qty")
    int atomicStockDecrement(@Param("batchId") String batchId, @Param("qty") int qty);

    @Modifying
    @Query("UPDATE Batch b SET b.currentStock = b.currentStock + :qty, b.updatedAt = CURRENT_TIMESTAMP WHERE b.id = :batchId")
    int atomicStockIncrement(@Param("batchId") String batchId, @Param("qty") int qty);
}

