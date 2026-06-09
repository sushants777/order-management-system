package com.oms.inventory.service;

import com.oms.inventory.dto.InventoryRequest;
import com.oms.inventory.event.OrderPlacedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryConsumer {

    private final InventoryService inventoryService;

    @KafkaListener(
            topics = "order-placed",
            groupId = "inventory-group",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(OrderPlacedEvent event) {

        log.info("🔥 Received Order Event: {}", event.getOrderNumber());

        try {
            // ✅ Convert Event → InventoryRequest
            List<InventoryRequest> requests = event.getItems()
                    .stream()
                    .map(item -> {
                        InventoryRequest req = new InventoryRequest();
                        req.setSkuCode(item.getSkuCode());
                        req.setQuantity(item.getQuantity());
                        return req;
                    })
                    .collect(Collectors.toList());

            //  Call your existing logic
            inventoryService.checkAndReserve(requests);

            log.info(" Inventory reserved for order: {}", event.getOrderNumber());

        } catch (Exception e) {
            log.error(" Inventory failed for order: {}", event.getOrderNumber(), e);

            // 🔥 IMPORTANT (Production)
            // You should publish a failure event back to Order Service
        }
    }
}
