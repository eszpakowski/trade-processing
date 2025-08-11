package com.interview.web.controller;


import com.interview.domain.service.ports.TradeProcessingService;
import com.interview.web.controller.exception.UnsupportedMediaTypeException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

@Slf4j
@RestController
@RequestMapping("api/v1")
@RequiredArgsConstructor
public class AbcBankTradeProcessingController {
    private static final String TEXT_CSV = "text/csv";
    private static final String CONTENT_TYPE = "Content-type";

    private final TradeProcessingService tradeProcessingService;

    @RequestMapping(value = "/enrich", method = RequestMethod.POST, consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = TEXT_CSV)
    public void enrichTradeData(
            @RequestHeader(CONTENT_TYPE) String contentType,
            @RequestPart MultipartFile file,
            HttpServletResponse response) throws IOException {
        if (!isMultipartFormData(contentType)) {
            throw new UnsupportedMediaTypeException("Unsupported media type!");
        }

        log.info("New trade data file received [fileSize=%s]".formatted(FileUtils.byteCountToDisplaySize(file.getSize())));
        InputStream inputStream = file.getInputStream();
        ServletOutputStream outputStream = response.getOutputStream();

        tradeProcessingService.enrichTradeDataStream(inputStream, outputStream);
        log.info("Trade data file processed.");
        response.setContentType(TEXT_CSV);
    }

    private static boolean isMultipartFormData(String contentType) {
        return contentType.startsWith(MediaType.MULTIPART_FORM_DATA_VALUE);
    }
}


