
package com.hm.order.controller;

import com.hm.order.client.ProductResponse;
import com.hm.order.client.ProductServiceClient;
import com.hm.order.client.ProductSizeResponse;
import com.hm.order.client.InventoryServiceClient;
import com.hm.order.model.Order;
import com.hm.order.repository.OrderRepository;

import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/orders")
@CrossOrigin(origins = "http://localhost:5173")
public class OrderController {

    private static final Logger log =
            LoggerFactory.getLogger(OrderController.class);

    private final OrderRepository orderRepository;
    private final ProductServiceClient productServiceClient;
    private final InventoryServiceClient inventoryServiceClient;

    public OrderController(
            OrderRepository orderRepository,
            ProductServiceClient productServiceClient,
            InventoryServiceClient inventoryServiceClient) {

        this.orderRepository = orderRepository;
        this.productServiceClient = productServiceClient;
        this.inventoryServiceClient = inventoryServiceClient;
    }

    @GetMapping
    public List<Order> getOrders() {
        return orderRepository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Order> getOrderById(@PathVariable Long id) {
        return orderRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public Order createOrder(@Valid @RequestBody Order order) {

        ProductResponse product = fetchProduct(order.getProductId());

        order.setPrice(product.getPrice());
        order.setTotalAmount(
                product.getPrice() * order.getQuantity());

        if (order.getStatus() == null || order.getStatus().isBlank()) {
            order.setStatus("CREATED");
        }

        reserveStock(order);

        Order savedOrder = orderRepository.save(order);

        synchronizeInventory(order.getProductId());

        return savedOrder;
    }

    private void synchronizeInventory(Long productId) {
        try {
            List<ProductSizeResponse> latestSizes =
                    productServiceClient.getProductSizes(productId);

            inventoryServiceClient.synchronizeStock(
                    productId, latestSizes);

            log.info("Inventory synchronized for product {}", productId);

        } catch (RestClientException ex) {
            log.error(
                    "Order saved, but inventory synchronization failed for product {}",
                    productId, ex);
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Order> updateOrder(
            @PathVariable Long id,
            @Valid @RequestBody Order updatedOrder) {

        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found: " + id));

        ProductResponse product = fetchProduct(updatedOrder.getProductId());

        order.setCustomerName(updatedOrder.getCustomerName());
        order.setProductId(updatedOrder.getProductId());
        order.setSize(updatedOrder.getSize());
        order.setQuantity(updatedOrder.getQuantity());
        order.setPrice(product.getPrice());
        order.setTotalAmount(
                product.getPrice() * updatedOrder.getQuantity());
        order.setStatus(updatedOrder.getStatus());
        order.setOrderDate(updatedOrder.getOrderDate());

        return ResponseEntity.ok(orderRepository.save(order));
    }

    private void reserveStock(Order order) {
        try {
            productServiceClient.deductStock(
                    order.getProductId(),
                    order.getSize(),
                    order.getQuantity());

        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 409) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Insufficient stock for product "
                                + order.getProductId()
                                + ", size " + order.getSize());
            }

            if (ex.getStatusCode().value() == 404) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product size was not found");
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to reserve product stock");

        } catch (RestClientException ex) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Product Service is unavailable");
        }
    }

    private ProductResponse fetchProduct(Long productId) {
        try {
            ProductResponse product =
                    productServiceClient.getProductById(productId);

            if (product == null || product.getPrice() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Product Service returned invalid product details");
            }

            return product;

        } catch (org.springframework.web.client.HttpClientErrorException.NotFound ex) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Product not found: " + productId);

        } catch (RestClientException ex) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Product Service is unavailable");
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteOrder(@PathVariable Long id) {
        if (!orderRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        orderRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
