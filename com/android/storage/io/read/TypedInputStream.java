package com.android.storage.io.read;

import java.io.BufferedInputStream;
import java.io.Closeable;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import vendor.vivoservices.x.com.google.common.primitives.UnsignedBytes;

/* loaded from: classes.dex */
public final class TypedInputStream implements Closeable {
    private final DataInputStream mDataInputStream;

    public TypedInputStream(InputStream is) {
        this.mDataInputStream = new DataInputStream(new BufferedInputStream(is, 8192));
    }

    public int skipBytes(int n) throws IOException {
        return this.mDataInputStream.skipBytes(n);
    }

    public int readUnsignedByte() throws IOException {
        return this.mDataInputStream.readByte() & UnsignedBytes.MAX_VALUE;
    }

    public byte readSignedByte() throws IOException {
        return this.mDataInputStream.readByte();
    }

    public byte[] readTinyVarByteArray() throws IOException {
        int arraySize = readUnsignedByte();
        byte[] bytes = new byte[arraySize];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) this.mDataInputStream.readUnsignedByte();
        }
        return bytes;
    }

    public char[] readTinyVarCharArray() throws IOException {
        int arraySize = readUnsignedByte();
        char[] chars = new char[arraySize];
        for (int i = 0; i < chars.length; i++) {
            chars[i] = this.mDataInputStream.readChar();
        }
        return chars;
    }

    public char readChar() throws IOException {
        return this.mDataInputStream.readChar();
    }

    public int readInt() throws IOException {
        return this.mDataInputStream.readInt();
    }

    public long readLong() throws IOException {
        return this.mDataInputStream.readLong();
    }

    @Override // java.io.Closeable, java.lang.AutoCloseable
    public void close() throws IOException {
        this.mDataInputStream.close();
    }
}
