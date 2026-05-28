package com.nithin.ecommerce;

import com.nithin.ecommerce.dto.OrderResponse;
import com.nithin.ecommerce.dto.PlaceOrderRequest;
import com.nithin.ecommerce.kafka.OrderEventProducer;
import com.nithin.ecommerce.model.Order;
import com.nithin.ecommerce.model.OrderStatus;
import com.nithin.ecommerce.repository.OrderRepository;
import com.nithin.ecommerce.service.OrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private OrderRepository orderRepository;
    @Mock private OrderEventProducer eventProducer;
    @InjectMocks private OrderService orderService;

    private PlaceOrderRequest buildRequest() {
        PlaceOrderRequest req = new PlaceOrderRequest();
        req.setCustomerId("CUST001");
        req.setCustomerEmail("nithin@example.com");
        req.setShippingAddress("123 Main St, Hyderabad");

        PlaceOrderRequest.OrderItemRequest item = new PlaceOrderRequest.OrderItemRequest();
        item.setProductId("PROD001");
        item.setProductName("Laptop");
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("45000.00"));
        req.setItems(List.of(item));
        return req;
    }

    private Order buildSavedOrder() {
        Order order = Order.builder()
                .customerId("CUST001")
                .customerEmail("nithin@example.com")
                .shippingAddress("123 Main St, Hyderabad")
                .status(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("45000.00"))
                .items(new ArrayList<>())
                .build();
        order.setId(1L);
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        return order;
    }

    @Test
    void shouldPlaceOrderSuccessfully() {
        when(orderRepository.save(any(Order.class))).thenReturn(buildSavedOrder());
        doNothing().when(eventProducer).publishOrderPlaced(any());

        OrderResponse response = orderService.placeOrder(buildRequest());

        assertThat(response.getCustomerId()).isEqualTo("CUST001");
        assertThat(response.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(response.getTotalAmount()).isEqualByComparingTo("45000.00");
        verify(eventProducer, times(1)).publishOrderPlaced(any());
    }

    @Test
    void shouldGetOrderById() {
        Order order = buildSavedOrder();
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        OrderResponse response = orderService.getOrder(1L);
        assertThat(response.getOrderId()).isEqualTo(1L);
        assertThat(response.getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void shouldThrowWhenOrderNotFound() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> orderService.getOrder(99L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("99");
    }

    @Test
    void shouldConfirmPendingOrder() {
        Order order = buildSavedOrder();
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any())).thenReturn(order);
        doNothing().when(eventProducer).publishOrderConfirmed(any());

        OrderResponse response = orderService.confirmOrder(1L);
        verify(eventProducer, times(1)).publishOrderConfirmed(any());
    }

    @Test
    void shouldNotConfirmAlreadyShippedOrder() {
        Order order = buildSavedOrder();
        order.setStatus(OrderStatus.SHIPPED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.confirmOrder(1L))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldCancelPendingOrder() {
        Order order = buildSavedOrder();
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any())).thenReturn(order);

        OrderResponse response = orderService.cancelOrder(1L);
        verify(orderRepository, times(1)).save(any());
    }

    @Test
    void shouldNotCancelShippedOrder() {
        Order order = buildSavedOrder();
        order.setStatus(OrderStatus.SHIPPED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.cancelOrder(1L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("shipped");
    }
}
