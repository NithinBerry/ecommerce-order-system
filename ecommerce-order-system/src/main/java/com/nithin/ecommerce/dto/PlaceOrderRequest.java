package com.nithin.ecommerce.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.List;

@Data
public class PlaceOrderRequest {

    @NotBlank(message = "Customer ID is required")
    private String customerId;

    @Email(message = "Valid email is required")
    @NotBlank
    private String customerEmail;

    @NotBlank(message = "Shipping address is required")
    private String shippingAddress;

    @NotEmpty(message = "Order must have at least one item")
    @Valid
    private List<OrderItemRequest> items;

    @Data
    public static class OrderItemRequest {
        @NotBlank private String productId;
        @NotBlank private String productName;
        @Min(1) private Integer quantity;
        @DecimalMin("0.01") private java.math.BigDecimal unitPrice;
    }
}
