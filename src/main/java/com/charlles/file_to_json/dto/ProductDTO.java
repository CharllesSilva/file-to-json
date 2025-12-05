package com.charlles.file_to_json.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

public record ProductDTO(
        @JsonProperty("product_id")
        Long productId,
        BigDecimal value
) {}
