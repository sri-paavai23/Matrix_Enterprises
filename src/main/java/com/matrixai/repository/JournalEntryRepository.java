package com.matrixai.repository;

import com.matrixai.entity.JournalEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface JournalEntryRepository extends JpaRepository<JournalEntry, String> {
    Optional<JournalEntry> findByVoucherNumber(String voucherNumber);
    Optional<JournalEntry> findBySaleId(String saleId);
    Optional<JournalEntry> findByPurchaseId(String purchaseId);
}

