package com.nithin.ecommerce.service;

import com.nithin.ecommerce.dto.OrderEvent;
import com.nithin.ecommerce.dto.OrderResponse;
import com.nithin.ecommerce.dto.PlaceOrderRequest;
import com.nithin.ecommerce.kafka.OrderEventProducer;
import com.nithin.ecommerce.model.Order;
import com.nithin.ecommerce.model.OrderItem;
import com.nithin.ecommerce.model.OrderStatus;
import com.nithin.ecommerce.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderEventProducer eventProducer;

    /**
     * Place a new order.
     * Saves to DB, publishes Kafka event asynchronously.
     */
    @Transactional
    public OrderResponse placeOrder(PlaceOrderRequest request) {
        // Build order items
        List<OrderItem> items = request.getItems().stream().map(i -> {
            BigDecimal subtotal = i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity()));
            return OrderItem.builder()
                    .productId(i.getProductId())
                    .productName(i.getProductName())
                    .quantity(i.getQuantity())
                    .unitPrice(i.getUnitPrice())
                    .subtotal(subtotal)
                    .build();
        }).collect(Collectors.toList());

        // Calculate total
        BigDecimal total = items.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Build and save order
        Order order = Order.builder()
                .customerId(request.getCustomerId())
                .customerEmail(request.getCustomerEmail())
                .shippingAddress(request.getShippingAddress())
                .status(OrderStatus.PENDING)
                .totalAmount(total)
                .build();

        // Link items to order
        items.forEach(item -> item.setOrder(order));
        order.setItems(items);

        Order saved = orderRepository.save(order);
        log.info("Order #{} placed for customer {}", saved.getId(), saved.getCustomerId());

        // Publish Kafka event (async — non-blocking)
        eventProducer.publishOrderPlaced(buildEvent(saved, "Order placed successfully"));

        return toResponse(saved);
    }

    /**
     * Get order by ID — cached in Redis.
     */
    @Cacheable(value = "orders", key = "#orderId")
    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long orderId) {
        log.info("Cache miss — fetching order #{} from DB", orderId);
        Order order = findOrderById(orderId);
        return toResponse(order);
    }

    /**
     * Get all orders for a customer.
     */
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByCustomer(String customerId) {
        return orderRepository.findByCustomerId(customerId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    /**
     * Confirm an order (PENDING → CONFIRMED).
     */
    @CacheEvict(value = "orders", key = "#orderId")
    @Transactional
    public OrderResponse confirmOrder(Long orderId) {
        Order order = findOrderById(orderId);
        validateTransition(order, OrderStatus.PENDING, OrderStatus.CONFIRMED);
        order.setStatus(OrderStatus.CONFIRMED);
        Order saved = orderRepository.save(order);
        eventProducer.publishOrderConfirmed(buildEvent(saved, "Order confirmed and being processed"));
        log.info("Order #{} confirmed", orderId);
        return toResponse(saved);
    }

    /**
     * Ship an order (CONFIRMED → SHIPPED).
     */
    @CacheEvict(value = "orders", key = "#orderId")
    @Transactional
    public OrderResponse shipOrder(Long orderId) {
        Order order = findOrderById(orderId);
        validateTransition(order, OrderStatus.CONFIRMED, OrderStatus.SHIPPED);
        order.setStatus(OrderStatus.SHIPPED);
        Order saved = orderRepository.save(order);
        eventProducer.publishOrderShipped(buildEvent(saved, "Order has been shipped"));
        log.info("Order #{} shipped", orderId);
        return toResponse(saved);
    }

    /**
     * Cancel an order (only if PENDING or CONFIRMED).
     */
    @CacheEvict(value = "orders", key = "#orderId")
    @Transactional
    public OrderResponse cancelOrder(Long orderId) {
        Order order = findOrderById(orderId);
        if (order.getStatus() == OrderStatus.SHIPPED || order.getStatus() == OrderStatus.DELIVERED) {
            throw new IllegalStateException("Cannot cancel an order that has already been shipped or delivered.");
        }
        order.setStatus(OrderStatus.CANCELLED);
        Order saved = orderRepository.save(order);
        log.info("Order #{} cancelled", orderId);
        return toResponse(saved);
    }

    // ---- Private helpers ----

    private Order findOrderById(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: #" + orderId));
    }

    private void validateTransition(Order order, OrderStatus expected, OrderStatus next) {
        if (order.getStatus() != expected) {
            throw new IllegalStateException(
                    "Order #" + order.getId() + " must be " + expected + " to move to " + next +
                    ". Current status: " + order.getStatus());
        }
    }

    private OrderEvent buildEvent(Order order, String message) {
        return OrderEvent.builder()
                .orderId(order.getId())
                .customerId(order.getCustomerId())
                .customerEmail(order.getCustomerEmail())
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .eventTime(LocalDateTime.now())
                .message(message)
                .build();
    }

    private OrderResponse toResponse(Order order) {
        List<OrderResponse.OrderItemResponse> itemResponses = order.getItems().stream()
                .map(i -> OrderResponse.OrderItemResponse.builder()
                        .productId(i.getProductId())
                        .productName(i.getProductName())
                        .quantity(i.getQuantity())
                        .unitPrice(i.getUnitPrice())
                        .subtotal(i.getSubtotal())
                        .build())
                .collect(Collectors.toList());

        return OrderResponse.builder()
                .orderId(order.getId())
                .customerId(order.getCustomerId())
                .customerEmail(order.getCustomerEmail())
                .status(order.getStatus())
                .items(itemResponses)
                .totalAmount(order.getTotalAmount())
                .shippingAddress(order.getShippingAddress())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }
}
