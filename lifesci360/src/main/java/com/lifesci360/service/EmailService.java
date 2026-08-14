package com.lifesci360.service;

public interface EmailService {
    void sendOtp(String to, String otp);
    void sendPasswordResetNotification(String to, String temporaryPassword);
    void sendAccountCreationNotification(String to, String temporaryPassword);
    void sendEmail(String to, String subject, String body);
}
