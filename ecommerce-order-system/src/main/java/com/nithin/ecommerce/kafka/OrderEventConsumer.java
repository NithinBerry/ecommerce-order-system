package com.nithin.ecommerce.kafka;

import com.nithin.ecommerce.dto.OrderEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Simulates downstream services consuming order events.
 * In a real microservices setup, these would be separate services
 * (Inventory Service, Notification Service, Shipping Service).
 */
@Component
@Slf4j
public class OrderEventConsumer {

    @KafkaListener(topics = "${app.kafka.topic.order-placed}", groupId = "order-group")
    public void handleOrderPlaced(OrderEvent event) {
        log.info("[ORDER PLACED] Order #{} for customer {} | Amount: ₹{} | Time: {}",
                event.getOrderId(), event.getCustomerId(),
                event.getTotalAmount(), event.getEventTime());
        // Simulate: Inventory service would reserve stock here
        // Simulate: Notification service would send confirmation email
    }

    @KafkaListener(topics = "${app.kafka.topic.order-confirmed}", groupId = "order-group")
    public void handleOrderConfirmed(OrderEvent event) {
        log.info("[ORDER CONFIRMED] Order #{} confirmed | Customer: {} | {}",
                event.getOrderId(), event.getCustomerEmail(), event.getMessage());
        // Simulate: Payment service would process payment here
        // Simulate: Warehouse service would begin picking items
    }

    @KafkaListener(topics = "${app.kafka.topic.order-shipped}", groupId = "order-group")
    public void handleOrderShipped(OrderEvent event) {
        log.info("[ORDER SHIPPED] Order #{} shipped | Customer: {} | {}",
                event.getOrderId(), event.getCustomerEmail(), event.getMessage());
        // Simulate: Notification service would send shipping update
        // Simulate: Tracking service would generate tracking ID
    }
}
