
package com.hm.inventory.controller;

import com.hm.inventory.model.InventorySize;
import com.hm.inventory.repository.InventorySizeRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/inventory/sizes")
public class InventorySizeController {

    private final InventorySizeRepository repository;

    public InventorySizeController(InventorySizeRepository repository) {
        this.repository = repository;
    }

    // Get all sizes for a product
    @GetMapping("/{productId}")
    public List<InventorySize> getSizes(@PathVariable Long productId) {
        return repository.findByProductIdOrderByIdAsc(productId);
    }

    // Initialize stock for a new product
    @PostMapping("/{productId}/initialize")
    @Transactional
    public ResponseEntity<List<InventorySize>> initializeStock(
            @PathVariable Long productId,
            @RequestBody Map<String, Integer> stockBySize) {

        if (stockBySize == null || stockBySize.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Stock details cannot be empty");
        }

        if (!repository.findByProductIdOrderByIdAsc(productId).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Stock is already initialized for this product");
        }

        List<InventorySize> records = new ArrayList<>();

        for (Map.Entry<String, Integer> entry : stockBySize.entrySet()) {
            String size = entry.getKey();
            Integer quantity = entry.getValue();

            if (size == null || size.isBlank()
                    || quantity == null || quantity < 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid size or stock quantity");
            }

            InventorySize inventory = new InventorySize();
            inventory.setProductId(productId);
            inventory.setSize(size);
            inventory.setAvailableQuantity(quantity);
            inventory.setReservedQuantity(0);

            records.add(inventory);
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(repository.saveAll(records));
    }

    // Update existing product sizes and stock
    @PutMapping("/{productId}/update")
    @Transactional
    public ResponseEntity<List<InventorySize>> updateStock(
            @PathVariable Long productId,
            @RequestBody Map<String, Integer> stockBySize) {

        if (stockBySize == null || stockBySize.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Stock details cannot be empty");
        }

        for (Map.Entry<String, Integer> entry : stockBySize.entrySet()) {
            if (entry.getKey() == null || entry.getKey().isBlank()
                    || entry.getValue() == null || entry.getValue() < 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid size or stock quantity");
            }
        }

        List<InventorySize> existingRecords =
                repository.findByProductIdOrderByIdAsc(productId);

        if (existingRecords.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Product inventory not found");
        }

        // Do not change stock while any quantity is reserved
        for (InventorySize existing : existingRecords) {
            if (existing.getReservedQuantity() != 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Cannot update inventory while stock is reserved");
            }
        }

        // Remove old size records that are not in the new size list
        for (InventorySize existing : existingRecords) {
            if (!stockBySize.containsKey(existing.getSize())) {
                repository.delete(existing);
            }
        }

        List<InventorySize> updatedRecords = new ArrayList<>();

        // Update existing sizes or create new size records
        for (Map.Entry<String, Integer> entry : stockBySize.entrySet()) {
            InventorySize inventory = repository
                    .findByProductIdAndSize(productId, entry.getKey())
                    .orElseGet(() -> {
                        InventorySize newInventory = new InventorySize();
                        newInventory.setProductId(productId);
                        newInventory.setSize(entry.getKey());
                        newInventory.setReservedQuantity(0);
                        return newInventory;
                    });

            inventory.setAvailableQuantity(entry.getValue());
            updatedRecords.add(repository.save(inventory));
        }

        return ResponseEntity.ok(updatedRecords);
    }

    // Reserve stock
    @PostMapping("/{productId}/{size}/reserve")
    @Transactional
    public ResponseEntity<InventorySize> reserve(
            @PathVariable Long productId,
            @PathVariable String size,
            @RequestParam Integer quantity) {

        if (quantity == null || quantity < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quantity must be at least 1");
        }

        InventorySize inventory = repository
                .findByProductIdAndSize(productId, size)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product size not found"));

        if (inventory.getAvailableQuantity() < quantity) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Insufficient stock for this size");
        }

        inventory.setAvailableQuantity(
                inventory.getAvailableQuantity() - quantity);

        inventory.setReservedQuantity(
                inventory.getReservedQuantity() + quantity);

        return ResponseEntity.ok(repository.save(inventory));
    }

    // Release reserved stock
    @PostMapping("/{productId}/{size}/release")
    @Transactional
    public ResponseEntity<InventorySize> release(
            @PathVariable Long productId,
            @PathVariable String size,
            @RequestParam Integer quantity) {

        if (quantity == null || quantity < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quantity must be at least 1");
        }

        InventorySize inventory = repository
                .findByProductIdAndSize(productId, size)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product size not found"));

        if (inventory.getReservedQuantity() < quantity) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot release more than reserved quantity");
        }

        inventory.setReservedQuantity(
                inventory.getReservedQuantity() - quantity);

        inventory.setAvailableQuantity(
                inventory.getAvailableQuantity() + quantity);

        return ResponseEntity.ok(repository.save(inventory));
    }
}
