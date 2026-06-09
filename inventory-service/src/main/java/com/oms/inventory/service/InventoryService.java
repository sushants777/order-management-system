package com.oms.inventory.service;

import com.oms.inventory.dto.InventoryRequest;
import com.oms.inventory.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryService {

    private final InventoryRepository inventoryRepository;

    /**
     * Atomically checks AND deducts stock for all items.
     * Returns false if any item is unavailable (entire operation is rolled back).
     */
    @Transactional
    public boolean checkAndReserve(List<InventoryRequest> requests) {
        for (InventoryRequest req : requests) {
            int updated = inventoryRepository.deductStock(req.getSkuCode(), req.getQuantity());
            if (updated == 0) {
                log.warn("Insufficient stock for SKU: {} requested: {}", req.getSkuCode(), req.getQuantity());
                throw new RuntimeException("Insufficient stock for: " + req.getSkuCode());
            }
        }
        log.info("Stock reserved for {} items", requests.size());
        return true;
    }
}
