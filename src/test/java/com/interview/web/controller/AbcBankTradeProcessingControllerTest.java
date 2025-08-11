package com.interview.web.controller;

import com.interview.domain.service.AbcBankTradeProcessingService;
import com.interview.domain.service.exception.ValidationException;
import jakarta.servlet.ServletOutputStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.io.InputStream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AbcBankTradeProcessingController.class)
class AbcBankTradeProcessingControllerTest {
    private static final String API_V1_ENRICH = "/api/v1/enrich";
    private static final String TEXT_CSV = "text/csv";
    private static final String fileContents = """
            date,productId,currency,price
            20160101,1,EUR,10.04
            20160101,2,EUR,20.1
            20160101,3,EUR,30.34
            20160101,10,EUR,35.34
            """;

    @Autowired
    MockMvc mockMvc;

    @MockBean
    AbcBankTradeProcessingService tradeProcessingService;

    @Test
    public void shouldReturnClientError_whenFileIsMissing()
            throws Exception {
        mockMvc.perform(multipart(API_V1_ENRICH))
                .andExpect(status().is4xxClientError());

        verifyNoInteractions(tradeProcessingService);
    }

    @Test
    public void shouldReturnClientError_whenMediaTypeIsUnsupported()
            throws Exception {
        MockMultipartFile file
                = new MockMultipartFile(
                "file",
                "trades.csv",
                MediaType.APPLICATION_PDF_VALUE,
                fileContents.getBytes()
        );

        mockMvc.perform(post(API_V1_ENRICH).content(file.getBytes()))
                .andExpect(status().is4xxClientError());

        verifyNoInteractions(tradeProcessingService);
    }

    @Test
    public void shouldReturnClientError_whenValidationErrorOcurred()
            throws Exception {
        MockMultipartFile file
                = new MockMultipartFile(
                "file",
                "trades.csv",
                MediaType.MULTIPART_FORM_DATA_VALUE,
                fileContents.getBytes()
        );

        doThrow(new ValidationException("Incorrect request"))
                .when(tradeProcessingService)
                .enrichTradeDataStream(any(), any());

        mockMvc.perform(post(API_V1_ENRICH).content(file.getBytes()))
                .andExpect(status().is4xxClientError());

        verifyNoInteractions(tradeProcessingService);
    }

    @Test
    public void shouldAcceptValidMultipartForm()
            throws Exception {
        MockMultipartFile file
                = new MockMultipartFile(
                "file",
                "trades.csv",
                MediaType.MULTIPART_FORM_DATA_VALUE,
                fileContents.getBytes()
        );

        mockMvc.perform(multipart(API_V1_ENRICH).file(file))
                .andExpect(status().isOk())
                .andExpect(content().contentType(TEXT_CSV));

        verify(tradeProcessingService).enrichTradeDataStream(any(InputStream.class), any(ServletOutputStream.class));
    }

}