package com.oms.notification.service;

import com.oms.notification.event.OrderPlacedEvent;
import com.oms.notification.model.Notification;
import com.oms.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;

    @KafkaListener(
        topics = "order-placed",
        groupId = "notification-service-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleOrderPlaced(OrderPlacedEvent event) {
        log.info("Notification triggered for order: {}", event.getOrderNumber());

        String message = String.format(
            "Dear Customer %s, your order %s has been placed successfully! Total: ₹%.2f",
            event.getCustomerId(), event.getOrderNumber(),
            event.getTotalAmount() == null ? 0.0 : event.getTotalAmount().doubleValue()
        );

        Notification notification = Notification.builder()
            .orderNumber(event.getOrderNumber())
            .customerId(event.getCustomerId())
            .type("ORDER_PLACED")
            .message(message)
            .channel("EMAIL")
            .sent(true)
            .sentAt(LocalDateTime.now())
            .build();

        notificationRepository.save(notification);

        // In production: integrate with SendGrid / Twilio / Firebase here
        log.info("Notification saved and sent for order: {}", event.getOrderNumber());
    }
}
