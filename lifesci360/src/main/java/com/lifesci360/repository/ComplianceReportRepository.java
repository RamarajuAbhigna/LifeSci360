package com.lifesci360.repository;

import com.lifesci360.model.ComplianceReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ComplianceReportRepository extends JpaRepository<ComplianceReport, String> {
    List<ComplianceReport> findAllByOrderByGeneratedDateDesc();
}
