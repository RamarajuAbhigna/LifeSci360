package com.lifesci360.repository;

import com.lifesci360.model.Protocol;
import com.lifesci360.constant.ProtocolStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProtocolRepository extends JpaRepository<Protocol, String> {

    Optional<Protocol> findByTitle(String title);

    boolean existsByStudyCode(String studyCode);

    boolean existsByCreatedBy(String createdBy);

    // FIX: Restrict validation check to ACTIVE allocations only so historical locations don't block deletion rules
    @org.springframework.data.jpa.repository.Query("SELECT COUNT(p) > 0 FROM Protocol p JOIN p.allocations a WHERE a.investigator.id = :userId AND a.status = 'ACTIVE'")
    boolean existsByInvestigatorIdInAllocations(@org.springframework.data.repository.query.Param("userId") String userId);

    // FIX: Restrict lookups to ACTIVE allocations to ensure dashboard overviews don't leak historical data sets
    @org.springframework.data.jpa.repository.Query("SELECT DISTINCT p FROM Protocol p JOIN p.allocations a WHERE a.investigator.id = :userId AND a.status = 'ACTIVE'")
    List<Protocol> findDistinctByInvestigatorId(@org.springframework.data.repository.query.Param("userId") String userId);

    List<Protocol> findByStatus(ProtocolStatus status);

    @Query("SELECT p FROM Protocol p WHERE " +
            "(:title IS NULL OR LOWER(p.title) LIKE LOWER(CONCAT('%', :title, '%'))) AND " +
            "(:phase IS NULL OR LOWER(p.phase) = LOWER(:phase)) AND " +
            "(:status IS NULL OR p.status = :status) AND " +
            "(:studyCode IS NULL OR LOWER(p.studyCode) LIKE LOWER(CONCAT('%', :studyCode, '%')))")
    List<Protocol> searchProtocols(
            @Param("title") String title,
            @Param("phase") String phase,
            @Param("status") ProtocolStatus status,
            @Param("studyCode") String studyCode);

    // FIX: Restrict filtered search bounds to ACTIVE allocations for the investigator endpoint queries
    @Query("SELECT DISTINCT p FROM Protocol p JOIN p.allocations a WHERE a.investigator.username = :username AND a.status = 'ACTIVE'")
    List<Protocol> findProtocolsByInvestigator(@Param("username") String username);

    @Query("SELECT p FROM Protocol p JOIN p.allocations a WHERE a.site.siteId = :siteId")
    List<Protocol> findBySitesSiteId(@Param("siteId") String siteId);

    @Query("SELECT p FROM Protocol p JOIN p.allocations a WHERE a.allocationId = :allocationId")
    Optional<Protocol> findByAllocationId(@Param("allocationId") String allocationId);

    // Native query bypasses the entity's @Where(is_deleted = false) filter — admin-only "view deleted" access.
    @Query(value = "SELECT * FROM Protocol WHERE is_deleted = true", nativeQuery = true)
    List<Protocol> findAllDeleted();
}