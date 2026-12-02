package com.example.inventory.web;

import com.example.inventory.repository.StockRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/stock")
public class StockController {

    private final StockRepository stockRepository;

    public StockController(StockRepository stockRepository) {
        this.stockRepository = stockRepository;
    }

    public record StockView(String productId, int available) {
    }

    @GetMapping
    public List<StockView> all() {
        return stockRepository.findAll().stream()
                .map(s -> new StockView(s.getProductId(), s.getAvailable()))
                .toList();
    }
}
