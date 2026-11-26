package com.matrixai.repository;

import com.matrixai.entity.ComplianceReportExport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ComplianceReportExportRepository extends JpaRepository<ComplianceReportExport, String> {
    List<ComplianceReportExport> findByFinancialYearId(String financialYearId);
}

