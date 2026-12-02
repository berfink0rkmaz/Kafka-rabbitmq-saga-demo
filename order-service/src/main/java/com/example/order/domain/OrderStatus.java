package com.example.order.domain;

public enum OrderStatus {
    PENDING,    // saga sürüyor
    CONFIRMED,  // stok ayrıldı + ödeme alındı
    CANCELLED   // stok yok veya ödeme başarısız
}
