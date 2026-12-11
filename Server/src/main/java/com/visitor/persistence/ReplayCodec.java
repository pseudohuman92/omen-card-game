package com.visitor.persistence;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Gzip compression/decompression helper for match replay payloads. */
public final class ReplayCodec {
    private ReplayCodec() {
    }

    public static byte[] gzip(byte[] rawBytes) throws IOException {
        if (rawBytes == null) {
            return new byte[0];
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(256, rawBytes.length / 4));
        try (GZIPOutputStream gzip = new GZIPOutputStream(out)) {
            gzip.write(rawBytes);
        }
        return out.toByteArray();
    }

    public static byte[] gunzip(byte[] gzippedBytes) throws IOException {
        if (gzippedBytes == null || gzippedBytes.length == 0) {
            return new byte[0];
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(256, gzippedBytes.length * 2));
        byte[] buffer = new byte[8192];
        try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(gzippedBytes))) {
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
        }
        return out.toByteArray();
    }
}
