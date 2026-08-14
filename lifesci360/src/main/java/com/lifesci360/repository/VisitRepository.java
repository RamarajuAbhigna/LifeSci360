package com.lifesci360.repository;

import com.lifesci360.model.Visit;
import com.lifesci360.constant.VisitStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface VisitRepository extends JpaRepository<Visit, String> {

    List<Visit> findByPatientPatientId(String patientId);

    // --- ADD THIS LINE TO FIX THE COMPILER SYMBOL ERROR ---
    List<Visit> findByPatientPatientIdIn(List<String> patientIds);

    List<Visit> findByProtocolProtocolId(String protocolId);
    List<Visit> findByStatus(VisitStatus status);
    /**
     * Database-level investigator scoping (replaces in-memory filtering). Returns only visits whose
     * patient the investigator is authorized for (own patient, or a colleague's patient sharing the
     * same protocol AND same site). Optional status filter is applied in the same query.
     */
    @Query("SELECT DISTINCT v FROM Visit v JOIN v.patient p LEFT JOIN v.protocol pr WHERE " +
            "(:status IS NULL OR v.status = :status) AND " +
            "EXISTS (" +
            "   SELECT 1 FROM Protocol pr2 JOIN pr2.allocations a1 " +
            "   WHERE pr2 = pr AND LOWER(a1.investigator.username) = LOWER(:username) AND a1.status = com.lifesci360.constant.SiteStatus.ACTIVE AND " +
            "   (LOWER(p.enrolledBy) = LOWER(:username) OR EXISTS (" +
            "       SELECT 1 FROM pr2.allocations a2 " +
            "       WHERE LOWER(a2.investigator.username) = LOWER(p.enrolledBy) AND a2.status = com.lifesci360.constant.SiteStatus.ACTIVE " +
            "       AND a1.investigator.assignedSite.siteId = a2.investigator.assignedSite.siteId" +
            "   ))" +
            ")")
    List<Visit> findAccessibleForInvestigator(@Param("status") VisitStatus status,
                                              @Param("username") String username);


    boolean existsByPatientPatientIdAndProtocolProtocolIdAndVisitNameIgnoreCaseAndVisitDate(
            String patientId, String protocolId, String visitName, java.time.LocalDate visitDate
    );

    // Native query bypasses the entity's @Where(is_deleted = false) filter — admin-only "view deleted" access.
    @Query(value = "SELECT * FROM Visit WHERE is_deleted = true", nativeQuery = true)
    List<Visit> findAllDeleted();
}