package com.lifesci360.service;

import com.lifesci360.dto.AuditLogDto;
import com.lifesci360.model.AuditLog;
import com.lifesci360.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final HttpServletRequest request;
    private final JdbcTemplate jdbcTemplate;

    public AuditLogService(AuditLogRepository auditLogRepository, HttpServletRequest request, JdbcTemplate jdbcTemplate) {
        this.auditLogRepository = auditLogRepository;
        this.request = request;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public void log(String action, String details) {
        String username = "SYSTEM";
        String role = null;
        org.springframework.security.core.Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            username = auth.getName();
            role = auth.getAuthorities().stream()
                    .map(org.springframework.security.core.GrantedAuthority::getAuthority)
                    .findFirst()
                    .orElse(null);
        }

        log.debug("Audit log entry: action={}, performedBy={}, role={}", action, username, role);

        AuditLog auditLog = AuditLog.builder()
                .action(action)
                .performedBy(username)
                .performedByRole(role)
                .performedAt(LocalDateTime.now())
                .details(details)
                .build();

        auditLogRepository.save(auditLog);
    }

    @Transactional(readOnly = true)
    public List<AuditLogDto> getAllLogs() {
        log.debug("getAllLogs called");
        return auditLogRepository.findAllByOrderByPerformedAtDesc().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    private AuditLogDto mapToDto(AuditLog auditLog) {
        return AuditLogDto.builder()
                .id(auditLog.getId())
                .action(auditLog.getAction())
                .performedBy(auditLog.getPerformedBy())
                .performedByRole(auditLog.getPerformedByRole())
                .performedAt(auditLog.getPerformedAt())
                .details(auditLog.getDetails())
                .build();
    }
}
