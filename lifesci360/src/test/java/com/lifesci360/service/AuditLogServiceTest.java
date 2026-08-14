package com.lifesci360.service;

import com.lifesci360.dto.AuditLogDto;
import com.lifesci360.model.AuditLog;
import com.lifesci360.repository.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private SecurityContext securityContext;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private AuditLogService auditLogService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
    }

    // Tests AuditLogService.log()
    @Test
    void shouldLogWithSystemUserWhenUnauthenticated() {
        auditLogService.log("TEST_ACTION", "TEST_DETAILS");

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        AuditLog saved = captor.getValue();
        assertNotNull(saved);
        assertEquals("SYSTEM", saved.getPerformedBy());
        assertEquals("TEST_ACTION", saved.getAction());
    }

    // Tests AuditLogService.log()
    @Test
    void shouldLogWithAuthenticatedUserWhenAuthenticated() {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn("userPrincipal");
        when(authentication.getName()).thenReturn("testuser");
        SecurityContextHolder.setContext(securityContext);

        auditLogService.log("TEST_ACTION", "TEST_DETAILS");

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        AuditLog saved = captor.getValue();
        assertNotNull(saved);
        assertEquals("testuser", saved.getPerformedBy());
        assertEquals("TEST_ACTION", saved.getAction());
    }

    // Tests AuditLogService.getAllLogs()
    @Test
    void shouldGetAllLogsSuccessfully() {
        AuditLog auditLog = AuditLog.builder()
                .id("AUD-0001")
                .action("ACTION")
                .performedBy("user")
                .performedAt(LocalDateTime.now())
                .build();
        when(auditLogRepository.findAllByOrderByPerformedAtDesc()).thenReturn(Collections.singletonList(auditLog));

        List<AuditLogDto> logs = auditLogService.getAllLogs();

        assertNotNull(logs);
        assertEquals(1, logs.size());
        assertEquals("AUD-0001", logs.get(0).getId());
        assertEquals("ACTION", logs.get(0).getAction());
    }
}
