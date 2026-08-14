package com.lifesci360.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductionEmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private ProductionEmailService productionEmailService;

    // Tests ProductionEmailService.sendOtp()
    @Test
    void shouldSendOtpSuccessfully() {
        assertDoesNotThrow(() -> productionEmailService.sendOtp("test@example.com", "123456"));
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    // Tests ProductionEmailService.sendOtp()
    @Test
    void shouldThrowRuntimeExceptionWhenMailSenderFails() {
        doThrow(new RuntimeException("Mail server down")).when(mailSender).send(any(SimpleMailMessage.class));
        assertThrows(RuntimeException.class, () -> productionEmailService.sendOtp("test@example.com", "123456"));
    }

    // Tests ProductionEmailService.sendPasswordResetNotification()
    @Test
    void shouldSendPasswordResetNotificationSuccessfully() {
        assertDoesNotThrow(() -> productionEmailService.sendPasswordResetNotification("test@example.com", "tempPass"));
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    // Tests ProductionEmailService.sendAccountCreationNotification()
    @Test
    void shouldSendAccountCreationNotificationSuccessfully() {
        assertDoesNotThrow(() -> productionEmailService.sendAccountCreationNotification("test@example.com", "tempPass"));
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    // Tests ProductionEmailService.sendEmail()
    @Test
    void shouldSendEmailSuccessfully() {
        assertDoesNotThrow(() -> productionEmailService.sendEmail("test@example.com", "Subject", "Body"));
        verify(mailSender).send(any(SimpleMailMessage.class));
    }
}
