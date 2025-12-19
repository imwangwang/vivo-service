package com.android.timezone.location.storage.tzs2range;

import com.android.storage.io.read.TypedInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Objects;

/* loaded from: classes.dex */
public final class SuffixTableSharedData {
    private final int mTablePrefix;
    private final int mTzIdSetBank;

    public SuffixTableSharedData(int tablePrefix, int tzIdSetBank) {
        this.mTablePrefix = tablePrefix;
        this.mTzIdSetBank = tzIdSetBank;
    }

    public int getTablePrefix() {
        return this.mTablePrefix;
    }

    public int getTzIdSetBank() {
        return this.mTzIdSetBank;
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        SuffixTableSharedData that = (SuffixTableSharedData) o;
        if (this.mTablePrefix == that.mTablePrefix && this.mTzIdSetBank == that.mTzIdSetBank) {
            return true;
        }
        return false;
    }

    public int hashCode() {
        return Objects.hash(Integer.valueOf(this.mTablePrefix), Integer.valueOf(this.mTzIdSetBank));
    }

    public String toString() {
        return "SuffixTableSharedData{mTablePrefix=" + this.mTablePrefix + ", mTzIdSetBank=" + this.mTzIdSetBank + '}';
    }

    public static SuffixTableSharedData fromBytes(byte[] bytes) throws IOException {
        try {
            ByteArrayInputStream bis = new ByteArrayInputStream(bytes);
            try {
                TypedInputStream tis = new TypedInputStream(bis);
                try {
                    int tablePrefixValue = tis.readInt();
                    int tzIdSetBank = tis.readInt();
                    if (tzIdSetBank < 0) {
                        throw new IllegalArgumentException("tzIdSetBank=" + tzIdSetBank + " must not be negative");
                    }
                    SuffixTableSharedData suffixTableSharedData = new SuffixTableSharedData(tablePrefixValue, tzIdSetBank);
                    tis.close();
                    bis.close();
                    return suffixTableSharedData;
                } finally {
                }
            } finally {
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
