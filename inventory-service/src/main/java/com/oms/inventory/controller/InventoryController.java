package com.oms.inventory.controller;

import com.oms.inventory.dto.InventoryRequest;
import com.oms.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    /**
     * Called by Order Service via Feign.
     * Checks stock and atomically deducts it if all items are available.
     */
    @PostMapping("/check")
    public ResponseEntity<Boolean> checkInventory(@RequestBody List<InventoryRequest> requests) {
        boolean result = inventoryService.checkAndReserve(requests);
        return ResponseEntity.ok(result);
    }
}
