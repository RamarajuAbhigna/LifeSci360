package com.lifesci360.repository;

import com.lifesci360.model.Notification;
import com.lifesci360.model.User;
import com.lifesci360.constant.NotificationCategory;
import com.lifesci360.constant.NotificationPriority;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, String> {

    // Fix: also fix the OR predicate parentheses for the search term
    @Query("SELECT n FROM Notification n WHERE n.sender.username = :username " +
            "AND (:category IS NULL OR n.category = :category) " +
            "AND (:priority IS NULL OR n.priority = :priority) " +
            "AND (:search IS NULL OR (" +
            "  LOWER(n.title) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "  OR LOWER(n.message) LIKE LOWER(CONCAT('%', :search, '%'))" +
            ")) " +
            "ORDER BY n.createdDate DESC")
    List<Notification> searchOutbox(@Param("username") String username,
                                    @Param("category") NotificationCategory category,
                                    @Param("priority") NotificationPriority priority,
                                    @Param("search") String search);

    @Modifying
    @Query("DELETE FROM NotificationRecipient nr WHERE nr.user = :user")
    void deleteRecipientsByUser(@Param("user") User user);

    @Modifying
    @Query("DELETE FROM Notification n WHERE n.sender = :user")
    void deleteBySender(@Param("user") User user);

    @Transactional
    default void deleteByUser(User user) {
        deleteRecipientsByUser(user);
        deleteBySender(user);
    }
}
