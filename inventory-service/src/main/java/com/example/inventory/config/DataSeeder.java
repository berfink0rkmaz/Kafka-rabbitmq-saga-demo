package com.example.inventory.config;

import com.example.inventory.domain.Stock;
import com.example.inventory.repository.StockRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedStock(StockRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                repository.save(new Stock("P-100", 100));
                repository.save(new Stock("P-200", 50));
            }
        };
    }
}
