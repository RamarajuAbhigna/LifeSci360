package com.lifesci360.service;

import com.lifesci360.constant.*;
import com.lifesci360.dto.NotificationDto;
import com.lifesci360.exception.BadRequestException;
import com.lifesci360.exception.ResourceNotFoundException;
import com.lifesci360.model.Notification;
import com.lifesci360.model.NotificationRecipient;
import com.lifesci360.model.Role;
import com.lifesci360.model.User;
import com.lifesci360.repository.NotificationRecipientRepository;
import com.lifesci360.repository.NotificationRepository;
import com.lifesci360.repository.SiteRepository;
import com.lifesci360.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private NotificationRecipientRepository notificationRecipientRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SiteRepository siteRepository;
    @Mock
    private EmailService emailService;

    @InjectMocks
    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("testuser", "password")
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldCreateNotificationSuccessfully() {
        User sender = User.builder().id("USR-0001").username("testuser").role(new Role(null, RoleName.ROLE_ADMIN)).build();
        User recipientUser = User.builder().id("USR-0002").email("test@example.com").username("recipient").build();
        
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(sender));
        when(userRepository.findById("USR-0002")).thenReturn(Optional.of(recipientUser));

        Notification savedNotif = Notification.builder()
                .notificationId("NOT-0001")
                .sender(sender)
                .title("Test Title")
                .message("Test Message")
                .priority(NotificationPriority.HIGH)
                .category(NotificationCategory.SYSTEM)
                .createdDate(LocalDateTime.now())
                .recipientSummary("1 Users")
                .build();
                
        when(notificationRepository.save(any(Notification.class))).thenReturn(savedNotif);

        NotificationDto dto = NotificationDto.builder()
                .title("Test Title")
                .message("Test Message")
                .priority("HIGH")
                .category("SYSTEM")
                .targetUserIds(List.of("USR-0002"))
                .build();

        NotificationDto response = notificationService.createNotification(dto);
        
        assertNotNull(response);
        assertEquals("NOT-0001", response.getNotificationId());
        assertEquals("Test Title", response.getTitle());
        verify(notificationRecipientRepository, times(1)).save(any(NotificationRecipient.class));
        verify(emailService, times(1)).sendEmail(eq("test@example.com"), anyString(), eq("Test Message"));
    }

    @Test
    void shouldThrowBadRequestWhenNoRecipientsFound() {
        User sender = User.builder().id("USR-0001").username("testuser").build();
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(sender));
        
        // Target an unknown user
        when(userRepository.findById("USR-UNKNOWN")).thenReturn(Optional.empty());

        NotificationDto dto = NotificationDto.builder()
                .title("Test Title")
                .message("Test Message")
                .priority("HIGH")
                .category("SYSTEM")
                .targetUserIds(List.of("USR-UNKNOWN"))
                .build();

        assertThrows(BadRequestException.class, () -> notificationService.createNotification(dto));
    }

    @Test
    void shouldSendNotificationToUserSuccessfully() {
        User user = User.builder().id("USR-0001").username("recipient").email("test@example.com").build();
        
        Notification savedNotif = Notification.builder().notificationId("NOT-0001").build();
        when(notificationRepository.save(any(Notification.class))).thenReturn(savedNotif);

        notificationService.sendNotificationToUser(user, "message", "SYSTEM");
        
        verify(notificationRepository).save(any(Notification.class));
        verify(notificationRecipientRepository).save(any(NotificationRecipient.class));
        verify(emailService).sendEmail(eq("test@example.com"), anyString(), eq("message"));
    }

    @Test
    void shouldSearchInboxSuccessfully() {
        User user = User.builder().id("USR-0001").username("recipient").build();
        Notification n = Notification.builder().notificationId("NOT-0001").category(NotificationCategory.SYSTEM).priority(NotificationPriority.LOW).build();
        NotificationRecipient nr = NotificationRecipient.builder().recipientId("NR-0001").notification(n).user(user).status(NotificationStatus.UNREAD).build();
        
        when(notificationRecipientRepository.searchInbox("recipient", NotificationStatus.UNREAD, null, null, null))
                .thenReturn(Collections.singletonList(nr));

        List<NotificationDto> list = notificationService.searchInbox("recipient", "UNREAD", null, null, null);
        assertNotNull(list);
        assertEquals(1, list.size());
    }

    @Test
    void shouldSearchOutboxSuccessfully() {
        Notification n = Notification.builder().notificationId("NOT-0001").category(NotificationCategory.SYSTEM).priority(NotificationPriority.LOW).build();
        when(notificationRepository.searchOutbox("testuser", NotificationCategory.SYSTEM, null, null))
                .thenReturn(Collections.singletonList(n));

        List<NotificationDto> list = notificationService.searchOutbox("testuser", "SYSTEM", null, null);
        assertNotNull(list);
        assertEquals(1, list.size());
    }

    @Test
    void shouldMarkAsReadSuccessfully() {
        User user = User.builder().id("USR-0001").username("testuser").build();
        Notification n = Notification.builder().notificationId("NOT-0001").category(NotificationCategory.SYSTEM).priority(NotificationPriority.LOW).build();
        NotificationRecipient nr = NotificationRecipient.builder().recipientId("NR-0001").notification(n).user(user).status(NotificationStatus.UNREAD).build();
        
        when(notificationRecipientRepository.findById("NR-0001")).thenReturn(Optional.of(nr));
        when(notificationRecipientRepository.save(any(NotificationRecipient.class))).thenAnswer(i -> i.getArgument(0));

        NotificationDto response = notificationService.markAsRead("NR-0001", "testuser", false);
        assertNotNull(response);
        assertEquals(NotificationStatus.READ.name(), response.getStatus());
    }

    @Test
    void shouldThrowAccessDeniedWhenMarkingAnotherUsersNotificationWithoutAdmin() {
        User user = User.builder().id("USR-0001").username("otheruser").build();
        NotificationRecipient nr = NotificationRecipient.builder().recipientId("NR-0001").user(user).build();
        
        when(notificationRecipientRepository.findById("NR-0001")).thenReturn(Optional.of(nr));

        assertThrows(AccessDeniedException.class, () -> notificationService.markAsRead("NR-0001", "testuser", false));
    }

    @Test
    void shouldDeleteNotificationInboxSuccessfully() {
        User user = User.builder().id("USR-0001").username("testuser").build();
        NotificationRecipient nr = NotificationRecipient.builder().recipientId("NR-0001").user(user).build();
        
        when(notificationRecipientRepository.findById("NR-0001")).thenReturn(Optional.of(nr));

        assertDoesNotThrow(() -> notificationService.deleteNotification("NR-0001", "testuser", false));
        verify(notificationRecipientRepository).delete(nr);
    }
    
    @Test
    void shouldMarkAllAsReadSuccessfully() {
        notificationService.markAllAsRead("testuser");
        verify(notificationRecipientRepository).markAllAsReadForUser("testuser");
    }

    @Test
    void shouldMarkAsUnreadSuccessfully() {
        User user = User.builder().id("USR-0001").username("testuser").build();
        Notification n = Notification.builder().notificationId("NOT-0001").category(NotificationCategory.SYSTEM).priority(NotificationPriority.LOW).build();
        NotificationRecipient nr = NotificationRecipient.builder().recipientId("NR-0001").notification(n).user(user).status(NotificationStatus.READ).build();

        when(notificationRecipientRepository.findById("NR-0001")).thenReturn(Optional.of(nr));
        when(notificationRecipientRepository.save(any(NotificationRecipient.class))).thenAnswer(i -> i.getArgument(0));

        NotificationDto response = notificationService.markAsUnread("NR-0001", "testuser", false);
        assertNotNull(response);
        assertEquals(NotificationStatus.UNREAD.name(), response.getStatus());
    }

    @Test
    void shouldSendNotificationToRoleSuccessfully() {
        User user = User.builder().id("USR-0002").username("tech").email("tech@example.com").build();
        when(userRepository.findByRoleName(RoleName.ROLE_LAB_TECHNICIAN)).thenReturn(Collections.singletonList(user));
        when(notificationRepository.save(any(Notification.class))).thenReturn(Notification.builder().notificationId("NOT-0002").build());

        notificationService.sendNotificationToRole(RoleName.ROLE_LAB_TECHNICIAN, "Role Alert Title", "Role Alert Message", "SYSTEM");

        verify(notificationRepository).save(any(Notification.class));
        verify(notificationRecipientRepository).save(any(NotificationRecipient.class));
        verify(emailService).sendEmail(eq("tech@example.com"), anyString(), eq("Role Alert Message"));
    }

    @Test
    void shouldSendNotificationToUsersSuccessfully() {
        User user1 = User.builder().id("USR-0002").username("user1").email("user1@example.com").build();
        User user2 = User.builder().id("USR-0003").username("user2").email("user2@example.com").build();
        when(notificationRepository.save(any(Notification.class))).thenReturn(Notification.builder().notificationId("NOT-0003").build());

        notificationService.sendNotificationToUsers(List.of(user1, user2), "Users Alert Title", "Users Alert Message", "SYSTEM");

        verify(notificationRepository, times(2)).save(any(Notification.class));
        verify(notificationRecipientRepository, times(2)).save(any(NotificationRecipient.class));
        verify(emailService).sendEmail(eq("user1@example.com"), anyString(), eq("Users Alert Message"));
        verify(emailService).sendEmail(eq("user2@example.com"), anyString(), eq("Users Alert Message"));
    }

    @Test
    void shouldGetUserNotificationsSuccessfully() {
        User user = User.builder().id("USR-0001").username("testuser").build();
        Notification n = Notification.builder().notificationId("NOT-0001").category(NotificationCategory.SYSTEM).priority(NotificationPriority.LOW).build();
        NotificationRecipient nr = NotificationRecipient.builder().recipientId("NR-0001").notification(n).user(user).status(NotificationStatus.UNREAD).build();

        when(notificationRecipientRepository.findByUserUsernameOrderByNotificationCreatedDateDesc("testuser"))
                .thenReturn(Collections.singletonList(nr));

        List<NotificationDto> results = notificationService.getUserNotifications("testuser");
        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals("NR-0001", results.get(0).getNotificationId());
    }

    @Test
    void shouldGetUserNotificationsByStatusSuccessfully() {
        User user = User.builder().id("USR-0001").username("testuser").build();
        Notification n = Notification.builder().notificationId("NOT-0001").category(NotificationCategory.SYSTEM).priority(NotificationPriority.LOW).build();
        NotificationRecipient nr = NotificationRecipient.builder().recipientId("NR-0001").notification(n).user(user).status(NotificationStatus.UNREAD).build();

        when(notificationRecipientRepository.findByUserUsernameAndStatusOrderByNotificationCreatedDateDesc("testuser", NotificationStatus.UNREAD))
                .thenReturn(Collections.singletonList(nr));

        List<NotificationDto> results = notificationService.getUserNotificationsByStatus("testuser", "UNREAD");
        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals("NR-0001", results.get(0).getNotificationId());

        // Test with invalid status
        List<NotificationDto> invalidResults = notificationService.getUserNotificationsByStatus("testuser", "INVALID");
        assertTrue(invalidResults.isEmpty());
    }

    @Test
    void shouldGetAllNotificationsSuccessfully() {
        User user = User.builder().id("USR-0001").username("testuser").build();
        Notification n = Notification.builder().notificationId("NOT-0001").category(NotificationCategory.SYSTEM).priority(NotificationPriority.LOW).build();
        NotificationRecipient nr = NotificationRecipient.builder().recipientId("NR-0001").notification(n).user(user).status(NotificationStatus.UNREAD).build();

        when(notificationRecipientRepository.findAllByOrderByNotificationCreatedDateDesc())
                .thenReturn(Collections.singletonList(nr));

        List<NotificationDto> results = notificationService.getAllNotifications();
        assertNotNull(results);
        assertEquals(1, results.size());
    }

    @Test
    void shouldGetAllNotificationsByStatusSuccessfully() {
        User user = User.builder().id("USR-0001").username("testuser").build();
        Notification n = Notification.builder().notificationId("NOT-0001").category(NotificationCategory.SYSTEM).priority(NotificationPriority.LOW).build();
        NotificationRecipient nr = NotificationRecipient.builder().recipientId("NR-0001").notification(n).user(user).status(NotificationStatus.UNREAD).build();

        when(notificationRecipientRepository.findByStatusOrderByNotificationCreatedDateDesc(NotificationStatus.UNREAD))
                .thenReturn(Collections.singletonList(nr));

        List<NotificationDto> results = notificationService.getAllNotificationsByStatus("UNREAD");
        assertNotNull(results);
        assertEquals(1, results.size());

        // Test with invalid status
        List<NotificationDto> invalidResults = notificationService.getAllNotificationsByStatus("INVALID");
        assertTrue(invalidResults.isEmpty());
    }
}
