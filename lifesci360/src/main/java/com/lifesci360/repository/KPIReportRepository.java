package com.lifesci360.repository;

import com.lifesci360.model.KPIReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface KPIReportRepository extends JpaRepository<KPIReport, String> {
    List<KPIReport> findAllByOrderByGeneratedDateDesc();
}
