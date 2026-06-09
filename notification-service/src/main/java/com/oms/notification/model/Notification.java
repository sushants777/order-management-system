package com.oms.notification.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDateTime;

@Document(collection = "notifications")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Notification {

    @Id
    private String id;

    private String orderNumber;
    private String customerId;
    private String type;       // ORDER_PLACED, PAYMENT_SUCCESS, PAYMENT_FAILED
    private String message;
    private String channel;    // EMAIL, SMS, PUSH
    private boolean sent;
    private LocalDateTime sentAt;
}
