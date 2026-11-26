package com.matrixai.repository;

import com.matrixai.entity.CounterSale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CounterSaleRepository extends JpaRepository<CounterSale, String> {
    Optional<CounterSale> findByReceiptNumber(String receiptNumber);
    List<CounterSale> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime start, LocalDateTime end);
    List<CounterSale> findAllByOrderByCreatedAtDesc();
}
