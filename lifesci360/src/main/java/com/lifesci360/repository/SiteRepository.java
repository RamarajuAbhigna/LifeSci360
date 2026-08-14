package com.lifesci360.repository;

import com.lifesci360.model.Site;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface SiteRepository extends JpaRepository<Site, String> {
    Optional<Site> findByNameAndLocation(String name, String location);
    boolean existsByNameAndLocation(String name, String location);
    @org.springframework.data.jpa.repository.Query("SELECT s FROM Site s JOIN s.labTechnicians lt WHERE lt = :labTech")
    Optional<Site> findSiteByLabTechnician(@org.springframework.data.repository.query.Param("labTech") com.lifesci360.model.User labTech);

    // Native query bypasses the entity's @Where(is_deleted = false) filter — admin-only "view deleted" access.
    @org.springframework.data.jpa.repository.Query(value = "SELECT * FROM Site WHERE is_deleted = true", nativeQuery = true)
    java.util.List<Site> findAllDeleted();
}