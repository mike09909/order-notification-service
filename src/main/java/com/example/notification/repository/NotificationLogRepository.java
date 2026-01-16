package com.example.notification.repository;

import com.example.notification.entity.NotificationLog;
import com.example.notification.entity.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for NotificationLog entity.
 */
@Repository
public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {

    List<NotificationLog> findByOrderId(Long orderId);

    List<NotificationLog> findByStatus(NotificationStatus status);

    List<NotificationLog> findByOrderIdAndChannel(Long orderId, String channel);
}
