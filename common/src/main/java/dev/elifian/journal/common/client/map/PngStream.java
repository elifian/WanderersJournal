package dev.elifian.journal.common.client.map;

import java.io.Closeable;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;

final class PngStream implements Closeable {

    static final int PIXEL_BYTES = 4;
    private static final byte[] SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final byte[] HEADER = "IHDR".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] DATA = "IDAT".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] END = "IEND".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] NO_DATA = new byte[0];
    private static final int HEADER_BYTES = 13;
    private static final byte BIT_DEPTH = 8;
    private static final byte COLOUR_RGBA = 6;
    private static final byte DEFAULT_METHOD = 0;
    private static final int FILTER_NONE = 0;
    private static final int FILTER_SUB = 1;
    private static final int FILTER_UP = 2;
    private static final int FILTER_AVERAGE = 3;
    private static final int FILTER_PAETH = 4;
    private static final int FILTERS = 5;
    private static final int BYTE_MASK = 0xFF;
    private static final int CHUNK_BYTES = 1 << 16;

    private final DataOutputStream out;
    private final CRC32 crc = new CRC32();
    private final Deflater deflater = new Deflater();
    private final DataChunks chunks = new DataChunks();
    private final DeflaterOutputStream pixels = new DeflaterOutputStream(chunks, deflater, CHUNK_BYTES);
    private final int rowBytes;
    private final byte[][] filtered;
    private byte[] previous;
    private byte[] current;

    PngStream(OutputStream target, int width, int height) throws IOException {
        out = new DataOutputStream(target);
        rowBytes = width * PIXEL_BYTES;
        previous = new byte[rowBytes];
        current = new byte[rowBytes];
        filtered = new byte[FILTERS][rowBytes + 1];
        for (int filter = 0; filter < FILTERS; filter++) filtered[filter][0] = (byte) filter;
        out.write(SIGNATURE);
        ByteBuffer header = ByteBuffer.allocate(HEADER_BYTES)
                .putInt(width)
                .putInt(height)
                .put(BIT_DEPTH)
                .put(COLOUR_RGBA)
                .put(DEFAULT_METHOD)
                .put(DEFAULT_METHOD)
                .put(DEFAULT_METHOD);
        chunk(HEADER, header.array(), HEADER_BYTES);
    }

    void row(byte[] rgba, int offset) throws IOException {
        System.arraycopy(rgba, offset, current, 0, rowBytes);
        byte[] best = filtered[FILTER_NONE];
        long bestScore = Long.MAX_VALUE;
        for (int filter = 0; filter < FILTERS; filter++) {
            long score = filter(filter, filtered[filter]);
            if (score >= bestScore) continue;
            bestScore = score;
            best = filtered[filter];
        }
        pixels.write(best, 0, rowBytes + 1);
        byte[] written = previous;
        previous = current;
        current = written;
    }

    void finish() throws IOException {
        pixels.finish();
        chunks.flush();
        chunk(END, NO_DATA, 0);
        out.flush();
    }

    @Override
    public void close() throws IOException {
        deflater.end();
        out.close();
    }

    private void chunk(byte[] type, byte[] data, int length) throws IOException {
        crc.reset();
        crc.update(type);
        crc.update(data, 0, length);
        out.writeInt(length);
        out.write(type);
        out.write(data, 0, length);
        out.writeInt((int) crc.getValue());
    }

    private long filter(int filter, byte[] line) {
        long score = 0;
        for (int index = 0; index < rowBytes; index++) {
            int value = current[index] & BYTE_MASK;
            int left = index < PIXEL_BYTES ? 0 : current[index - PIXEL_BYTES] & BYTE_MASK;
            int up = previous[index] & BYTE_MASK;
            int upLeft = index < PIXEL_BYTES ? 0 : previous[index - PIXEL_BYTES] & BYTE_MASK;
            int difference = switch (filter) {
                case FILTER_SUB -> value - left;
                case FILTER_UP -> value - up;
                case FILTER_AVERAGE -> value - (left + up >> 1);
                case FILTER_PAETH -> value - paeth(left, up, upLeft);
                default -> value;
            };
            byte stored = (byte) difference;
            line[index + 1] = stored;
            score += Math.abs(stored);
        }
        return score;
    }

    private static int paeth(int left, int up, int upLeft) {
        int estimate = left + up - upLeft;
        int toLeft = Math.abs(estimate - left);
        int toUp = Math.abs(estimate - up);
        int toUpLeft = Math.abs(estimate - upLeft);
        if (toLeft <= toUp && toLeft <= toUpLeft) return left;
        return toUp <= toUpLeft ? up : upLeft;
    }

    private final class DataChunks extends OutputStream {

        private final byte[] buffer = new byte[CHUNK_BYTES];
        private int size;

        @Override
        public void write(int value) throws IOException {
            if (size == buffer.length) flush();
            buffer[size++] = (byte) value;
        }

        @Override
        public void write(byte[] bytes, int offset, int length) throws IOException {
            while (length > 0) {
                if (size == buffer.length) flush();
                int taken = Math.min(length, buffer.length - size);
                System.arraycopy(bytes, offset, buffer, size, taken);
                size += taken;
                offset += taken;
                length -= taken;
            }
        }

        @Override
        public void flush() throws IOException {
            if (size == 0) return;
            chunk(DATA, buffer, size);
            size = 0;
        }
    }
}
