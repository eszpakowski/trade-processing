package com.interview.web.controller;

import com.interview.domain.service.AbcBankTradeProcessingService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1")
@Slf4j
public class AbcBankTradeProcessingController {

    private static final String TEXT_CSV = "text/csv";
    private final AbcBankTradeProcessingService tradeProcessingService;

    public AbcBankTradeProcessingController(AbcBankTradeProcessingService tradeProcessingService) {
        this.tradeProcessingService = tradeProcessingService;
    }

    @PostMapping(value = "/enrich", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public void enrichTradeData(
            @RequestParam("file") MultipartFile file,
            HttpServletResponse response) throws IOException {

        response.setContentType(TEXT_CSV);
        tradeProcessingService.enrichTradeDataStream(
                file.getInputStream(),
                response.getOutputStream()
        );
    }
}
