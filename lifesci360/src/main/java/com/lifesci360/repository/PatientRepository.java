package com.lifesci360.repository;

import com.lifesci360.model.Patient;
import com.lifesci360.constant.PatientStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PatientRepository extends JpaRepository<Patient, String> {

    @Query("SELECT p FROM Patient p WHERE " +
            "(:name IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
            "(:status IS NULL OR p.enrollmentStatus = :status)")
    List<Patient> searchPatients(@Param("name") String name, @Param("status") PatientStatus status);

    List<Patient> findByProtocolProtocolId(String protocolId);

    List<Patient> findByPhoneNumber(String phoneNumber);

    List<Patient> findByNameAndDateOfBirth(String name, java.time.LocalDate dateOfBirth);

    boolean existsByEnrolledBy(String enrolledBy);

    /**
     * Database-level investigator scoping (replaces in-memory filtering). Returns only patients the
     * investigator is authorized for: patients they enrolled, OR patients of a colleague who shares
     * the same protocol AND the same site allocation. Optional name/status/protocol filters are applied
     * in the same query so nothing is fetched to the JVM only to be discarded.
     */
    @Query("SELECT DISTINCT p FROM Patient p LEFT JOIN p.protocol pr WHERE " +
            "(:name IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
            "(:status IS NULL OR p.enrollmentStatus = :status) AND " +
            "(:protocolId IS NULL OR pr.protocolId = :protocolId) AND " +
            "EXISTS (" +
            "   SELECT 1 FROM Protocol pr2 JOIN pr2.allocations a1 " +
            "   WHERE pr2 = pr AND LOWER(a1.investigator.username) = LOWER(:username) AND a1.status = com.lifesci360.constant.SiteStatus.ACTIVE AND " +
            "   (LOWER(p.enrolledBy) = LOWER(:username) OR EXISTS (" +
            "       SELECT 1 FROM pr2.allocations a2 " +
            "       WHERE LOWER(a2.investigator.username) = LOWER(p.enrolledBy) AND a2.status = com.lifesci360.constant.SiteStatus.ACTIVE " +
            "       AND a1.investigator.assignedSite.siteId = a2.investigator.assignedSite.siteId" +
            "   ))" +
            ")")
    List<Patient> searchAccessibleForInvestigator(@Param("name") String name,
                                                  @Param("status") PatientStatus status,
                                                  @Param("protocolId") String protocolId,
                                                  @Param("username") String username);
    /** Patients whose protocol is allocated to the given investigator (by user ID) — DB-scoped. */
    @Query("SELECT DISTINCT p FROM Patient p JOIN p.protocol pr JOIN pr.allocations a " +
            "WHERE a.investigator.id = :investigatorId")
    List<Patient> findManagedByInvestigatorId(@Param("investigatorId") String investigatorId);

    @org.springframework.data.jpa.repository.Query("SELECT DISTINCT pat FROM Patient pat WHERE pat.protocol.protocolId IN :protocolIds")
    List<Patient> findDistinctByProtocolIdIn(@org.springframework.data.repository.query.Param("protocolIds") List<String> protocolIds);

    boolean existsByProtocolProtocolId(String protocolId);

}