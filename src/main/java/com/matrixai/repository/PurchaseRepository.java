package com.matrixai.repository;

import com.matrixai.entity.Purchase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseRepository extends JpaRepository<Purchase, String> {
    Optional<Purchase> findByInvoiceNumber(String invoiceNumber);
    boolean existsByVendorIdAndInvoiceNumberAndFinancialYearId(String vendorId, String invoiceNumber, String financialYearId);
    List<Purchase> findByDateBetweenOrderByDateDesc(LocalDateTime start, LocalDateTime end);
}

