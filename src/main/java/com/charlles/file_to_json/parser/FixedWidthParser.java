package com.charlles.file_to_json.parser;

import com.charlles.file_to_json.dto.NormalizedOrderDTO;
import com.charlles.file_to_json.exception.ParsingException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Component
@Slf4j
public class FixedWidthParser {
    private static final String PARSE_ERROR = "Failed to parse file";

    private static final int USER_ID_START = 0;
    private static final int USER_ID_END = 10;
    private static final int USER_NAME_START = 10;
    private static final int USER_NAME_END = 55;
    private static final int ORDER_ID_START = 55;
    private static final int ORDER_ID_END = 65;
    private static final int PRODUCT_ID_START = 65;
    private static final int PRODUCT_ID_END = 75;
    private static final int VALUE_START = 75;
    private static final int VALUE_END = 87;
    private static final int DATE_START = 87;
    private static final int DATE_END = 95;

    public List<NormalizedOrderDTO> parse(MultipartFile file) {
        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);
            String[] lines = content.split("\n");

            List<NormalizedOrderDTO> orders = new ArrayList<>();

            for (int i = 0; i < lines.length; i++) {
                String line = lines[i];

                if (line.trim().isEmpty()) {
                    continue;
                }

                try {
                    NormalizedOrderDTO order = parseLine(line);
                    orders.add(order);
                } catch (Exception e) {
                    log.error("Error parsing line {}: {}", i + 1, e.getMessage());
                    throw new ParsingException(
                            String.format("Failed to parse line %d: %s", i + 1, e.getMessage()), e);
                }
            }

            if (orders.isEmpty()) {
                throw new ParsingException("File contains no valid data");
            }

            log.info("Successfully parsed {} orders", orders.size());
            return orders;

        } catch (ParsingException e) {
            throw e;
        } catch (Exception e) {
            throw new ParsingException(PARSE_ERROR, e);
        }
    }

    private NormalizedOrderDTO parseLine(String line) {

        if (line.length() < DATE_END) {
            throw new IllegalArgumentException(
                    String.format(
                            "Line too short: expected %d chars, got %d",
                            DATE_END, line.length()
                    )
            );
        }

        Long userId = Long.parseLong(
                line.substring(USER_ID_START, USER_ID_END).trim()
        );

        String userName = line.substring(USER_NAME_START, USER_NAME_END).trim();

        Long orderId = Long.parseLong(
                line.substring(ORDER_ID_START, ORDER_ID_END).trim()
        );

        Long productId = Long.parseLong(
                line.substring(PRODUCT_ID_START, PRODUCT_ID_END).trim()
        );

        BigDecimal amount = new BigDecimal(
                line.substring(VALUE_START, VALUE_END).trim()
        ).setScale(2, RoundingMode.HALF_UP);

        LocalDate date = LocalDate.parse(
                line.substring(DATE_START, DATE_END).trim(),
                DateTimeFormatter.ofPattern("yyyyMMdd")
        );

        return new NormalizedOrderDTO(
                userId,
                userName,
                orderId,
                productId,
                amount,
                date
        );
    }
}

