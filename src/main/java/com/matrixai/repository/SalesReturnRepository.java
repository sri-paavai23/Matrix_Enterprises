package com.matrixai.repository;

import com.matrixai.entity.SalesReturn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SalesReturnRepository extends JpaRepository<SalesReturn, String> {
    List<SalesReturn> findByOriginalSaleId(String originalSaleId);
}

