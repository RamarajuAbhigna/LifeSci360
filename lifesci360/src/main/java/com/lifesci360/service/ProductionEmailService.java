package com.lifesci360.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "app.mode", havingValue = "production")
@Slf4j
public class ProductionEmailService implements EmailService {

    private final JavaMailSender mailSender;

    public ProductionEmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void sendOtp(String to, String otp) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject("Forgot Password OTP");
            message.setText("Your OTP verification code is: " + otp + "\n\nThis OTP is valid for 10 minutes.");
            mailSender.send(message);
            log.info("Successfully sent OTP email to: {}", to);
        } catch (Exception e) {
            log.error("Failed to send OTP email to: {}", to, e);
            throw new RuntimeException("Email delivery failed", e);
        }
    }

    @Override
    public void sendPasswordResetNotification(String to, String temporaryPassword) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject("Password Reset Notification");
            message.setText("Your password has been reset by an administrator.\n\nYour temporary password is: " + temporaryPassword + "\n\nPlease login and change your password immediately.");
            mailSender.send(message);
            log.info("Successfully sent password reset email to: {}", to);
        } catch (Exception e) {
            log.error("Failed to send password reset email to: {}", to, e);
            throw new RuntimeException("Email delivery failed", e);
        }
    }

    @Override
    public void sendAccountCreationNotification(String to, String temporaryPassword) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject("Account Created");
            message.setText("Your account has been created on LifeSci360.\n\nYour temporary password is: " + temporaryPassword + "\n\nPlease login and change your password immediately.");
            mailSender.send(message);
            log.info("Successfully sent account creation email to: {}", to);
        } catch (Exception e) {
            log.error("Failed to send account creation email to: {}", to, e);
            throw new RuntimeException("Email delivery failed", e);
        }
    }

    @Override
    public void sendEmail(String to, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Successfully sent email to: {}", to);
        } catch (Exception e) {
            log.error("Failed to send email to: {}", to, e);
            throw new RuntimeException("Email delivery failed", e);
        }
    }
}
