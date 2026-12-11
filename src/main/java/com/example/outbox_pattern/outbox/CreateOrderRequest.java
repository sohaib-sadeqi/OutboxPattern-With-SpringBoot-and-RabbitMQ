package com.example.outbox_pattern.outbox;

import java.math.BigDecimal;

public record CreateOrderRequest(
    String customerId,
    String customerEmail,
    String productId,
    String productName,
    BigDecimal price
) {}
