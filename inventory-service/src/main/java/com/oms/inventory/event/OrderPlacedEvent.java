package com.oms.inventory.event;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderPlacedEvent {
    private String orderNumber;
    private String customerId;
    private String customerEmail;
    private BigDecimal totalAmount;
    private List<OrderItemDetail> items;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class OrderItemDetail {
        private String skuCode;
        private String productName;
        private Integer quantity;
        private BigDecimal price;
    }
}