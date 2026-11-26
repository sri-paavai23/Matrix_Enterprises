package com.matrixai.repository;

import com.matrixai.entity.Ledger;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LedgerRepository extends JpaRepository<Ledger, String> {
    Optional<Ledger> findByNameAndFinancialYearId(String name, String financialYearId);
    List<Ledger> findByFinancialYearId(String financialYearId);

    @Query("SELECT l FROM Ledger l WHERE l.financialYear.id = :fyId ORDER BY l.name ASC")
    List<Ledger> findAllInFiscalYear(@Param("fyId") String fyId);
}

