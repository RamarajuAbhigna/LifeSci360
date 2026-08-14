package com.lifesci360.config;

import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.generator.BeforeExecutionGenerator;
import org.hibernate.generator.EventType;
import java.io.Serializable;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.EnumSet;

public class PrefixedIdGenerator implements BeforeExecutionGenerator {

    @Override
    public EnumSet<EventType> getEventTypes() {
        return EnumSet.of(EventType.INSERT);
    }

    @Override
    public Object generate(SharedSessionContractImplementor session, Object object, Object currentValue, EventType eventType) {
        String prefix = "GEN-";
        String counterKey = "global_seq";

        String entityName = object.getClass().getSimpleName();
        switch (entityName) {
            case "User" -> {
                com.lifesci360.model.User user = (com.lifesci360.model.User) object;
                if (user.getRole() != null && user.getRole().getName() != null) {
                    com.lifesci360.constant.RoleName roleName = user.getRole().getName();
                    switch (roleName) {
                        case ROLE_ADMIN -> {
                            prefix = "ADM-";
                            counterKey = "admin_seq";
                        }
                        case ROLE_RESEARCH_SCIENTIST -> {
                            prefix = "SCI-";
                            counterKey = "scientist_seq";
                        }
                        case ROLE_INVESTIGATOR -> {
                            prefix = "INV-";
                            counterKey = "investigator_seq";
                        }
                        case ROLE_LAB_TECHNICIAN -> {
                            prefix = "LAB-";
                            counterKey = "labtech_seq";
                        }
                        case ROLE_CLINICAL_TRIAL_MANAGER, ROLE_DATA_MANAGER -> {
                            prefix = "MGR-";
                            counterKey = "manager_seq";
                        }
                        case ROLE_REGULATORY_OFFICER -> {
                            prefix = "REG-";
                            counterKey = "regulatory_seq";
                        }
                        default -> {
                            prefix = "USR-";
                            counterKey = "user_seq";
                        }
                    }
                } else {
                    prefix = "USR-";
                    counterKey = "user_seq";
                }
            }
            case "Site" -> { prefix = "STE-"; counterKey = "site_seq"; }
            case "Protocol" -> { prefix = "PRT-"; counterKey = "protocol_seq"; }
            case "SiteAllocation" -> { prefix = "ALC-"; counterKey = "allocation_seq"; }
            case "Patient" -> { prefix = "PAT-"; counterKey = "patient_seq"; }
            case "Visit" -> { prefix = "VIS-"; counterKey = "visit_seq"; }
            case "Sample" -> { prefix = "SMP-"; counterKey = "sample_seq"; }
            case "LabResult" -> { prefix = "RES-"; counterKey = "result_seq"; }
            case "ProtocolDocument" -> { prefix = "DOC-"; counterKey = "document_seq"; }
            case "ProtocolStep" -> { prefix = "STEP-"; counterKey = "step_seq"; }
            case "OtpVerification" -> { prefix = "OTP-"; counterKey = "otp_seq"; }
            case "ComplianceReport" -> { prefix = "REP-"; counterKey = "report_seq"; }
            case "KPIReport" -> { prefix = "REP-"; counterKey = "kpi_seq"; }
            case "Notification" -> { prefix = "NOT-"; counterKey = "notification_seq"; }
            case "AuditLog" -> { prefix = "AUD-"; counterKey = "audit_seq"; }
        }

        Connection connection = null;
        try {
            connection = session.getJdbcConnectionAccess().obtainConnection();

            // Atomically increment counter rows inside MySQL database mapping logs
            String updateSql = "UPDATE lifesci_sequence_counters SET next_val = next_val + 1 WHERE sequence_name = ?";
            int rowsUpdated = 0;
            try (PreparedStatement updateStmt = connection.prepareStatement(updateSql)) {
                updateStmt.setString(1, counterKey);
                rowsUpdated = updateStmt.executeUpdate();
            }

            if (rowsUpdated == 0) {
                String insertSql = "INSERT INTO lifesci_sequence_counters (sequence_name, next_val) VALUES (?, 1)";
                try (PreparedStatement insertStmt = connection.prepareStatement(insertSql)) {
                    insertStmt.setString(1, counterKey);
                    insertStmt.executeUpdate();
                }
                return prefix + String.format("%04d", 1L);
            }

            // Fetch the updated integer sequence offset index
            String selectSql = "SELECT next_val FROM lifesci_sequence_counters WHERE sequence_name = ?";
            try (PreparedStatement selectStmt = connection.prepareStatement(selectSql)) {
                selectStmt.setString(1, counterKey);
                try (ResultSet rs = selectStmt.executeQuery()) {
                    if (rs.next()) {
                        long currentId = rs.getLong(1);
                        return prefix + String.format("%04d", currentId);
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Alphanumeric Identity Generation Failed for " + entityName, e);
        } finally {
            if (connection != null) {
                try {
                    session.getJdbcConnectionAccess().releaseConnection(connection);
                } catch (Exception ignore) {}
            }
        }
        return null;
    }
}