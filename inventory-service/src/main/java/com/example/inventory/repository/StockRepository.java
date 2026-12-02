package com.example.inventory.repository;

import com.example.inventory.domain.Stock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface StockRepository extends JpaRepository<Stock, String> {

    /** Satırı kilitler: iki sipariş aynı anda aynı ürünün stoğunu düşmeye çalışırsa sırayla işlenir. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Stock> findByProductId(String productId);
}
