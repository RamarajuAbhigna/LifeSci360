package com.lifesci360.repository;

import com.lifesci360.model.NotificationRecipient;
import com.lifesci360.model.Notification;
import com.lifesci360.constant.NotificationStatus;
import com.lifesci360.constant.NotificationCategory;
import com.lifesci360.constant.NotificationPriority;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRecipientRepository extends JpaRepository<NotificationRecipient, String>, JpaSpecificationExecutor<NotificationRecipient> {

    // Explicit HQL queries to avoid INNER JOIN on nullable sender field
    @Query("SELECT nr FROM NotificationRecipient nr " +
            "WHERE nr.user.username = :username " +
            "ORDER BY nr.notification.createdDate DESC")
    List<NotificationRecipient> findByUserUsernameOrderByNotificationCreatedDateDesc(@Param("username") String username);

    @Query("SELECT nr FROM NotificationRecipient nr " +
            "WHERE nr.user.username = :username AND nr.status = :status " +
            "ORDER BY nr.notification.createdDate DESC")
    List<NotificationRecipient> findByUserUsernameAndStatusOrderByNotificationCreatedDateDesc(@Param("username") String username, @Param("status") NotificationStatus status);

    @Query("SELECT nr FROM NotificationRecipient nr ORDER BY nr.notification.createdDate DESC")
    List<NotificationRecipient> findAllByOrderByNotificationCreatedDateDesc();

    @Query("SELECT nr FROM NotificationRecipient nr " +
            "WHERE nr.status = :status ORDER BY nr.notification.createdDate DESC")
    List<NotificationRecipient> findByStatusOrderByNotificationCreatedDateDesc(@Param("status") NotificationStatus status);

    // Main search query: null-safe on sender (LEFT JOIN semantics via IS NOT NULL guard)
    @Query("SELECT nr FROM NotificationRecipient nr " +
            "JOIN nr.notification n " +
            "LEFT JOIN n.sender s " +
            "WHERE nr.user.username = :username " +
            "AND (:status IS NULL OR nr.status = :status) " +
            "AND (:category IS NULL OR n.category = :category) " +
            "AND (:priority IS NULL OR n.priority = :priority) " +
            "AND (:search IS NULL OR (" +
            "  LOWER(n.title) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "  OR LOWER(n.message) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "  OR (s IS NOT NULL AND LOWER(s.username) LIKE LOWER(CONCAT('%', :search, '%')))" +
            ")) " +
            "ORDER BY n.createdDate DESC")
    List<NotificationRecipient> searchInbox(@Param("username") String username,
                                            @Param("status") NotificationStatus status,
                                            @Param("category") NotificationCategory category,
                                            @Param("priority") NotificationPriority priority,
                                            @Param("search") String search);

    @Modifying
    @Query("DELETE FROM NotificationRecipient nr WHERE nr.user.username = :username")
    void deleteByUsername(@Param("username") String username);

    @Modifying
    @Query("DELETE FROM NotificationRecipient nr WHERE nr.notification.notificationId = :notificationId")
    void deleteByNotificationId(@Param("notificationId") String notificationId);

    // Use com.lifesci360.constant.NotificationStatus enum constant, not string literal
    @Modifying
    @Query(value = "UPDATE notification_recipient nr JOIN user u ON nr.userid = u.userid SET nr.status = 'READ', nr.read_at = CURRENT_TIMESTAMP WHERE u.username = :username AND nr.status = 'UNREAD'", nativeQuery = true)
    void markAllAsReadForUser(@Param("username") String username);

    long countByUserUsernameAndStatus(String username, NotificationStatus status);

    long countByNotification(Notification notification);

    long countByNotificationAndStatus(Notification notification, NotificationStatus status);

    @Query("SELECT COUNT(nr) > 0 FROM NotificationRecipient nr WHERE nr.user.username = :username AND nr.notification.title = :title AND nr.status = :status")
    boolean existsByUsernameAndNotificationTitleAndStatus(@Param("username") String username, @Param("title") String title, @Param("status") NotificationStatus status);

    @Query("SELECT COUNT(nr) > 0 FROM NotificationRecipient nr WHERE nr.user.username = :username AND nr.notification.title = :title")
    boolean existsByUsernameAndNotificationTitle(@Param("username") String username, @Param("title") String title);
}
