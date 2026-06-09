package com.oms.notification.repository;

import com.oms.notification.model.Notification;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface NotificationRepository extends MongoRepository<Notification, String> {
    List<Notification> findByOrderNumber(String orderNumber);
    List<Notification> findByCustomerId(String customerId);
}
