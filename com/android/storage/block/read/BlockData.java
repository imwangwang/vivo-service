package com.android.storage.block.read;

import com.android.storage.util.BitwiseUtils;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Objects;
import vendor.vivoservices.x.com.google.common.primitives.UnsignedBytes;

/* loaded from: classes.dex */
public final class BlockData {
    private final ByteBuffer mDataBytes;

    public BlockData(ByteBuffer dataBytes) {
        if (!dataBytes.isReadOnly()) {
            throw new IllegalArgumentException("dataBytes must be readonly");
        }
        if (dataBytes.order() != ByteOrder.BIG_ENDIAN) {
            throw new IllegalArgumentException("dataBytes must be big-endian");
        }
        this.mDataBytes = (ByteBuffer) Objects.requireNonNull(dataBytes);
    }

    public ByteBuffer getByteBuffer() {
        return this.mDataBytes.duplicate();
    }

    public byte getByte(int byteOffset) {
        return this.mDataBytes.get(byteOffset);
    }

    public int getUnsignedByte(int byteOffset) {
        return this.mDataBytes.get(byteOffset) & UnsignedBytes.MAX_VALUE;
    }

    public char getChar(int byteOffset) {
        return this.mDataBytes.getChar(byteOffset);
    }

    public int getInt(int byteOffset) {
        return this.mDataBytes.getInt(byteOffset);
    }

    public long getLong(int byteOffset) {
        return this.mDataBytes.getLong(byteOffset);
    }

    public byte[] getTinyByteArray(int byteOffset) {
        int size = getUnsignedByte(byteOffset);
        return getBytes(byteOffset + 1, size);
    }

    public byte[] getByteArray(int byteOffset) {
        int size = getInt(byteOffset);
        return getBytes(byteOffset + 4, size);
    }

    public byte[] getBytes(int byteOffset, int byteCount) {
        byte[] bytes = new byte[byteCount];
        for (int i = 0; i < byteCount; i++) {
            bytes[i] = this.mDataBytes.get(byteOffset + i);
        }
        return bytes;
    }

    public char[] getTinyCharArray(int byteOffset) {
        int size = getUnsignedByte(byteOffset);
        return getChars(byteOffset + 1, size);
    }

    public char[] getChars(int byteOffset, int charCount) {
        char[] array = new char[charCount];
        for (int i = 0; i < charCount; i++) {
            array[i] = getChar(byteOffset);
            byteOffset += 2;
        }
        return array;
    }

    public long getValueAsLong(int valueSizeBytes, int byteOffset, boolean signExtend) {
        if (valueSizeBytes < 0 || valueSizeBytes > 8) {
            throw new IllegalArgumentException("valueSizeBytes must be <= 8 bytes");
        }
        return getValueInternal(valueSizeBytes, byteOffset, signExtend);
    }

    public int getSize() {
        return this.mDataBytes.limit();
    }

    private long getValueInternal(int valueSizeBytes, int byteOffset, boolean signExtend) {
        if (byteOffset < 0) {
            throw new IllegalArgumentException("byteOffset=" + byteOffset + " must not be negative");
        }
        long value = 0;
        int bytesRead = 0;
        while (true) {
            int bytesRead2 = bytesRead + 1;
            if (bytesRead >= valueSizeBytes) {
                break;
            }
            value = (value << 8) | (this.mDataBytes.get(byteOffset) & 255);
            bytesRead = bytesRead2;
            byteOffset++;
        }
        if (valueSizeBytes < 8 && signExtend) {
            int entrySizeBits = valueSizeBytes * 8;
            return BitwiseUtils.signExtendToLong(entrySizeBits, value);
        }
        return value;
    }
}
