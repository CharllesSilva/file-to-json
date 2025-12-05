package com.charlles.file_to_json;

import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class Helper {
    public static MockMultipartFile createFileHelper(String content) {
        return new MockMultipartFile(
                "file",
                "test.txt",
                "text/plain",
                content.getBytes()
        );
    }

    public static String buildFixedWidthLineHelper(
            long userId,
            String userName,
            long orderId,
            long productId,
            BigDecimal amount,
            LocalDate date
    ) {
        return String.format(
                Locale.US,
                "%010d%-45s%010d%010d%12.2f%8s",
                userId,
                userName,
                orderId,
                productId,
                amount,
                date.format(DateTimeFormatter.ofPattern("yyyyMMdd"))
        );
    }
}
