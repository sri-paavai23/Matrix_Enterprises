package com.matrixai.repository;

import com.matrixai.entity.FinancialYear;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FinancialYearRepository extends JpaRepository<FinancialYear, String> {
    Optional<FinancialYear> findByIsActiveTrue();
}

