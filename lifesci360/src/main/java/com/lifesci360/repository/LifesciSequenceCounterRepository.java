package com.lifesci360.repository;

import com.lifesci360.model.LifesciSequenceCounter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LifesciSequenceCounterRepository extends JpaRepository<LifesciSequenceCounter, String> {
}
