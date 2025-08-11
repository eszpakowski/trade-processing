package com.interview.config;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.apache.commons.io.LineIterator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Configuration
public class ProductConfig {
    public static final String PRODUCT_MAP = "productIdToProductNameMap";

    private static final String PRODUCT_CSV = "product.csv";
    private static final String COMMA_DELIMITER = ",";

    @Bean
    @Qualifier(PRODUCT_MAP)
    public Map<Integer, String> productNameMap() throws IOException {
        var result = new HashMap<Integer, String>();

        ClassLoader classLoader = getClass().getClassLoader();
        InputStream resourceAsStream = Objects.requireNonNull(classLoader.getResourceAsStream(PRODUCT_CSV));

        try (LineIterator it = IOUtils.lineIterator(resourceAsStream, StandardCharsets.UTF_8)) {
            it.next(); // skip header

            log.info("Populating productName map...");
            while (it.hasNext()) {
                String line = it.next();
                String[] columnValues = line.split(COMMA_DELIMITER);
                result.put(Integer.valueOf(columnValues[0]), columnValues[1]);
            }

            log.info("productName map populated [size={}]", result.size());
        }

        return result;
    }
}
