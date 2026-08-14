package com.lifesci360.repository;

import com.lifesci360.model.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, String> {
    List<AuditLog> findAllByOrderByPerformedAtDesc();

    /**
     * DB-level search used by the Audit Trail filters. All dimensions are optional; each is
     * skipped (via the ":param IS NULL OR ..." pattern) when not supplied. "module" is not a
     * real column — it groups related action names by a keyword match, mirroring the previous
     * in-memory grouping.
     */
    @Query("SELECT a FROM AuditLog a WHERE " +
            "(:username IS NULL OR LOWER(a.performedBy) LIKE LOWER(CONCAT('%', :username, '%'))) AND " +
            "(:role IS NULL OR UPPER(a.performedByRole) = UPPER(:role) OR UPPER(a.performedByRole) = UPPER(CONCAT('ROLE_', :role))) AND " +
            "(:actionType IS NULL OR UPPER(a.action) LIKE UPPER(CONCAT('%', :actionType, '%'))) AND " +
            "(:startDate IS NULL OR a.performedAt >= :startDate) AND " +
            "(:endDate IS NULL OR a.performedAt <= :endDate) AND " +
            "(:module IS NULL OR " +
            "  (:module = 'USER' AND (UPPER(a.action) LIKE '%USER%' OR UPPER(a.action) LIKE '%ROLE%' OR UPPER(a.action) LIKE '%AUTH%' OR UPPER(a.action) LIKE '%LOGIN%' OR UPPER(a.action) LIKE '%OTP%' OR UPPER(a.action) LIKE '%PASSWORD%' OR UPPER(a.action) LIKE '%ACCOUNT%' OR UPPER(a.action) LIKE '%TOKEN%')) OR " +
            "  (:module = 'LAB' AND UPPER(a.action) LIKE '%LAB%') OR " +
            "  (:module = 'PROTOCOL' AND UPPER(a.action) LIKE '%PROTOCOL%') OR " +
            "  (:module = 'PATIENT' AND UPPER(a.action) LIKE '%PATIENT%') OR " +
            "  (:module = 'VISIT' AND UPPER(a.action) LIKE '%VISIT%') OR " +
            "  (:module = 'SAMPLE' AND UPPER(a.action) LIKE '%SAMPLE%')" +
            ")")
    Page<AuditLog> search(@Param("username") String username,
                          @Param("role") String role,
                          @Param("module") String module,
                          @Param("actionType") String actionType,
                          @Param("startDate") LocalDateTime startDate,
                          @Param("endDate") LocalDateTime endDate,
                          Pageable pageable);
}