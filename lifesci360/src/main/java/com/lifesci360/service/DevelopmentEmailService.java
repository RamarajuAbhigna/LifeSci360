package com.lifesci360.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "app.mode", havingValue = "development", matchIfMissing = true)
@Slf4j
public class DevelopmentEmailService implements EmailService {

    @Override
    public void sendOtp(String to, String otp) {
        log.info("[SIMULATED EMAIL] To: {}, Subject: Forgot Password OTP, Content: Your OTP is: {}", to, otp);
        //System.out.println("[SIMULATED EMAIL] To: " + to + ", Subject: Forgot Password OTP, OTP: " + otp);
    }

    @Override
    public void sendPasswordResetNotification(String to, String temporaryPassword) {
        log.info("[SIMULATED EMAIL] To: {}, Subject: Password Reset Notification, Content: Your password was reset. Temporary password: {}", to, temporaryPassword);
        //System.out.println("[SIMULATED EMAIL] To: " + to + ", Subject: Password Reset Notification, Temporary Password: " + temporaryPassword);
    }

    @Override
    public void sendAccountCreationNotification(String to, String temporaryPassword) {
        log.info("[SIMULATED EMAIL] To: {}, Subject: Account Created, Content: Your account has been created. Temporary password: {}", to, temporaryPassword);
        //System.out.println("[SIMULATED EMAIL] To: " + to + ", Subject: Account Created, Temporary Password: " + temporaryPassword);
    }

    @Override
    public void sendEmail(String to, String subject, String body) {
        log.info("[SIMULATED EMAIL] To: {}, Subject: {}, Content: {}", to, subject, body);
        //System.out.println("[SIMULATED EMAIL] To: " + to + ", Subject: " + subject + ", Content: " + body);
    }
}
