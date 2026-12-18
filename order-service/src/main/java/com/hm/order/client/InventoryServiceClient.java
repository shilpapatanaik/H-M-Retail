
package com.hm.order.client;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class InventoryServiceClient {

    private final RestClient inventoryRestClient;

    public InventoryServiceClient(
            @Value("${inventory.service.url}") String inventoryServiceUrl) {

        this.inventoryRestClient = RestClient.builder()
                .baseUrl(inventoryServiceUrl)
                .build();
    }

    public void synchronizeStock(
            Long productId,
            List<ProductSizeResponse> productSizes) {

        Map<String, Integer> stockBySize = new LinkedHashMap<>();

        for (ProductSizeResponse productSize : productSizes) {
            stockBySize.put(
                    productSize.getSize(),
                    productSize.getStock());
        }

        inventoryRestClient.put()
                .uri("/inventory/sizes/{productId}/update", productId)
                .body(stockBySize)
                .retrieve()
                .toBodilessEntity();
    }
}
