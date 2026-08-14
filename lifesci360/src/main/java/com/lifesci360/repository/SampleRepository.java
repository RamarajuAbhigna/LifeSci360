package com.lifesci360.repository;

import com.lifesci360.model.Sample;
import com.lifesci360.constant.SampleStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SampleRepository extends JpaRepository<Sample, String> {

    List<Sample> findByPatientPatientId(String patientId);

    List<Sample> findByProtocolProtocolId(String protocolId);

    List<Sample> findByStatus(SampleStatus status);

    @Query("SELECT s FROM Sample s WHERE " +
            "(:sampleType IS NULL OR LOWER(s.sampleType) LIKE LOWER(CONCAT('%',:sampleType,'%'))) AND " +
            "(:status IS NULL OR s.status = :status)")
    List<Sample> searchSamples(@Param("sampleType") String sampleType,
                               @Param("status") SampleStatus status);

    boolean existsByCollectedBy(String collectedBy);

    /**
     * Database-level investigator scoping (replaces in-memory filtering). Returns only samples whose
     * patient the investigator is authorized for (own patient, or a colleague's patient sharing the
     * same protocol AND same site). Optional type/status/protocol/patient filters are applied in-query.
     */
    @Query("SELECT DISTINCT s FROM Sample s JOIN s.patient p LEFT JOIN s.protocol pr WHERE " +
            "(:sampleType IS NULL OR LOWER(s.sampleType) LIKE LOWER(CONCAT('%',:sampleType,'%'))) AND " +
            "(:status IS NULL OR s.status = :status) AND " +
            "(:protocolId IS NULL OR pr.protocolId = :protocolId) AND " +
            "(:patientId IS NULL OR p.patientId = :patientId) AND " +
            "EXISTS (" +
            "   SELECT 1 FROM Protocol pr2 JOIN pr2.allocations a1 " +
            "   WHERE pr2 = pr AND LOWER(a1.investigator.username) = LOWER(:username) AND a1.status = com.lifesci360.constant.SiteStatus.ACTIVE AND " +
            "   (LOWER(p.enrolledBy) = LOWER(:username) OR EXISTS (" +
            "       SELECT 1 FROM pr2.allocations a2 " +
            "       WHERE LOWER(a2.investigator.username) = LOWER(p.enrolledBy) AND a2.status = com.lifesci360.constant.SiteStatus.ACTIVE " +
            "       AND a1.investigator.assignedSite.siteId = a2.investigator.assignedSite.siteId" +
            "   ))" +
            ")")
    List<Sample> searchAccessibleForInvestigator(@Param("sampleType") String sampleType,
                                                 @Param("status") SampleStatus status,
                                                 @Param("protocolId") String protocolId,
                                                 @Param("patientId") String patientId,
                                                 @Param("username") String username);
    /**
     * Database-level lab-technician site scoping (replaces in-memory filtering). Joins each sample to
     * the collecting user's assigned site and keeps only samples of the given site.
     */
    @Query("SELECT DISTINCT s FROM Sample s JOIN s.patient p LEFT JOIN s.protocol pr WHERE " +
            "s.site.siteId = :siteId AND " +
            "(:sampleType IS NULL OR LOWER(s.sampleType) LIKE LOWER(CONCAT('%',:sampleType,'%'))) AND " +
            "(:status IS NULL OR s.status = :status) AND " +
            "(:protocolId IS NULL OR pr.protocolId = :protocolId) AND " +
            "(:patientId IS NULL OR p.patientId = :patientId)")
    List<Sample> searchForLabTechSite(@Param("sampleType") String sampleType,
                                      @Param("status") SampleStatus status,
                                      @Param("protocolId") String protocolId,
                                      @Param("patientId") String patientId,
                                      @Param("siteId") String siteId);
}