package com.oms.notification.event;

import lombok.*;
import java.math.BigDecimal;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OrderPlacedEvent {
    private String orderNumber;
    private String customerId;
    private String customerEmail;
    private BigDecimal totalAmount;
}
