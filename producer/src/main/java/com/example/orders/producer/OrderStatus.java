package com.example.orders.producer;

/** Order lifecycle: NEW -> PROCESSING -> COMPLETED. Ordinal order defines the legal progression. */
public enum OrderStatus {
    NEW, PROCESSING, COMPLETED
}
