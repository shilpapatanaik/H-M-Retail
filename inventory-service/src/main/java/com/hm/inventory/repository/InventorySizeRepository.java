package com.hm.inventory.repository;

import com.hm.inventory.model.InventorySize;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface InventorySizeRepository
        extends JpaRepository<InventorySize, Long> {

    List<InventorySize> findByProductIdOrderByIdAsc(Long productId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<InventorySize> findByProductIdAndSize(
            Long productId, String size);

}