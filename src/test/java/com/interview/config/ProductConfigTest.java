package com.interview.config;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ProductConfigTest {
    private final Map<Integer, String> PRODUCT_NAME_MAP = Map.of(
            1, "Treasury Bills Domestic",
            2, "Corporate Bonds Domestic",
            3, "REPO Domestic",
            4, "Interest rate swaps International",
            5, "OTC Index Option",
            6, "Currency Options",
            7, "Reverse Repos International",
            8, "REPO International",
            9, "766A_CORP BD",
            10, "766B_CORP BD");

    ProductConfig underTest = new ProductConfig();

    @Test
    void shouldConstructExpectedProductNameMap() throws IOException {
        Map<Integer, String> actual = underTest.productNameMap();

        assertThat(actual)
                .containsExactlyInAnyOrderEntriesOf(PRODUCT_NAME_MAP);
    }
}