package com.charlles.file_to_json.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record UserOrdersResponseDTO(
        @JsonProperty("user_id")
        Long userId,
        String name,
        List<OrderDTO> orders
) {}