package com.charlles.file_to_json.controller;

import com.charlles.file_to_json.dto.OrderDTO;
import com.charlles.file_to_json.dto.UserOrdersResponseDTO;
import com.charlles.file_to_json.service.OrderProcessingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping(OrderController.BASE_PATH)
@Slf4j
@Tag(name = "Orders")
public class OrderController {

    //paths
    public static final String BASE_PATH = "/api/orders";
    public static final String PROCESS_PATH = "/process";
    public static final String ORDER_ID_PATH = "/{orderId}";

    //param
    public static final String FILE_PARAM = "file";

    private final OrderProcessingService service;

    public OrderController(OrderProcessingService service) {
        this.service = service;
    }

    @PostMapping(value = PROCESS_PATH,
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Process order file", description = "Upload and process a fixed-width format order file")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "File processed successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid file format")
    })
    public ResponseEntity<List<UserOrdersResponseDTO>> processFile(
            @Parameter(description = "Order file in fixed-width format")
            @RequestParam(FILE_PARAM) MultipartFile file) {

        log.info("Received file: {}, size: {} bytes",
                file.getOriginalFilename(),
                file.getSize());

            List<UserOrdersResponseDTO> response = service.process(file);

        URI uri = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .build()
                .toUri();

        return ResponseEntity.created(uri).body(response);
    }

    @GetMapping(ORDER_ID_PATH)
    @Operation(summary = "Get order by ID", description = "Retrieve order details by order ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Order found"),
            @ApiResponse(responseCode = "404", description = "Order not found")
    })
    public ResponseEntity<OrderDTO> getById(
            @Parameter(description = "Order ID")
            @PathVariable Long orderId) {

        log.info("Searching order by ID: {}", orderId);

        OrderDTO order = service.findByOrderId(orderId);

        return ResponseEntity.ok(order);
    }

    @GetMapping
    @Operation(summary = "Get orders by date range", description = "Retrieve orders within a date range")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Orders retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid date format")
    })
    public ResponseEntity<List<OrderDTO>> getByDateRange(
            @Parameter(description = "Start date (YYYY-MM-DD)")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "End date (YYYY-MM-DD)")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        log.info("Searching orders from {} to {}", startDate, endDate);

        List<OrderDTO> orders = service.findByDateRange(startDate, endDate);

        return ResponseEntity.ok(orders);
    }
}