package com.matrixai.repository;

import com.matrixai.entity.CounterSaleItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CounterSaleItemRepository extends JpaRepository<CounterSaleItem, String> {
    List<CounterSaleItem> findByCounterSaleId(String counterSaleId);
}
