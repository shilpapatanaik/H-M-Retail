
package com.hm.inventory.controller;

import com.hm.inventory.model.Inventory;
import com.hm.inventory.repository.InventoryRepository;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/inventory")
public class InventoryController {

    private final InventoryRepository inventoryRepository;

    public InventoryController(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    @GetMapping
    public List<Inventory> getInventory() {
        return inventoryRepository.findAll();
    }

    @GetMapping("/{productId}")
    public ResponseEntity<Inventory> getInventoryByProductId(
            @PathVariable Long productId) {

        return inventoryRepository.findById(productId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public Inventory createInventory(
            @Valid @RequestBody Inventory inventory) {

        return inventoryRepository.save(inventory);
    }

    @PutMapping("/{productId}")
    public ResponseEntity<Inventory> updateInventory(
            @PathVariable Long productId,
            @Valid @RequestBody Inventory updatedInventory) {

        return inventoryRepository.findById(productId)
                .map(inventory -> {
                    inventory.setProductName(updatedInventory.getProductName());
                    inventory.setAvailableQuantity(updatedInventory.getAvailableQuantity());
                    inventory.setReservedQuantity(updatedInventory.getReservedQuantity());
                    inventory.setStatus(updatedInventory.getStatus());

                    return ResponseEntity.ok(
                            inventoryRepository.save(inventory));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{productId}/reserve")
    @Transactional
    public ResponseEntity<?> reserveStock(
            @PathVariable Long productId,
            @RequestParam Integer quantity) {

        if (quantity == null || quantity < 1) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Quantity must be at least 1"));
        }

        Inventory inventory = inventoryRepository.findById(productId)
                .orElse(null);

        if (inventory == null) {
            return ResponseEntity.notFound().build();
        }

        if (inventory.getAvailableQuantity() < quantity) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "Insufficient inventory"));
        }

        inventory.setAvailableQuantity(
                inventory.getAvailableQuantity() - quantity);

        inventory.setReservedQuantity(
                inventory.getReservedQuantity() + quantity);

        inventory.setStatus(
                inventory.getAvailableQuantity() <= 10
                        ? "LOW_STOCK" : "AVAILABLE");

        return ResponseEntity.ok(inventoryRepository.save(inventory));
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<Void> deleteInventory(
            @PathVariable Long productId) {

        if (!inventoryRepository.existsById(productId)) {
            return ResponseEntity.notFound().build();
        }

        inventoryRepository.deleteById(productId);
        return ResponseEntity.noContent().build();
    }
}
