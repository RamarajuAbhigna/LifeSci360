package com.lifesci360.repository;

import com.lifesci360.model.LabResult;
import com.lifesci360.constant.LabResultStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface LabResultRepository extends JpaRepository<LabResult, String> { //  Changed ID type parameter from Long to String

    // 🧠 Changed parameter type from Long to String to match your alphanumeric Sample IDs
    List<LabResult> findBySampleSampleId(String sampleId);

    List<LabResult> findByStatus(LabResultStatus status);

    List<LabResult> findByTestType(String testType);

    // Used to enforce one result per test type per sample (case-insensitive).
    boolean existsBySampleSampleIdAndTestTypeIgnoreCase(String sampleId, String testType);

    // Lab results scoped by the sample's protocol / patient (used by role-based retrieval endpoints)
    List<LabResult> findBySampleProtocolProtocolId(String protocolId);

    List<LabResult> findBySamplePatientPatientId(String patientId);

    /**
     * Database-level retrieval for ADMIN / oversight roles (and, with a forced siteId, lab technicians).
     * Only results whose sample has reached ANALYZED/STORED/DISPOSED are returned. Every dimension is
     * an optional in-query filter so no row is fetched to the JVM merely to be discarded:
     * <ul>
     *   <li>status — lab result review status</li>
     *   <li>protocolId — the sample's protocol</li>
     *   <li>patientId — the sample's patient</li>
     *   <li>siteId — the collecting user's assigned site</li>
     *   <li>investigator — an investigator (username or id) allocated to the sample's protocol</li>
     * </ul>
     */
    @Query("SELECT DISTINCT r FROM LabResult r JOIN r.sample sm JOIN sm.patient p LEFT JOIN sm.protocol pr WHERE " +
            "sm.status IN (com.lifesci360.constant.SampleStatus.PROCESSING, com.lifesci360.constant.SampleStatus.ANALYZED, com.lifesci360.constant.SampleStatus.STORED, com.lifesci360.constant.SampleStatus.DISPOSED, com.lifesci360.constant.SampleStatus.REJECTED) AND " +
            "(:status IS NULL OR r.status = :status) AND " +
            "(:protocolId IS NULL OR pr.protocolId = :protocolId) AND " +
            "(:patientId IS NULL OR p.patientId = :patientId) AND " +
            "(:siteId IS NULL OR EXISTS (SELECT 1 FROM User u WHERE u.username = sm.collectedBy AND u.assignedSite.siteId = :siteId)) AND " +
            "(:investigator IS NULL OR EXISTS (SELECT 1 FROM Protocol pr3 JOIN pr3.allocations a3 " +
            "   WHERE pr3 = pr AND (LOWER(a3.investigator.username) = LOWER(:investigator) OR LOWER(a3.investigator.id) = LOWER(:investigator))))")
    List<LabResult> findAvailable(@Param("status") LabResultStatus status,
                                  @Param("protocolId") String protocolId,
                                  @Param("patientId") String patientId,
                                  @Param("siteId") String siteId,
                                  @Param("investigator") String investigator);

    /**
     * Database-level investigator scoping. Same optional dimensions as {@link #findAvailable}, but
     * additionally restricts to lab results whose patient the requesting investigator is authorized
     * for (own patient, or a colleague's patient sharing the same protocol AND same site).
     */
    @Query("SELECT DISTINCT r FROM LabResult r JOIN r.sample sm JOIN sm.patient p LEFT JOIN sm.protocol pr WHERE " +
            "sm.status IN (com.lifesci360.constant.SampleStatus.PROCESSING, com.lifesci360.constant.SampleStatus.ANALYZED, com.lifesci360.constant.SampleStatus.STORED, com.lifesci360.constant.SampleStatus.DISPOSED, com.lifesci360.constant.SampleStatus.REJECTED) AND " +
            "(:status IS NULL OR r.status = :status) AND " +
            "(:protocolId IS NULL OR pr.protocolId = :protocolId) AND " +
            "(:patientId IS NULL OR p.patientId = :patientId) AND " +
            "(:siteId IS NULL OR EXISTS (SELECT 1 FROM User u WHERE u.username = sm.collectedBy AND u.assignedSite.siteId = :siteId)) AND " +
            "(:investigator IS NULL OR EXISTS (SELECT 1 FROM Protocol pr3 JOIN pr3.allocations a3 " +
            "   WHERE pr3 = pr AND (LOWER(a3.investigator.username) = LOWER(:investigator) OR LOWER(a3.investigator.id) = LOWER(:investigator)))) AND " +
            "EXISTS (" +
            "   SELECT 1 FROM Protocol pr2 JOIN pr2.allocations a1 " +
            "   WHERE pr2 = pr AND LOWER(a1.investigator.username) = LOWER(:username) AND a1.status = com.lifesci360.constant.SiteStatus.ACTIVE AND " +
            "   (LOWER(p.enrolledBy) = LOWER(:username) OR EXISTS (" +
            "       SELECT 1 FROM pr2.allocations a2 " +
            "       WHERE LOWER(a2.investigator.username) = LOWER(p.enrolledBy) AND a2.status = com.lifesci360.constant.SiteStatus.ACTIVE " +
            "       AND a1.investigator.assignedSite.siteId = a2.investigator.assignedSite.siteId" +
            "   ))" +
            ")")
    List<LabResult> findAccessibleForInvestigator(@Param("status") LabResultStatus status,
                                                  @Param("protocolId") String protocolId,
                                                  @Param("patientId") String patientId,
                                                  @Param("siteId") String siteId,
                                                  @Param("investigator") String investigator,
                                                  @Param("username") String username);
}