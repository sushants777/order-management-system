package com.oms.order.service;

import com.oms.order.client.InventoryClient;
import com.oms.order.dto.OrderDtos.*;
import com.oms.order.event.OrderPlacedEvent;
import com.oms.order.event.PaymentFailedEvent;
import com.oms.order.model.Order;
import com.oms.order.model.Order.OrderStatus;
import com.oms.order.model.OrderItem;
import com.oms.order.repository.OrderRepository;
import com.oms.order.event.PaymentCompletedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    //private final InventoryClient inventoryClient;
    private final KafkaTemplate<String, OrderPlacedEvent> kafkaTemplate;

    private static final String ORDER_TOPIC = "order-placed";

    @Transactional
    public OrderResponse placeOrder(OrderRequest request) {
        log.info("Placing order for customer: {}", request.getCustomerId());

        // 1. Check inventory via Feign REST call
//        List<InventoryRequest> inventoryChecks = request.getItems().stream()
//            .map(item -> new InventoryRequest(item.getSkuCode(), item.getQuantity()))
//            .collect(Collectors.toList());
//
//        log.info("Calling inventory service for {} items", inventoryChecks.size());
//
//        Boolean inStock;
//        try {
//            inStock = inventoryClient.checkInventory(inventoryChecks);
//            log.info("Inventory check result: {}", inStock);
//        } catch (Exception e) {
//            log.error("Inventory service call failed: {}", e);
//            throw new IllegalStateException("Inventory service unavailable. Please try again.");
//        }



//        if (!Boolean.TRUE.equals(inStock)) {
//            throw new IllegalStateException("One or more items are out of stock.");
//        }

        // 2. Build and save order
        String orderNumber = UUID.randomUUID().toString();
        Order order = Order.builder()
            .orderNumber(orderNumber)
            .customerId(request.getCustomerId())
            .status(OrderStatus.PENDING)
            .build();

        List<OrderItem> items = request.getItems().stream()
            .map(i -> OrderItem.builder()
                .order(order)
                .skuCode(i.getSkuCode())
                .productName(i.getProductName())
                .quantity(i.getQuantity())
                .price(i.getPrice())
                .build())
            .collect(Collectors.toList());

        order.setItems(items);
        order.setTotalAmount(items.stream()
            .map(i -> i.getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add));

        Order saved = orderRepository.save(order);
        log.info("Order saved with number: {}", orderNumber);

        // 3. Publish Kafka event → triggers Payment & Notification
        OrderPlacedEvent event = OrderPlacedEvent.builder()
            .orderNumber(orderNumber)
            .customerId(request.getCustomerId())
            .totalAmount(saved.getTotalAmount())
            .items(items.stream()
                .map(i -> OrderPlacedEvent.OrderItemDetail.builder()
                    .skuCode(i.getSkuCode())
                    .productName(i.getProductName())
                    .quantity(i.getQuantity())
                    .price(i.getPrice())
                    .build())
                .collect(Collectors.toList()))
            .build();

         kafkaTemplate.send("order-placed", orderNumber, event);
 log.info("OrderPlacedEvent published for order: {}", orderNumber);
       // log.info("Kafka disabled - order saved successfully: {}", orderNumber);


        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(String orderNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
            .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderNumber));
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAll().stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
    }

    private OrderResponse toResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems() == null ? List.of() :
            order.getItems().stream()
                .map(i -> OrderItemResponse.builder()
                    .skuCode(i.getSkuCode())
                    .productName(i.getProductName())
                    .quantity(i.getQuantity())
                    .price(i.getPrice())
                    .build())
                .collect(Collectors.toList());

        return OrderResponse.builder()
            .id(order.getId())
            .orderNumber(order.getOrderNumber())
            .customerId(order.getCustomerId())
            .status(order.getStatus())
            .totalAmount(order.getTotalAmount())
            .items(itemResponses)
            .createdAt(order.getCreatedAt())
            .build();
    }

    @KafkaListener(
            topics = "payment-completed",
            groupId = "order-group",
            containerFactory = "kafkaListenerContainerFactory"
    )
    @Transactional
    public void handlePaymentCompleted(PaymentCompletedEvent event) {

        log.info("Received PaymentCompletedEvent for order: {}",
                event.getOrderNumber());

        Order order = orderRepository.findByOrderNumber(
                event.getOrderNumber()
        ).orElseThrow(() ->
                new RuntimeException("Order not found"));

        order.setStatus(OrderStatus.CONFIRMED);

        orderRepository.save(order);

        log.info("Order CONFIRMED for order: {}",
                event.getOrderNumber());
    }

    @KafkaListener(
            topics = "payment-failed",
            groupId = "order-group",
            containerFactory = "paymentFailedKafkaListenerContainerFactory"
    )
    @Transactional
    public void handlePaymentFailed(PaymentFailedEvent event) {

        log.info("Received PaymentFailedEvent for order: {}",
                event.getOrderNumber());

        Order order = orderRepository.findByOrderNumber(
                event.getOrderNumber()
        ).orElseThrow(() ->
                new RuntimeException("Order not found"));

        order.setStatus(OrderStatus.CANCELLED);

        orderRepository.save(order);

        log.info("Order CANCELLED for order: {}",
                event.getOrderNumber());
    }


}
