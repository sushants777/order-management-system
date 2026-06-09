package com.oms.order.client;

import com.oms.order.dto.OrderDtos.InventoryRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.util.List;

@FeignClient(name = "inventory-service", url = "${inventory.service.url:}")
public interface InventoryClient {

    /**
     * Check and reserve inventory for a list of items.
     * Returns true if all items are available and successfully reserved.
     */
    @PostMapping("/api/inventory/check")
    Boolean checkInventory(@RequestBody List<InventoryRequest> items);
}
