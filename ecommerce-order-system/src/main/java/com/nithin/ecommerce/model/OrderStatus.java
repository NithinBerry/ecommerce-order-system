package com.nithin.ecommerce.model;

public enum OrderStatus {
    PENDING,        // Order placed, awaiting confirmation
    CONFIRMED,      // Payment confirmed, being processed
    PROCESSING,     // Being picked and packed
    SHIPPED,        // Dispatched to delivery
    DELIVERED,      // Successfully delivered
    CANCELLED       // Cancelled by user or system
}
