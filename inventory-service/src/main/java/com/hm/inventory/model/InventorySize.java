package com.hm.inventory.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

@Entity
@Table(
    name = "inventory_size",
    uniqueConstraints = {
        @UniqueConstraint(
            columnNames = {"product_id", "size"}
        )
    }
)
public class InventorySize {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Positive
    @Column(name = "product_id", nullable = false)
    private Long productId;

    @NotBlank
    @Column(nullable = false)
    private String size;

    @Min(0)
    @Column(nullable = false)
    private Integer availableQuantity;

    @Min(0)
    @Column(nullable = false)
    private Integer reservedQuantity = 0;

    public InventorySize() {
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public Integer getAvailableQuantity() {
        return availableQuantity;
    }

    public void setAvailableQuantity(Integer availableQuantity) {
        this.availableQuantity = availableQuantity;
    }

    public Integer getReservedQuantity() {
        return reservedQuantity;
    }

    public void setReservedQuantity(Integer reservedQuantity) {
        this.reservedQuantity = reservedQuantity;
    }
}