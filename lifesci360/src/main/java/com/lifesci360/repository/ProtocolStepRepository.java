package com.lifesci360.repository;

import com.lifesci360.model.ProtocolStep;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

// CHANGE: Extend JpaRepository<ProtocolStep, String> if it has alphanumeric ID strings
@Repository
public interface ProtocolStepRepository extends JpaRepository<ProtocolStep, String> {

    List<ProtocolStep> findByProtocolProtocolIdOrderByStepNumberAsc(String protocolId);
}