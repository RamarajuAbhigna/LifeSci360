package com.lifesci360.repository;

import com.lifesci360.model.RefreshToken;
import com.lifesci360.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByToken(String token);

    // @Transactional is required alongside @Modifying for delete/update queries
    @Modifying
    @Transactional
    int deleteByUser(User user);
}
