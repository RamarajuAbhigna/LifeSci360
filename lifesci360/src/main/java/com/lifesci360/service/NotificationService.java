package com.lifesci360.service;

import com.lifesci360.constant.*;
import com.lifesci360.dto.NotificationDto;
import com.lifesci360.exception.BadRequestException;
import com.lifesci360.exception.ResourceNotFoundException;
import com.lifesci360.model.*;
import com.lifesci360.repository.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationRecipientRepository notificationRecipientRepository;
    private final UserRepository userRepository;
    private final SiteRepository siteRepository;
    private final EmailService emailService;

    public NotificationService(NotificationRepository notificationRepository,
                               NotificationRecipientRepository notificationRecipientRepository,
                               UserRepository userRepository,
                               SiteRepository siteRepository,
                               EmailService emailService) {
        this.notificationRepository = notificationRepository;
        this.notificationRecipientRepository = notificationRecipientRepository;
        this.userRepository = userRepository;
        this.siteRepository = siteRepository;
        this.emailService = emailService;
    }

    /**
     * Completely redesigned API-facing compose method.
     * Resolves unique recipients from selected users, roles, and sites.
     */
    @Transactional
    public NotificationDto createNotification(NotificationDto dto) {
        log.info("createNotification: Title: {}, category: {}", dto.getTitle(), dto.getCategory());

        String currentUsername = SecurityContextHolder.getContext().getAuthentication().getName();
        User sender = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Logged-in sender user not found: " + currentUsername));

        // 1. Parse Enums
        NotificationPriority priority;
        try {
            priority = NotificationPriority.valueOf(dto.getPriority().toUpperCase());
        } catch (Exception e) {
            throw new BadRequestException("Invalid priority value: " + dto.getPriority());
        }

        NotificationCategory category;
        try {
            category = NotificationCategory.valueOf(dto.getCategory().toUpperCase());
        } catch (Exception e) {
            throw new BadRequestException("Invalid category value: " + dto.getCategory());
        }

        // 2. Resolve Unique Recipients
        Set<User> recipients = new HashSet<>();
        List<String> targetUserIds = dto.getTargetUserIds();
        List<String> targetRoles = dto.getTargetRoles();
        List<String> targetSiteIds = dto.getTargetSiteIds();

        if (targetUserIds != null) {
            for (String uId : targetUserIds) {
                userRepository.findById(uId).ifPresent(recipients::add);
            }
        }

        if (targetRoles != null) {
            for (String roleStr : targetRoles) {
                try {
                    com.lifesci360.constant.RoleName rName = com.lifesci360.constant.RoleName.valueOf(roleStr.toUpperCase());
                    recipients.addAll(userRepository.findByRoleName(rName));
                } catch (Exception ignore) {}
            }
        }

        if (targetSiteIds != null) {
            for (String sId : targetSiteIds) {
                siteRepository.findById(sId).ifPresent(site -> {
                    recipients.addAll(userRepository.findByAssignedSite(site));
                });
            }
        }

        if (recipients.isEmpty()) {
            throw new BadRequestException("Notification must have at least one recipient user.");
        }

        // 3. Build Recipient Summary Text for Outbox Table
        List<String> summaryParts = new ArrayList<>();
        if (targetUserIds != null && !targetUserIds.isEmpty()) {
            summaryParts.add(targetUserIds.size() + (targetUserIds.size() == 1 ? " User" : " Users"));
        }
        if (targetRoles != null && !targetRoles.isEmpty()) {
            for (String roleStr : targetRoles) {
                String cleanRole = roleStr.replace("ROLE_", "").replace("_", " ");
                cleanRole = cleanRole.substring(0, 1).toUpperCase() + cleanRole.substring(1).toLowerCase();
                summaryParts.add(cleanRole + "s");
            }
        }
        if (targetSiteIds != null && !targetSiteIds.isEmpty()) {
            for (String sId : targetSiteIds) {
                siteRepository.findById(sId).ifPresent(site -> {
                    summaryParts.add(site.getName());
                });
            }
        }
        String recipientSummary = summaryParts.isEmpty() ? recipients.size() + " Users" : String.join(", ", summaryParts);

        // 4. Save Main Notification Entity
        Notification notification = Notification.builder()
                .title(dto.getTitle())
                .message(dto.getMessage())
                .priority(priority)
                .category(category)
                .sender(sender)
                .createdDate(LocalDateTime.now())
                .targetUserIds(targetUserIds != null ? String.join(",", targetUserIds) : null)
                .targetRoles(targetRoles != null ? String.join(",", targetRoles) : null)
                .targetSites(targetSiteIds != null ? String.join(",", targetSiteIds) : null)
                .recipientSummary(recipientSummary)
                .build();

        Notification savedNotification = notificationRepository.save(notification);

        // 5. Save Notification Recipient copies
        for (User recipient : recipients) {
            NotificationRecipient recipientCopy = NotificationRecipient.builder()
                    .notification(savedNotification)
                    .user(recipient)
                    .status(NotificationStatus.UNREAD)
                    .build();
            notificationRecipientRepository.save(recipientCopy);

            // simulated email integration
            emailService.sendEmail(recipient.getEmail(), "LifeSci360: " + dto.getTitle(), dto.getMessage());
        }

        log.info("createNotification: Created notification with ID: {} targeting {} unique recipients", 
                savedNotification.getNotificationId(), recipients.size());

        return mapToDto(savedNotification);
    }

    /**
     * Backward-compatible trigger method called by other modules (VisitService, SampleService, etc.).
     * Auto-resolves default priority and title, creating a system notification with no sender.
     */
    @Transactional
    public void sendNotificationToUser(User user, String message, String categoryStr) {
        NotificationCategory category = resolveCategory(categoryStr);
        String title = "System Update - " + category.name();
        sendNotificationToUser(user, title, message, categoryStr);
    }

    /**
     * System notification method with custom title and deduplication guard.
     * Prevents duplicate unread notifications with the exact same title for the same user.
     */
    @Transactional
    public void sendNotificationToUser(User user, String title, String message, String categoryStr) {
        if (user == null) return;
        
        NotificationCategory category = resolveCategory(categoryStr);
        NotificationPriority priority = resolvePriority(message, categoryStr);

        // Deduplication check: do not create duplicate notification with identical title for the user
        // Critical priority notifications (e.g. Critical Lab Results) bypass this check to ensure safety alerts are always delivered.
        if (priority != NotificationPriority.CRITICAL && notificationRecipientRepository.existsByUsernameAndNotificationTitle(user.getUsername(), title)) {
            log.debug("sendNotificationToUser: Skipping duplicate notification for user {} with title: '{}'", user.getUsername(), title);
            return;
        }

        log.debug("sendNotificationToUser: Sending auto-generated alert to: {} with title: {}", user.getUsername(), title);

        Notification notification = Notification.builder()
                .title(title)
                .message(message)
                .priority(priority)
                .category(category)
                .sender(null) // SYSTEM
                .createdDate(LocalDateTime.now())
                .recipientSummary(user.getUsername())
                .build();

        Notification saved = notificationRepository.save(notification);

        NotificationRecipient recipient = NotificationRecipient.builder()
                .notification(saved)
                .user(user)
                .status(NotificationStatus.UNREAD)
                .build();
        notificationRecipientRepository.save(recipient);

        // simulated email
        emailService.sendEmail(user.getEmail(), "LifeSci360: " + title, message);
    }

    /**
     * Backward-compatible trigger method called by other modules.
     */
    @Transactional
    public void sendNotificationToRole(com.lifesci360.constant.RoleName roleName, String message, String categoryStr) {
        NotificationCategory category = resolveCategory(categoryStr);
        String title = "System Alert - " + category.name();
        sendNotificationToRole(roleName, title, message, categoryStr);
    }

    @Transactional
    public void sendNotificationToRole(com.lifesci360.constant.RoleName roleName, String title, String message, String categoryStr) {
        log.debug("sendNotificationToRole: Sending auto-generated alert to: {} with title: {}", roleName, title);
        List<User> users = userRepository.findByRoleName(roleName);
        for (User user : users) {
            sendNotificationToUser(user, title, message, categoryStr);
        }
    }

    /**
     * Backward-compatible trigger method called by other modules.
     */
    @Transactional
    public void sendNotificationToUsers(List<User> users, String message, String categoryStr) {
        NotificationCategory category = resolveCategory(categoryStr);
        String title = "System Alert - " + category.name();
        sendNotificationToUsers(users, title, message, categoryStr);
    }

    @Transactional
    public void sendNotificationToUsers(List<User> users, String title, String message, String categoryStr) {
        log.debug("sendNotificationToUsers: Sending alerts to {} users with title: {}", users.size(), title);
        for (User user : users) {
            sendNotificationToUser(user, title, message, categoryStr);
        }
    }

    /**
     * Search and retrieve received notifications (Inbox) for a user with status, category, priority, and text filters.
     */
    @Transactional(readOnly = true)
    public List<NotificationDto> searchInbox(String username, String statusStr, String categoryStr, String priorityStr, String search) {
        log.info("searchInbox for user: {}, status: {}, category: {}, priority: {}, search: {}", 
                username, statusStr, categoryStr, priorityStr, search);

        NotificationStatus status = null;
        if (statusStr != null && !statusStr.trim().isEmpty()) {
            try {
                status = NotificationStatus.valueOf(statusStr.toUpperCase());
            } catch (Exception ignore) {}
        }

        NotificationCategory category = null;
        if (categoryStr != null && !categoryStr.trim().isEmpty()) {
            try {
                category = NotificationCategory.valueOf(categoryStr.toUpperCase());
            } catch (Exception ignore) {}
        }

        NotificationPriority priority = null;
        if (priorityStr != null && !priorityStr.trim().isEmpty()) {
            try {
                priority = NotificationPriority.valueOf(priorityStr.toUpperCase());
            } catch (Exception ignore) {}
        }

        String searchPattern = (search != null && !search.trim().isEmpty()) ? search.trim() : null;

        return notificationRecipientRepository.searchInbox(username, status, category, priority, searchPattern)
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    /**
     * Search and retrieve sent notifications (Outbox) by a user.
     */
    @Transactional(readOnly = true)
    public List<NotificationDto> searchOutbox(String username, String categoryStr, String priorityStr, String search) {
        log.info("searchOutbox for user: {}, category: {}, priority: {}, search: {}", username, categoryStr, priorityStr, search);

        NotificationCategory category = null;
        if (categoryStr != null && !categoryStr.trim().isEmpty()) {
            try {
                category = NotificationCategory.valueOf(categoryStr.toUpperCase());
            } catch (Exception ignore) {}
        }

        NotificationPriority priority = null;
        if (priorityStr != null && !priorityStr.trim().isEmpty()) {
            try {
                priority = NotificationPriority.valueOf(priorityStr.toUpperCase());
            } catch (Exception ignore) {}
        }

        String searchPattern = (search != null && !search.trim().isEmpty()) ? search.trim() : null;

        return notificationRepository.searchOutbox(username, category, priority, searchPattern)
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    /**
     * Mark a single notification recipient record as READ.
     */
    @Transactional
    public NotificationDto markAsRead(String recipientId, String username, boolean isAdmin) {
        log.info("markAsRead called: recipientId: {} by user: {}", recipientId, username);
        NotificationRecipient nr = notificationRecipientRepository.findById(recipientId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification recipient record not found: " + recipientId));

        if (!isAdmin && !nr.getUser().getUsername().equalsIgnoreCase(username)) {
            throw new org.springframework.security.access.AccessDeniedException("You are not authorized to modify this notification.");
        }

        nr.setStatus(NotificationStatus.READ);
        nr.setReadAt(LocalDateTime.now());
        return mapToDto(notificationRecipientRepository.save(nr));
    }

    /**
     * Mark a single notification recipient record as UNREAD.
     */
    @Transactional
    public NotificationDto markAsUnread(String recipientId, String username, boolean isAdmin) {
        log.info("markAsUnread called: recipientId: {} by user: {}", recipientId, username);
        NotificationRecipient nr = notificationRecipientRepository.findById(recipientId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification recipient record not found: " + recipientId));

        if (!isAdmin && !nr.getUser().getUsername().equalsIgnoreCase(username)) {
            throw new org.springframework.security.access.AccessDeniedException("You are not authorized to modify this notification.");
        }

        nr.setStatus(NotificationStatus.UNREAD);
        nr.setReadAt(null);
        return mapToDto(notificationRecipientRepository.save(nr));
    }

    /**
     * Delete a notification copy (Inbox) or a main notification (Outbox).
     */
    @Transactional
    public void deleteNotification(String id, String username, boolean isAdmin) {
        log.info("deleteNotification called: ID: {} by user: {}", id, username);

        // Try recipient record first (Inbox deletion)
        Optional<NotificationRecipient> optRecipient = notificationRecipientRepository.findById(id);
        if (optRecipient.isPresent()) {
            NotificationRecipient nr = optRecipient.get();
            if (!isAdmin && !nr.getUser().getUsername().equalsIgnoreCase(username)) {
                throw new org.springframework.security.access.AccessDeniedException("You are not authorized to delete this notification.");
            }
            notificationRecipientRepository.delete(nr);
            log.info("deleteNotification: Deleted recipient record: {}", id);
            return;
        }

        // Try main notification record (Outbox deletion)
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification record not found with ID: " + id));

        if (!isAdmin && (n.getSender() == null || !n.getSender().getUsername().equalsIgnoreCase(username))) {
            throw new org.springframework.security.access.AccessDeniedException("You are not authorized to delete this notification outbox entry.");
        }

        // Delete recipient copies first
        notificationRecipientRepository.deleteByNotificationId(id);
        // Delete main record
        notificationRepository.delete(n);
        log.info("deleteNotification: Deleted outbox notification and recipients: {}", id);
    }

    /**
     * Mark all unread notifications as read for a specific user.
     */
    @Transactional
    public void markAllAsRead(String username) {
        log.info("markAllAsRead for user: {}", username);
        notificationRecipientRepository.markAllAsReadForUser(username);
    }

    // Helper methods to resolve Category and Priority from system trigger parameters
    private NotificationCategory resolveCategory(String categoryStr) {
        if (categoryStr == null) return NotificationCategory.SYSTEM;
        String clean = categoryStr.trim().toUpperCase();
        try {
            return NotificationCategory.valueOf(clean);
        } catch (Exception ignore) {}

        // Fallback checks
        if (clean.contains("VISIT")) return NotificationCategory.VISIT;
        if (clean.contains("SAMPLE")) return NotificationCategory.SAMPLE;
        if (clean.contains("PATIENT")) return NotificationCategory.PATIENT;
        if (clean.contains("PROTOCOL")) return NotificationCategory.PROTOCOL;
        if (clean.contains("COMPLIANCE")) return NotificationCategory.COMPLIANCE;
        if (clean.contains("LAB") || clean.contains("RESULT")) return NotificationCategory.LABORATORY;

        return NotificationCategory.SYSTEM;
    }

    private NotificationPriority resolvePriority(String message, String categoryStr) {
        String msg = message.toLowerCase();
        if (msg.contains("missed") || msg.contains("critical") || msg.contains("warning") || msg.contains("deviation")) {
            return NotificationPriority.CRITICAL;
        }
        if (categoryStr != null && (categoryStr.toUpperCase().contains("WARNING") || categoryStr.toUpperCase().contains("CRITICAL"))) {
            return NotificationPriority.HIGH;
        }
        return NotificationPriority.MEDIUM;
    }

    // DTO Mappers
    public NotificationDto mapToDto(NotificationRecipient nr) {
        return NotificationDto.builder()
                .notificationId(nr.getRecipientId())
                .title(nr.getNotification().getTitle())
                .message(nr.getNotification().getMessage())
                .priority(nr.getNotification().getPriority().name())
                .category(nr.getNotification().getCategory().name())
                .status(nr.getStatus().name())
                .createdDate(nr.getNotification().getCreatedDate())
                .senderUsername(nr.getNotification().getSender() != null ? nr.getNotification().getSender().getUsername() : "SYSTEM")
                .senderRole(nr.getNotification().getSender() != null && nr.getNotification().getSender().getRole() != null 
                        ? nr.getNotification().getSender().getRole().getName().name() : "SYSTEM")
                .build();
    }

    public NotificationDto mapToDto(Notification n) {
        long total = notificationRecipientRepository.countByNotification(n);
        long read = notificationRecipientRepository.countByNotificationAndStatus(n, NotificationStatus.READ);

        List<String> targetUsers = n.getTargetUserIds() != null && !n.getTargetUserIds().isEmpty() 
                ? Arrays.asList(n.getTargetUserIds().split(",")) : Collections.emptyList();
        List<String> targetRoles = n.getTargetRoles() != null && !n.getTargetRoles().isEmpty() 
                ? Arrays.asList(n.getTargetRoles().split(",")) : Collections.emptyList();
        List<String> targetSites = n.getTargetSites() != null && !n.getTargetSites().isEmpty() 
                ? Arrays.asList(n.getTargetSites().split(",")) : Collections.emptyList();

        return NotificationDto.builder()
                .notificationId(n.getNotificationId())
                .title(n.getTitle())
                .message(n.getMessage())
                .priority(n.getPriority().name())
                .category(n.getCategory().name())
                .status(null)
                .createdDate(n.getCreatedDate())
                .senderUsername(n.getSender() != null ? n.getSender().getUsername() : "SYSTEM")
                .senderRole(n.getSender() != null && n.getSender().getRole() != null 
                        ? n.getSender().getRole().getName().name() : "SYSTEM")
                .targetUserIds(targetUsers)
                .targetRoles(targetRoles)
                .targetSiteIds(targetSites)
                .totalRecipients((int) total)
                .readCount((int) read)
                .recipientSummary(n.getRecipientSummary())
                .build();
    }

    // Keep legacy support for getmyNotifications endpoint if not using mode parameter (standard fallback)
    @Transactional(readOnly = true)
    public List<NotificationDto> getUserNotifications(String username) {
        return notificationRecipientRepository.findByUserUsernameOrderByNotificationCreatedDateDesc(username)
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getUserNotificationsByStatus(String username, String statusStr) {
        try {
            NotificationStatus status = NotificationStatus.valueOf(statusStr.toUpperCase());
            return notificationRecipientRepository.findByUserUsernameAndStatusOrderByNotificationCreatedDateDesc(username, status)
                    .stream()
                    .map(this::mapToDto)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getAllNotifications() {
        return notificationRecipientRepository.findAllByOrderByNotificationCreatedDateDesc()
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getAllNotificationsByStatus(String statusStr) {
        try {
            NotificationStatus status = NotificationStatus.valueOf(statusStr.toUpperCase());
            return notificationRecipientRepository.findByStatusOrderByNotificationCreatedDateDesc(status)
                    .stream()
                    .map(this::mapToDto)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
