
package com.hm.inventory;

import com.hm.inventory.model.Inventory;
import com.hm.inventory.repository.InventoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class InventoryServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(InventoryServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner initializeInventory(InventoryRepository repository) {
        return args -> {
            if (!repository.existsById(101L)) {
                Inventory inventory = new Inventory(
                    101L,
                    "Cotton T-Shirt",
                    50,
                    5,
                    "AVAILABLE"
                );

                repository.save(inventory);
                System.out.println("Initial inventory created successfully.");
            }
        };
    }
}
