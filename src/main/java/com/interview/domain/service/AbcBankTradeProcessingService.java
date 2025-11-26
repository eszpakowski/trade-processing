package com.interview.domain.service;

import com.interview.domain.service.exception.ValidationException;
import com.interview.domain.service.ports.TradeProcessingService;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.*;
import java.util.Map;

@Service
@Slf4j
public class AbcBankTradeProcessingService implements TradeProcessingService {

    private static final String EXPECTED_HEADER = "date,productId,currency,price";
    private static final String OUTPUT_HEADER = "date,productName,currency,price";
    private static final String MISSING_PRODUCT_NAME = "Missing Product Name";
    private static final int EXPECTED_COLUMN_COUNT = 4;

    private final Map<Integer, String> productNameMap;

    public AbcBankTradeProcessingService(Map<Integer, String> productNameMap) {
        this.productNameMap = productNameMap;
    }

    @Override
    public void enrichTradeDataStream(@NonNull InputStream inputStream, @NonNull OutputStream outputStream) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
             BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(outputStream))) {

            String line = reader.readLine();
            if (line == null) {
                return;
            }

            validateHeader(line);
            writer.write(OUTPUT_HEADER);
            writer.newLine();

            while ((line = reader.readLine()) != null) {
                processLine(line, writer);
            }

            writer.flush();
        }
    }

    private void validateHeader(String header) {
        if (!EXPECTED_HEADER.equals(header)) {
            throw new ValidationException("File headers not recognized!");
        }
    }

    private void processLine(String line, BufferedWriter writer) throws IOException {
        String[] columns = line.split(",", -1);

        if (columns.length != EXPECTED_COLUMN_COUNT) {
            log.warn("Incorrect number of columns, skipping line: {}", line);
            return;
        }

        String date = columns[0];
        String productId = columns[1];
        String currency = columns[2];
        String price = columns[3];

        if (!isValidDate(date)) {
            log.warn("Incorrect 'date' value, skipping line: {}", line);
            return;
        }

        String productName = getProductName(productId);

        writer.write(String.format("%s,%s,%s,%s", date, productName, currency, price));
        writer.newLine();
    }

    private boolean isValidDate(String date) {
        if (date == null || date.length() != 8) {
            return false;
        }

        try {
            Integer.parseInt(date);

            // Validate YYYYMMDD format
            int year = Integer.parseInt(date.substring(0, 4));
            int month = Integer.parseInt(date.substring(4, 6));
            int day = Integer.parseInt(date.substring(6, 8));

            // Basic validation
            if (year < 1900 || year > 2100) {
                return false;
            }
            if (month < 1 || month > 12) {
                return false;
            }
            if (day < 1 || day > 31) {
                return false;
            }

            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private String getProductName(String productIdStr) {
        try {
            Integer productId = Integer.parseInt(productIdStr);
            String productName = productNameMap.get(productId);

            if (productName == null) {
                log.warn("Incorrect 'productId' value, using default: {}", productIdStr);
                return MISSING_PRODUCT_NAME;
            }

            return productName;
        } catch (NumberFormatException e) {
            log.warn("Incorrect 'productId' value, using default: {}", productIdStr);
            return MISSING_PRODUCT_NAME;
        }
    }
}
