package com.matrixai.repository;

import com.matrixai.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SaleRepository extends JpaRepository<Sale, String> {

    Optional<Sale> findByInvoiceNumber(String invoiceNumber);

    List<Sale> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime start, LocalDateTime end);

    @Query("SELECT s FROM Sale s WHERE s.financialYear.id = :fyId AND s.createdAt >= :startDate AND s.createdAt <= :endDate ORDER BY s.createdAt DESC")
    List<Sale> findSalesByDateRange(@Param("fyId") String fyId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT COUNT(s) FROM Sale s WHERE s.financialYear.id = :fyId")
    long countSalesInFiscalYear(@Param("fyId") String fyId);
}

