package com.charlles.file_to_json.parser;

import com.charlles.file_to_json.dto.NormalizedOrderDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static com.charlles.file_to_json.Helper.buildFixedWidthLineHelper;
import static com.charlles.file_to_json.Helper.createFileHelper;
import static org.assertj.core.api.Assertions.*;

class FixedWidthParserTest {

    private FixedWidthParser parser;

    @BeforeEach
    void setUp() {
        parser = new FixedWidthParser();
    }


    @Test
    void testParse_ValidSingleLine_Success() {
        String content = buildFixedWidthLineHelper(
                70L,
                "Palmer Prosacco",
                753L,
                3L,
                new BigDecimal("1836.74"),
                LocalDate.of(2021, 3, 8)
        );

        MockMultipartFile file = createFileHelper(content);

        List<NormalizedOrderDTO> result = parser.parse(file);

        assertThat(result).hasSize(1);
        NormalizedOrderDTO order = result.get(0);
        assertThat(order.userId()).isEqualTo(70L);
        assertThat(order.userName()).isEqualTo("Palmer Prosacco");
        assertThat(order.orderId()).isEqualTo(753L);
        assertThat(order.productId()).isEqualTo(3L);
        assertThat(order.amount()).isEqualByComparingTo(new BigDecimal("1836.74"));
        assertThat(order.date()).isEqualTo(LocalDate.of(2021, 3, 8));
    }

    @Test
    void testParse_ValidMultipleLines_Success() {
        String content =
                buildFixedWidthLineHelper(70L, "Palmer Prosacco", 753L, 3L, new BigDecimal("1836.74"), LocalDate.of(2021, 3, 8)) + "\n" +
                        buildFixedWidthLineHelper(75L, "Bobbie Batz", 798L, 2L, new BigDecimal("1578.57"), LocalDate.of(2021, 11, 16));

        MockMultipartFile file = createFileHelper(content);

        List<NormalizedOrderDTO> result = parser.parse(file);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).userId()).isEqualTo(70L);
        assertThat(result.get(1).userId()).isEqualTo(75L);
    }

    @Test
    void testParse_TrimWhitespace_Success() {
        String content = buildFixedWidthLineHelper(
                1L,
                "Maria Santos",
                10L,
                1L,
                new BigDecimal("10.50"),
                LocalDate.of(2024, 1, 1)
        );

        MockMultipartFile file = createFileHelper(content);

        List<NormalizedOrderDTO> result = parser.parse(file);

        assertThat(result.get(0).userName()).isEqualTo("Maria Santos");
        assertThat(result.get(0).userId()).isEqualTo(1L);
    }

    @Test
    void testParse_MinimalValues_Success() {
        String content = buildFixedWidthLineHelper(
                0L,
                "Ana",
                0L,
                0L,
                new BigDecimal("0.00"),
                LocalDate.of(2000, 1, 1)
        );

        MockMultipartFile file = createFileHelper(content);

        List<NormalizedOrderDTO> result = parser.parse(file);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).userId()).isEqualTo(0L);
        assertThat(result.get(0).userName()).isEqualTo("Ana");
    }

    @Test
    void testParse_MaximalValues_Success() {
        String content = buildFixedWidthLineHelper(
                9999999999L,
                "Rafael Oliveira Santos Jr",
                9999999999L,
                9999999999L,
                new BigDecimal("99999.99"),
                LocalDate.of(2099, 12, 31)
        );

        MockMultipartFile file = createFileHelper(content);

        List<NormalizedOrderDTO> result = parser.parse(file);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).userId()).isEqualTo(9999999999L);
        assertThat(result.get(0).amount()).isEqualByComparingTo(new BigDecimal("99999.99"));
        assertThat(result.get(0).date()).isEqualTo(LocalDate.of(2099, 12, 31));
    }

    @Test
    void testParse_LargeFile_Success() {
        StringBuilder content = new StringBuilder();
        for (int i = 1; i <= 100; i++) {
            content.append(buildFixedWidthLineHelper(
                    i,
                    "Cliente Teste " + i,
                    i,
                    1L,
                    new BigDecimal("10.50"),
                    LocalDate.of(2024, 1, 1)
            )).append("\n");
        }

        MockMultipartFile file = createFileHelper(content.toString().trim());

        List<NormalizedOrderDTO> result = parser.parse(file);

        assertThat(result).hasSize(100);
        assertThat(result.get(0).userId()).isEqualTo(1L);
        assertThat(result.get(99).userId()).isEqualTo(100L);
    }
}