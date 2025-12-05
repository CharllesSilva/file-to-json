package com.charlles.file_to_json.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record OrderDTO(
        @JsonProperty("order_id")
        Long orderId,

        @JsonFormat(shape = JsonFormat.Shape.NUMBER)
        BigDecimal total,

        LocalDate date,
        List<ProductDTO> products
) {}
