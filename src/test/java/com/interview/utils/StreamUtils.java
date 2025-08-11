package com.interview.utils;

import java.io.OutputStream;

public final class StreamUtils {
    private StreamUtils() {
    }

    /**
     * Normalize line terminators from CR and CRLF to LF.
     */
    public static String toStringNormalized(OutputStream out) {
        if(out == null) {
            throw new IllegalArgumentException("Null value passed!");
        }
        return out.toString().replace("\r\n", "\n")
                .replace("\r", "\n");
    }
}
