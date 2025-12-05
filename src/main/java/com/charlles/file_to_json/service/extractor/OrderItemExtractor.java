package com.charlles.file_to_json.service.extractor;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface OrderItemExtractor<T> {
    Long getProductId(T item);
    BigDecimal getAmount(T item);
    LocalDate getDate(T item);
}
