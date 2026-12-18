
package com.hm.order.client;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class ProductServiceClient {

    private final RestClient productServiceRestClient;

    public ProductServiceClient(RestClient productServiceRestClient) {
        this.productServiceRestClient = productServiceRestClient;
    }

    public ProductResponse getProductById(Long productId) {
        return productServiceRestClient.get()
                .uri("/products/{id}", productId)
                .retrieve()
                .body(ProductResponse.class);
    }

    public void deductStock(Long productId, String size, int quantity) {
        productServiceRestClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path("/products/{productId}/sizes/{size}/deduct")
                        .queryParam("quantity", quantity)
                        .build(productId, size))
                .retrieve()
                .toBodilessEntity();
    }

    public List<ProductSizeResponse> getProductSizes(Long productId) {
        ProductSizeResponse[] response = productServiceRestClient.get()
                .uri("/products/{productId}/sizes", productId)
                .retrieve()
                .body(ProductSizeResponse[].class);

        return response == null ? List.of() : List.of(response);
    }
}
