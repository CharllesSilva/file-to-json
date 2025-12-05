package com.charlles.file_to_json.service;


import com.charlles.file_to_json.dto.NormalizedOrderDTO;
import com.charlles.file_to_json.dto.OrderDTO;
import com.charlles.file_to_json.dto.ProductDTO;
import com.charlles.file_to_json.dto.UserOrdersResponseDTO;
import com.charlles.file_to_json.entity.OrderEntity;
import com.charlles.file_to_json.exception.OrderNotFoundException;
import com.charlles.file_to_json.exception.ParsingException;
import com.charlles.file_to_json.parser.FixedWidthParser;
import com.charlles.file_to_json.repository.OrderRepository;
import com.charlles.file_to_json.service.extractor.KeyExtractor;
import com.charlles.file_to_json.service.extractor.OrderItemExtractor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
@Transactional
public class OrderProcessingService {

    private final FixedWidthParser parser;
    private final OrderRepository repository;

    public OrderProcessingService(FixedWidthParser parser, OrderRepository repository) {
        this.parser = parser;
        this.repository = repository;
    }

    public OrderDTO findByOrderId(Long orderId) {
        List<OrderEntity> entities = repository.findAllByOrderId(orderId);

        if (entities.isEmpty()) {
            throw new OrderNotFoundException(orderId);
        }

        LocalDate date = entities.get(0).getDate();

        List<ProductDTO> products = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (OrderEntity e : entities) {
            BigDecimal amount = e.getAmount().setScale(2, RoundingMode.HALF_UP);
            products.add(new ProductDTO(e.getProductId(), amount));
            total = total.add(amount);
        }

        total = total.setScale(2, RoundingMode.HALF_UP);

        return new OrderDTO(
                orderId,
                total,
                date,
                products
        );
    }

    public List<UserOrdersResponseDTO> process(MultipartFile file) {
        List<NormalizedOrderDTO> items = parser.parse(file);

        if (items.isEmpty()) {
            throw new ParsingException("File contains no valid data");
        }

        // salva no banco
        List<OrderEntity> entities = new ArrayList<>();
        for (NormalizedOrderDTO item : items) {
            entities.add(item.toEntity());
        }
        repository.saveAll(entities);

        // agrupa por usuario usando metodo generics
        Map<Long, List<NormalizedOrderDTO>> itemsByUser = groupBy(items, NormalizedOrderDTO::userId);


        // mapeia para DTO
        List<UserOrdersResponseDTO> response = new ArrayList<>();
        for (Map.Entry<Long, List<NormalizedOrderDTO>> entry : itemsByUser.entrySet()) {
            response.add(buildUserResponse(entry.getKey(), entry.getValue()));
        }

        response.sort(Comparator.comparing(UserOrdersResponseDTO::userId));
        return response;
    }

    private <K> Map<K, List<NormalizedOrderDTO>> groupBy(
            List<NormalizedOrderDTO> items,
            KeyExtractor<NormalizedOrderDTO, K> keyExtractor) {

        return items.stream()
                .collect(Collectors.groupingBy(keyExtractor::extractKey));
}


    private UserOrdersResponseDTO buildUserResponse(Long userId, List<NormalizedOrderDTO> userItems) {
        String userName = userItems.get(0).userName();

        // agrupa por pedido usando o metodo generics
        Map<Long, List<NormalizedOrderDTO>> byUserId  = groupBy(userItems, NormalizedOrderDTO::orderId);

        // mapeia pedidos
        List<OrderDTO> orders = new ArrayList<>();
        for (Map.Entry<Long, List<NormalizedOrderDTO>> entry : byUserId.entrySet()) {
            orders.add(buildOrder(entry.getKey(), entry.getValue()));
        }

        orders.sort(Comparator.comparing(OrderDTO::orderId));

        return new UserOrdersResponseDTO(userId, userName, orders);
    }

    public List<OrderDTO> findByDateRange(LocalDate startDate, LocalDate endDate) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Start date and end date must not be null");
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date must be before or equal to end date");
        }

        List<OrderEntity> entities = repository.findAllByDateBetween(startDate, endDate);

        if (entities.isEmpty()) {
            log.warn("No orders found between {} and {}", startDate, endDate);
            return List.of();
        }

        // Agrupa por orderId
        Map<Long, List<OrderEntity>> grouped =
                entities.stream().collect(Collectors.groupingBy(OrderEntity::getOrderId));

        List<OrderDTO> result = new ArrayList<>();

        for (Map.Entry<Long, List<OrderEntity>> entry : grouped.entrySet()) {
            Long orderId = entry.getKey();
            List<OrderEntity> items = entry.getValue();

            result.add(buildOrderFromEntities(orderId, items));
        }

        result.sort(Comparator.comparing(OrderDTO::orderId));

        return result;
    }

    // metodo generico pra fazer agregacao
    private <T> OrderDTO buildOrderDTO(Long orderId, List<T> items, OrderItemExtractor<T> extractor) {

        LocalDate date = extractor.getDate(items.get(0));

        List<ProductDTO> products = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (T item : items) {
            BigDecimal amount = extractor.getAmount(item).setScale(2, RoundingMode.HALF_UP);

            products.add(new ProductDTO(
                    extractor.getProductId(item),
                    amount
            ));

            total = total.add(amount);
        }

        total = total.setScale(2, RoundingMode.HALF_UP);

        return new OrderDTO(orderId, total, date, products);
    }

    // metodo para NormalizedOrderDTO
    private OrderDTO buildOrder(Long orderId, List<NormalizedOrderDTO> items) {
        return buildOrderDTO(orderId, items, new OrderItemExtractor<NormalizedOrderDTO>() {
            public Long getProductId(NormalizedOrderDTO item) { return item.productId(); }
            public BigDecimal getAmount(NormalizedOrderDTO item) { return item.amount(); }
            public LocalDate getDate(NormalizedOrderDTO item) { return item.date(); }
        });
    }

    // metodo para OrderEntity
    private OrderDTO buildOrderFromEntities(Long orderId, List<OrderEntity> items) {
        return buildOrderDTO(orderId, items, new OrderItemExtractor<OrderEntity>() {
            public Long getProductId(OrderEntity item) { return item.getProductId(); }
            public BigDecimal getAmount(OrderEntity item) { return item.getAmount(); }
            public LocalDate getDate(OrderEntity item) { return item.getDate(); }
        });
    }

}