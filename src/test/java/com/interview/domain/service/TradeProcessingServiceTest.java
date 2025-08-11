package com.interview.domain.service;

import com.interview.domain.service.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.io.*;
import java.util.Map;

import static com.interview.utils.StreamUtils.toStringNormalized;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatExceptionOfType;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


@ExtendWith(OutputCaptureExtension.class)
class TradeProcessingServiceTest {
    private static final Map<Integer, String> PRODUCT_NAME_MAP = Map.of(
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


    AbcBankTradeProcessingService underTest;

    @BeforeEach
    void setUp() {
        underTest = new AbcBankTradeProcessingService(PRODUCT_NAME_MAP);
    }

    @Test
    void shouldThrowException_whenNullInputStreamPassed() {
        //given
        OutputStream out = new ByteArrayOutputStream();

        //when & then
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> underTest.enrichTradeDataStream(null, out))
                .withMessage("inputStream is marked non-null but is null");
    }

    @Test
    void shouldThrowException_whenNullOutputStreamPassed() {
        //given
        String tradeData = """
                date,productId,currency,price
                20160101,1,EUR,10.0
                20160101,2,EUR,20.1
                20160101,3,EUR,30.34
                """;
        InputStream in = new ByteArrayInputStream(tradeData.getBytes());

        //when & then
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> underTest.enrichTradeDataStream(in, null))
                .withMessage("outputStream is marked non-null but is null");
    }

    @Test
    void shouldThrowException_whenIncorrectHeaderCount() {
        //given
        String tradeData = """
                incorrect,header,count
                20160101,1,EUR,10.0
                20160101,2,EUR,20.1
                20160101,3,EUR,30.34
                """;
        InputStream in = new ByteArrayInputStream(tradeData.getBytes());
        OutputStream out = new ByteArrayOutputStream();


        //when & then
        assertThatExceptionOfType(ValidationException.class)
                .isThrownBy(() -> underTest.enrichTradeDataStream(in, out))
                .withMessageContaining("File headers not recognized!");
    }

    @Test
    void shouldThrowException_whenInvalidHeaderValue() {
        //given
        String tradeData = """
                date,invalid,currency,price
                20160101,1,EUR,10.0
                20160101,2,EUR,20.1
                20160101,3,EUR,30.34
                """;
        InputStream in = new ByteArrayInputStream(tradeData.getBytes());
        OutputStream out = new ByteArrayOutputStream();

        //when & then
        assertThatExceptionOfType(ValidationException.class)
                .isThrownBy(() -> underTest.enrichTradeDataStream(in, out))
                .withMessageContaining("File headers not recognized!");
    }

    @Test
    void shouldSkipLineWithIncorrectColumnCount(CapturedOutput capture) throws IOException {
        //given
        String tradeData = """
                date,productId,currency,price
                20160101,1,10.0
                20160101,2,EUR,20.1
                20160101,3,EUR,30.34
                """;
        InputStream in = new ByteArrayInputStream(tradeData.getBytes());
        OutputStream out = new ByteArrayOutputStream();

        String expected = """
                date,productName,currency,price
                20160101,Corporate Bonds Domestic,EUR,20.1
                20160101,REPO Domestic,EUR,30.34
                """;

        //when
        underTest.enrichTradeDataStream(in, out);

        //then
        assertEquals(expected, toStringNormalized(out));
        assertTrue(capture.getOut().contains("Incorrect number of columns, skipping line"));
    }

    @Test
    void shouldSkipLineWithInvalidDateValue(CapturedOutput capture) throws IOException {
        //given
        String tradeData = """
                date,productId,currency,price
                20160101,1,EUR,10.0
                01012016,2,EUR,20.1
                20160101,3,EUR,30.34
                """;
        InputStream in = new ByteArrayInputStream(tradeData.getBytes());
        OutputStream out = new ByteArrayOutputStream();

        String expected = """
                date,productName,currency,price
                20160101,Treasury Bills Domestic,EUR,10.0
                20160101,REPO Domestic,EUR,30.34
                """;

        //when
        underTest.enrichTradeDataStream(in, out);

        //then
        assertEquals(expected, toStringNormalized(out));
        assertTrue(capture.getOut().contains("Incorrect 'date' value, skipping line"));
    }

    @Test
    void shouldAddDefaultProductName_whenProductIdNotMatching(CapturedOutput capture) throws IOException {
        //given
        String tradeData = """
                date,productId,currency,price
                20160101,1,EUR,10.0
                20160101,2,EUR,20.1
                20160101,3,EUR,30.34
                20160101,11,EUR,35.34
                """;
        InputStream in = new ByteArrayInputStream(tradeData.getBytes());
        OutputStream out = new ByteArrayOutputStream();

        String expected = """
                date,productName,currency,price
                20160101,Treasury Bills Domestic,EUR,10.0
                20160101,Corporate Bonds Domestic,EUR,20.1
                20160101,REPO Domestic,EUR,30.34
                20160101,Missing Product Name,EUR,35.34
                """;

        //when
        underTest.enrichTradeDataStream(in, out);

        //then
        assertEquals(expected, toStringNormalized(out));
        assertTrue(capture.getOut().contains("Incorrect 'productId' value, using default"));
    }

    @Test
    void shouldAddDefaultProductName_whenProductIdIsInvalid(CapturedOutput capture) throws IOException {
        //given
        String tradeData = """
                date,productId,currency,price
                20160101,1,EUR,10.0
                20160101,2,EUR,20.1
                20160101,3,EUR,30.34
                20160101,xxx,EUR,35.34
                """;
        InputStream in = new ByteArrayInputStream(tradeData.getBytes());
        OutputStream out = new ByteArrayOutputStream();

        String expected = """
                date,productName,currency,price
                20160101,Treasury Bills Domestic,EUR,10.0
                20160101,Corporate Bonds Domestic,EUR,20.1
                20160101,REPO Domestic,EUR,30.34
                20160101,Missing Product Name,EUR,35.34
                """;

        //when
        underTest.enrichTradeDataStream(in, out);

        //then
        assertEquals(expected, toStringNormalized(out));
        assertTrue(capture.getOut().contains("Incorrect 'productId' value, using default"));
    }

    @Test
    void shouldProduceOutput_forFileWithNoContent() throws IOException {
        //given
        String tradeData = """
                date,productId,currency,price
                """;
        InputStream in = new ByteArrayInputStream(tradeData.getBytes());
        OutputStream out = new ByteArrayOutputStream();

        String expected = """
                date,productName,currency,price
                """;

        //when
        underTest.enrichTradeDataStream(in, out);

        //then
        assertEquals(expected, toStringNormalized(out));
    }

    @Test
    void shouldEnrichTradeDataFile() throws IOException {
        //given
        String tradeData = """
                date,productId,currency,price
                20160101,1,EUR,10.0
                20160101,2,EUR,20.1
                20160101,3,EUR,30.34
                """;
        InputStream in = new ByteArrayInputStream(tradeData.getBytes());
        OutputStream out = new ByteArrayOutputStream();

        String expected = """
                date,productName,currency,price
                20160101,Treasury Bills Domestic,EUR,10.0
                20160101,Corporate Bonds Domestic,EUR,20.1
                20160101,REPO Domestic,EUR,30.34
                """;

        //when
        underTest.enrichTradeDataStream(in, out);

        //then
        assertEquals(expected, toStringNormalized(out));
    }

}