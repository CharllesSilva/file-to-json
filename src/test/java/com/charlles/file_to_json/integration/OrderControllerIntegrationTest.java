package com.charlles.file_to_json.integration;

import com.charlles.file_to_json.entity.OrderEntity;
import com.charlles.file_to_json.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static com.charlles.file_to_json.Helper.buildFixedWidthLineHelper;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
    }

    @Test
    void testProcessFile_Success() throws Exception {
        String fileContent =
                buildFixedWidthLineHelper(70L, "Palmer Prosacco", 753L, 3L, new BigDecimal("1836.74"), LocalDate.of(2021, 3, 8)) + "\n" +
                        buildFixedWidthLineHelper(75L, "Bobbie Batz", 798L, 2L, new BigDecimal("1578.57"), LocalDate.of(2021, 11, 16));

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "orders.txt",
                "text/plain",
                fileContent.getBytes()
        );

        mockMvc.perform(multipart("/api/orders/process").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$[0].user_id").exists())
                .andExpect(jsonPath("$[0].name").exists())
                .andExpect(jsonPath("$[0].orders").isArray());
    }

    @Test
    void testProcessFile_EmptyFile() throws Exception {
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file",
                "empty.txt",
                "text/plain",
                new byte[0]
        );

        mockMvc.perform(multipart("/api/orders/process").file(emptyFile))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testProcessFile_MissingFileParameter() throws Exception {
        mockMvc.perform(multipart("/api/orders/process"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testGetById_Successs() throws Exception {
        OrderEntity order1 = new OrderEntity(
                100L, "João Silva", 500L, 1L,
                new BigDecimal("10.50"), LocalDate.of(2024, 1, 15)
        );
        repository.saveAll(List.of(order1));

        mockMvc.perform(get("/api/orders/500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.order_id").value(500))
                .andExpect(jsonPath("$.total").exists())
                .andExpect(jsonPath("$.date").value("2024-01-15"))
                .andExpect(jsonPath("$.products", hasSize(1)))
                .andExpect(jsonPath("$.products[0].product_id").exists())
                .andExpect(jsonPath("$.products[0].value").exists());
    }

    @Test
    void testGetById_OrderNotFound() throws Exception {
        mockMvc.perform(get("/api/orders/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void testGetByDateRange_Success() throws Exception {
        OrderEntity order1 = new OrderEntity(
                100L, "João Silva", 500L, 1L,
                new BigDecimal("10.50"), LocalDate.of(2024, 1, 15)
        );
        OrderEntity order2 = new OrderEntity(
                101L, "Maria Santos", 501L, 2L,
                new BigDecimal("25.00"), LocalDate.of(2024, 1, 20)
        );
        OrderEntity order3 = new OrderEntity(
                102L, "Pedro Costa", 502L, 3L,
                new BigDecimal("15.75"), LocalDate.of(2024, 2, 10)
        );
        repository.saveAll(List.of(order1, order2, order3));

        mockMvc.perform(get("/api/orders")
                        .param("startDate", "2024-01-01")
                        .param("endDate", "2024-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].order_id").exists())
                .andExpect(jsonPath("$[0].date").value(containsString("2024-01")))
                .andExpect(jsonPath("$[1].date").value(containsString("2024-01")));
    }

    @Test
    void testGetByDateRange_NoOrdersFound() throws Exception {
        mockMvc.perform(get("/api/orders")
                        .param("startDate", "2025-01-01")
                        .param("endDate", "2025-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void testGetByDateRange_MissingStartDate() throws Exception {
        mockMvc.perform(get("/api/orders")
                        .param("endDate", "2024-01-31"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testGetByDateRange_MissingEndDate() throws Exception {
        mockMvc.perform(get("/api/orders")
                        .param("startDate", "2024-01-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testProcessFile_ValidatesOrderAggregation() throws Exception {
        String fileContent =
                buildFixedWidthLineHelper(70L, "Palmer Prosacco", 753L, 1L, new BigDecimal("500.25"), LocalDate.of(2021, 3, 8)) + "\n" +
                        buildFixedWidthLineHelper(70L, "Palmer Prosacco", 753L, 2L, new BigDecimal("300.25"), LocalDate.of(2021, 3, 8)) + "\n" +
                        buildFixedWidthLineHelper(70L, "Palmer Prosacco", 753L, 3L, new BigDecimal("200.00"), LocalDate.of(2021, 3, 8));

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "orders.txt",
                "text/plain",
                fileContent.getBytes()
        );

        mockMvc.perform(multipart("/api/orders/process").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].orders", hasSize(1)))
                .andExpect(jsonPath("$[0].orders[0].products", hasSize(3)))
                .andExpect(jsonPath("$[0].orders[0].total").value(closeTo(1000.50, 0.01)));
    }

    @Test
    void testGetById_ValidatesProductList() throws Exception {
        OrderEntity product1 = new OrderEntity(
                100L, "Lionel Silva", 500L, 1L,
                new BigDecimal("10.50"), LocalDate.of(2024, 1, 15)
        );
        OrderEntity product2 = new OrderEntity(
                100L, "Cristiano Silva", 500L, 2L,
                new BigDecimal("25.00"), LocalDate.of(2024, 1, 15)
        );
        OrderEntity product3 = new OrderEntity(
                100L, "Neymar Silva", 500L, 3L,
                new BigDecimal("15.75"), LocalDate.of(2024, 1, 15)
        );
        repository.saveAll(List.of(product1, product2, product3));

        mockMvc.perform(get("/api/orders/500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products", hasSize(3)))
                .andExpect(jsonPath("$.total").value(closeTo(51.25, 0.01)));
    }

    @Test
    void testGetByDateRange_ValidatesOrdering() throws Exception {
        OrderEntity order1 = new OrderEntity(
                100L, "João Silva", 503L, 1L,
                new BigDecimal("10.50"), LocalDate.of(2024, 1, 15)
        );
        OrderEntity order2 = new OrderEntity(
                100L, "João Silva", 501L, 2L,
                new BigDecimal("25.00"), LocalDate.of(2024, 1, 15)
        );
        OrderEntity order3 = new OrderEntity(
                100L, "João Silva", 502L, 3L,
                new BigDecimal("15.75"), LocalDate.of(2024, 1, 15)
        );
        repository.saveAll(List.of(order1, order2, order3));

        mockMvc.perform(get("/api/orders")
                        .param("startDate", "2024-01-01")
                        .param("endDate", "2024-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].order_id").value(501))
                .andExpect(jsonPath("$[1].order_id").value(502))
                .andExpect(jsonPath("$[2].order_id").value(503));
    }

    @Test
    void testGetById_ValidatesTotalCalculation() throws Exception {
        OrderEntity product1 = new OrderEntity(
                100L, "João Messi", 500L, 1L,
                new BigDecimal("99.99"), LocalDate.of(2024, 1, 15)
        );
        OrderEntity product2 = new OrderEntity(
                100L, "João Silva", 500L, 2L,
                new BigDecimal("150.50"), LocalDate.of(2024, 1, 15)
        );
        repository.saveAll(List.of(product1, product2));

        mockMvc.perform(get("/api/orders/500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(closeTo(250.49, 0.01)));
    }
}