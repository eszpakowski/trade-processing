package com.interview.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class ProductConfig {

    @Bean
    public Map<Integer, String> productNameMap() throws IOException {
        Map<Integer, String> productMap = new HashMap<>();
        ClassPathResource resource = new ClassPathResource("product.csv");

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream()))) {
            String line;
            boolean firstLine = true;

            while ((line = reader.readLine()) != null) {
                if (firstLine) {
                    firstLine = false;
                    continue;
                }

                String[] parts = line.split(",", 2);
                if (parts.length == 2) {
                    Integer productId = Integer.parseInt(parts[0]);
                    String productName = parts[1];
                    productMap.put(productId, productName);
                }
            }
        }

        return productMap;
    }
}
