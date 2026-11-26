package com.matrixai.repository;

import com.matrixai.entity.GstReturnPeriod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface GstReturnPeriodRepository extends JpaRepository<GstReturnPeriod, String> {
    Optional<GstReturnPeriod> findByFinancialYearIdAndReturnTypeAndPeriodYearAndPeriodMonth(String fyId, String returnType, int year, int month);
}

