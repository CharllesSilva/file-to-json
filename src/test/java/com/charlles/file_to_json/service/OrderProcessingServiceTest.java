package com.charlles.file_to_json.service;

import com.charlles.file_to_json.dto.NormalizedOrderDTO;
import com.charlles.file_to_json.dto.OrderDTO;
import com.charlles.file_to_json.dto.UserOrdersResponseDTO;
import com.charlles.file_to_json.entity.OrderEntity;
import com.charlles.file_to_json.exception.OrderNotFoundException;
import com.charlles.file_to_json.exception.ParsingException;
import com.charlles.file_to_json.parser.FixedWidthParser;
import com.charlles.file_to_json.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderProcessingServiceTest {

    @Mock
    private FixedWidthParser parser;

    @Mock
    private OrderRepository repository;

    @Mock
    private MultipartFile file;

    @InjectMocks
    private OrderProcessingService service;

    private List<NormalizedOrderDTO> normalizedOrders;
    private List<OrderEntity> orderEntities;

    @BeforeEach
    void setUp() {
        normalizedOrders = List.of(
                new NormalizedOrderDTO(
                        100L, "João Silva", 500L, 1L,
                        new BigDecimal("10.50"), LocalDate.of(2024, 1, 15)
                ),
                new NormalizedOrderDTO(
                        100L, "João Silva", 500L, 2L,
                        new BigDecimal("25.00"), LocalDate.of(2024, 1, 15)
                ),
                new NormalizedOrderDTO(
                        101L, "Maria Santos", 501L, 3L,
                        new BigDecimal("15.75"), LocalDate.of(2024, 1, 20)
                )
        );

        orderEntities = List.of(
                new OrderEntity(
                        100L, "João Silva", 500L, 1L,
                        new BigDecimal("10.50"), LocalDate.of(2024, 1, 15)
                ),
                new OrderEntity(
                        100L, "João Silva", 500L, 2L,
                        new BigDecimal("25.00"), LocalDate.of(2024, 1, 15)
                )
        );
    }


    @Test
    void testProcess_Success() {
        when(parser.parse(file)).thenReturn(normalizedOrders);
        when(repository.saveAll(any())).thenReturn(List.of());

        List<UserOrdersResponseDTO> result = service.process(file);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).userId()).isEqualTo(100L);
        assertThat(result.get(0).name()).isEqualTo("João Silva");
        assertThat(result.get(0).orders()).hasSize(1);
        assertThat(result.get(1).userId()).isEqualTo(101L);

        verify(parser, times(1)).parse(file);
        verify(repository, times(1)).saveAll(any());
    }

    @Test
    void testProcess_EmptyFile_ThrowsParsingException() {
        when(parser.parse(file)).thenReturn(List.of());

        assertThatThrownBy(() -> service.process(file))
                .isInstanceOf(ParsingException.class)
                .hasMessage("File contains no valid data");

        verify(parser, times(1)).parse(file);
        verify(repository, never()).saveAll(any());
    }

    @Test
    void testProcess_GroupsByUserCorrectly() {
        when(parser.parse(file)).thenReturn(normalizedOrders);
        when(repository.saveAll(any())).thenReturn(List.of());

        List<UserOrdersResponseDTO> result = service.process(file);

        UserOrdersResponseDTO user1 = result.stream()
                .filter(u -> u.userId().equals(100L))
                .findFirst()
                .orElseThrow();

        assertThat(user1.orders()).hasSize(1);
        assertThat(user1.orders().get(0).products()).hasSize(2);
    }

    @Test
    void testProcess_CalculatesTotalCorrectly() {
        when(parser.parse(file)).thenReturn(normalizedOrders);
        when(repository.saveAll(any())).thenReturn(List.of());

        List<UserOrdersResponseDTO> result = service.process(file);

        UserOrdersResponseDTO user1 = result.stream()
                .filter(u -> u.userId().equals(100L))
                .findFirst()
                .orElseThrow();

        BigDecimal expectedTotal = new BigDecimal("35.50");
        assertThat(user1.orders().get(0).total()).isEqualByComparingTo(expectedTotal);
    }

    @Test
    void testFindByOrderId_Success() {
        when(repository.findAllByOrderId(500L)).thenReturn(orderEntities);

        OrderDTO result = service.findByOrderId(500L);

        assertThat(result.orderId()).isEqualTo(500L);
        assertThat(result.date()).isEqualTo(LocalDate.of(2024, 1, 15));
        assertThat(result.products()).hasSize(2);
        assertThat(result.total()).isEqualByComparingTo(new BigDecimal("35.50"));

        verify(repository, times(1)).findAllByOrderId(500L);
    }

    @Test
    void testFindByOrderId_NotFound_ThrowsException() {
        when(repository.findAllByOrderId(999L)).thenReturn(List.of());

        assertThatThrownBy(() -> service.findByOrderId(999L))
                .isInstanceOf(OrderNotFoundException.class);

        verify(repository, times(1)).findAllByOrderId(999L);
    }

    @Test
    void testFindByOrderId_CalculatesTotalWithCorrectScale() {
        List<OrderEntity> entities = List.of(
                new OrderEntity(
                        100L, "João Silva", 500L, 1L,
                        new BigDecimal("10.555"), LocalDate.of(2024, 1, 15)
                ),
                new OrderEntity(
                        100L, "João Silva", 500L, 2L,
                        new BigDecimal("25.444"), LocalDate.of(2024, 1, 15)
                )
        );

        when(repository.findAllByOrderId(500L)).thenReturn(entities);

        OrderDTO result = service.findByOrderId(500L);

        assertThat(result.total().scale()).isEqualTo(2);
        assertThat(result.products().get(0).value().scale()).isEqualTo(2);
    }


    @Test
    void testFindByDateRange_Success() {
        LocalDate startDate = LocalDate.of(2024, 1, 1);
        LocalDate endDate = LocalDate.of(2024, 1, 31);

        when(repository.findAllByDateBetween(startDate, endDate))
                .thenReturn(orderEntities);

        List<OrderDTO> result = service.findByDateRange(startDate, endDate);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).orderId()).isEqualTo(500L);
        assertThat(result.get(0).products()).hasSize(2);

        verify(repository, times(1)).findAllByDateBetween(startDate, endDate);
    }

    @Test
    void testFindByDateRange_NoResults_ReturnsEmptyList() {
        LocalDate startDate = LocalDate.of(2025, 1, 1);
        LocalDate endDate = LocalDate.of(2025, 1, 31);

        when(repository.findAllByDateBetween(startDate, endDate))
                .thenReturn(List.of());

        List<OrderDTO> result = service.findByDateRange(startDate, endDate);

        assertThat(result).isEmpty();
        verify(repository, times(1)).findAllByDateBetween(startDate, endDate);
    }


    @Test
    void testFindByDateRange_GroupsProducts() {
        List<OrderEntity> multipleProducts = List.of(
                new OrderEntity(
                        100L, "João Silva", 500L, 1L,
                        new BigDecimal("10.50"), LocalDate.of(2024, 1, 15)
                ),
                new OrderEntity(
                        100L, "João Silva", 500L, 2L,
                        new BigDecimal("25.00"), LocalDate.of(2024, 1, 15)
                ),
                new OrderEntity(
                        100L, "João Silva", 500L, 3L,
                        new BigDecimal("15.75"), LocalDate.of(2024, 1, 15)
                )
        );

        LocalDate startDate = LocalDate.of(2024, 1, 1);
        LocalDate endDate = LocalDate.of(2024, 1, 31);

        when(repository.findAllByDateBetween(startDate, endDate))
                .thenReturn(multipleProducts);

        List<OrderDTO> result = service.findByDateRange(startDate, endDate);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).products()).hasSize(3);
        assertThat(result.get(0).total())
                .isEqualByComparingTo(new BigDecimal("51.25"));
    }

    @Test
    void testFindByDateRange_NullStartDate_ThrowsException() {
        LocalDate endDate = LocalDate.of(2024, 12, 31);

        assertThatThrownBy(() -> service.findByDateRange(null, endDate))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Start date and end date must not be null");
    }

    @Test
    void testFindByDateRange_NullEndDate_ThrowsException() {
        LocalDate startDate = LocalDate.of(2024, 1, 1);

        assertThatThrownBy(() -> service.findByDateRange(startDate, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Start date and end date must not be null");
    }

    @Test
    void testFindByDateRange_BothDatesNull_ThrowsException() {
        assertThatThrownBy(() -> service.findByDateRange(null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Start date and end date must not be null");
    }

    @Test
    void testFindByDateRange_StartDateAfterEndDate_ThrowsException() {
        LocalDate startDate = LocalDate.of(2024, 12, 31);
        LocalDate endDate = LocalDate.of(2024, 1, 1);

        assertThatThrownBy(() -> service.findByDateRange(startDate, endDate))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Start date must be before or equal to end date");
    }


    @Test
    void testFindByOrderId_WithDecimalPrecision() {
        List<OrderEntity> precisionTest = List.of(
                new OrderEntity(
                        100L, "João Silva", 500L, 1L,
                        new BigDecimal("0.01"), LocalDate.of(2024, 1, 15)
                ),
                new OrderEntity(
                        100L, "João Silva", 500L, 2L,
                        new BigDecimal("0.01"), LocalDate.of(2024, 1, 15)
                )
        );

        when(repository.findAllByOrderId(500L)).thenReturn(precisionTest);

        OrderDTO result = service.findByOrderId(500L);

        assertThat(result.total()).isEqualByComparingTo(new BigDecimal("0.02"));
    }
}