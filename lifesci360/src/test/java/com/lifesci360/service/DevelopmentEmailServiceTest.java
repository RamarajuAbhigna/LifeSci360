package com.lifesci360.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

@ExtendWith(MockitoExtension.class)
class DevelopmentEmailServiceTest {

    @InjectMocks
    private DevelopmentEmailService developmentEmailService;

    // Tests DevelopmentEmailService.sendOtp()
    @Test
    void shouldSendOtpSuccessfully() {
        assertDoesNotThrow(() -> developmentEmailService.sendOtp("test@example.com", "123456"));
    }

    // Tests DevelopmentEmailService.sendPasswordResetNotification()
    @Test
    void shouldSendPasswordResetNotificationSuccessfully() {
        assertDoesNotThrow(() -> developmentEmailService.sendPasswordResetNotification("test@example.com", "tempPass"));
    }

    // Tests DevelopmentEmailService.sendAccountCreationNotification()
    @Test
    void shouldSendAccountCreationNotificationSuccessfully() {
        assertDoesNotThrow(() -> developmentEmailService.sendAccountCreationNotification("test@example.com", "tempPass"));
    }

    // Tests DevelopmentEmailService.sendEmail()
    @Test
    void shouldSendEmailSuccessfully() {
        assertDoesNotThrow(() -> developmentEmailService.sendEmail("test@example.com", "Subject", "Body"));
    }
}
