package com.interview.domain.service;

import com.interview.domain.service.exception.ValidationException;
import com.interview.config.ProductConfig;
import com.interview.domain.service.ports.TradeProcessingService;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.apache.commons.io.LineIterator;
import org.apache.commons.validator.GenericValidator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
public class AbcBankTradeProcessingService implements TradeProcessingService {
    private static final String COMMA_DELIMITER = ",";
    private static final String CRLF = "\r\n";

    private static final String[] HEADERS = {"date", "productId", "currency", "price"};
    private static final String[] RESULT_HEADERS = {"date", "productName", "currency", "price"};
    private static final int DATE_IDX = 0;
    private static final int PRODUCT_ID_IDX = 1;
    private static final String HEADERS_AS_STRING = String.join(COMMA_DELIMITER, HEADERS);
    private static final String RESULT_HEADERS_AS_STRING = String.join(COMMA_DELIMITER, RESULT_HEADERS);
    private static final String DATE_FORMAT = "yyyyMMdd";
    private static final String MISSING_PRODUCT_NAME = "Missing Product Name";

    private final Map<Integer, String> productMap;

    public AbcBankTradeProcessingService(@Qualifier(ProductConfig.PRODUCT_MAP) Map<Integer, String> productMap) {
        this.productMap = productMap;
    }

    /**
     * Parses inputStream with an incoming csv file line by line and appends results to the outgoing outputStream
     * without storing the whole file in-memory.
     * File needs to contain a specific header row described in {@value HEADERS} constant. If there's a problem with
     * format of the parsed line an error is logged but processing continues.
     *
     * @param inputStream  trade data file in csv format
     * @param outputStream write ready output location
     * @throws IOException if a read or write error occurs
     */
    @Override
    public void enrichTradeDataStream(@NonNull InputStream inputStream, @NonNull OutputStream outputStream) throws IOException {
        try (LineIterator it = IOUtils.lineIterator(inputStream, StandardCharsets.UTF_8)) {
            if (!HEADERS_AS_STRING.equals(it.next())) {
                throw new ValidationException("File headers not recognized! Expected column names: %s".formatted(HEADERS_AS_STRING));
            }

            log.info("Processing started...");

            writeToOutput(RESULT_HEADERS_AS_STRING, outputStream);
            int lineCount = 1;

            while (it.hasNext()) {
                String line = it.next();
                lineCount += 1;
                log.info("Processing line {}...", lineCount);
                String[] columnValues = line.split(COMMA_DELIMITER);
                if (!isValidLine(columnValues, lineCount)) {
                    continue;
                }
                replaceProductName(columnValues, lineCount);

                writeToOutput(String.join(COMMA_DELIMITER, columnValues), outputStream);
            }

            log.info("Processing finished [lineCount={}]", lineCount);
        }
    }

    private static boolean isValidLine(String[] columnValues, int lineCount) {
        if (!(columnValues.length == HEADERS.length)) {
            log.error("Incorrect number of columns, skipping line [lineNum={}]", lineCount);
            return false;
        }
        if (!isValidDate(columnValues)) {
            log.error("Incorrect 'date' value, skipping line [value={}, lineNum={}]", columnValues[DATE_IDX], lineCount);
            return false;
        }
        return true;
    }

    private static boolean isValidDate(String[] columnValues) {
        return GenericValidator.isDate(String.valueOf(columnValues[DATE_IDX]), DATE_FORMAT, true);
    }

    private void replaceProductName(String[] columnValues, int lineNum) {
        tryParseInt(columnValues[PRODUCT_ID_IDX])
                .map(productMap::get)
                .ifPresentOrElse(productName -> columnValues[PRODUCT_ID_IDX] = productName,
                        () -> {
                            log.error("Incorrect 'productId' value, using default [value={}, lineNum={}]", columnValues[PRODUCT_ID_IDX], lineNum);
                            columnValues[PRODUCT_ID_IDX] = MISSING_PRODUCT_NAME;
                        });
    }

    private static Optional<Integer> tryParseInt(String str) {
        try {
            return Optional.of(Integer.parseInt(str));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private static void writeToOutput(String value, OutputStream outputStream) throws IOException {
        IOUtils.write(new StringBuilder(value).append(CRLF), outputStream, StandardCharsets.UTF_8);
    }
}
