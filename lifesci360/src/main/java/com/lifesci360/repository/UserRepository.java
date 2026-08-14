package com.lifesci360.repository;

import com.lifesci360.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, String> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    Boolean existsByUsername(String username);
    Boolean existsByEmail(String email);
    Boolean existsByPhoneNumber(String phoneNumber);
    java.util.List<User> findByRoleName(com.lifesci360.constant.RoleName roleName);
    java.util.List<User> findByAssignedSite(com.lifesci360.model.Site assignedSite);

    // Native query bypasses the entity's @Where(is_deleted = false) filter — admin-only "view deleted" access.
    @Query(value = "SELECT * FROM `User` WHERE is_deleted = true", nativeQuery = true)
    java.util.List<User> findAllDeleted();
}
