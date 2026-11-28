package com.example.orders.consumer;

/** Order lifecycle: NEW -> PROCESSING -> COMPLETED. Ordinal order defines the legal progression. */
public enum OrderStatus {
    NEW, PROCESSING, COMPLETED
}
