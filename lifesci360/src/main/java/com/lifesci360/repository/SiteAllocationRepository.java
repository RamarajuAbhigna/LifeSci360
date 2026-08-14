package com.lifesci360.repository;

import com.lifesci360.model.SiteAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SiteAllocationRepository extends JpaRepository<SiteAllocation, String> {
    java.util.List<SiteAllocation> findBySite(com.lifesci360.model.Site site);
    java.util.Optional<SiteAllocation> findBySiteAndInvestigator(com.lifesci360.model.Site site, com.lifesci360.model.User investigator);
    void deleteByInvestigator(com.lifesci360.model.User investigator);
    java.util.List<SiteAllocation> findByInvestigator(com.lifesci360.model.User investigator);
}
