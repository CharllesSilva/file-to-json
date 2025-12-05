package com.charlles.file_to_json.dto;

import com.charlles.file_to_json.entity.OrderEntity;

import java.math.BigDecimal;
import java.time.LocalDate;

public record NormalizedOrderDTO(
        Long userId,
        String userName,
        Long orderId,
        Long productId,
        BigDecimal amount,
        LocalDate date
) {
    public OrderEntity toEntity() {
        return new OrderEntity(userId, userName, orderId, productId, amount, date);
    }
}