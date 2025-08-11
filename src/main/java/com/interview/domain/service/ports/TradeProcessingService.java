package com.interview.domain.service.ports;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public interface TradeProcessingService {
    void enrichTradeDataStream(InputStream inputStream, OutputStream outputStream) throws IOException;
}
