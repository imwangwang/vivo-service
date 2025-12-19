package com.android.storage.util;

/* loaded from: classes.dex */
public final class BitwiseUtils {
    private static final long[] HIGH_BITS_MASK;
    private static final long[] LOW_BITS_MASK;
    private static final long[] SINGLE_BIT_MASK = new long[64];

    static {
        long bit = 1;
        for (int i = 0; i < 64; i++) {
            SINGLE_BIT_MASK[i] = bit;
            bit <<= 1;
        }
        LOW_BITS_MASK = new long[65];
        long value = 0;
        for (int i2 = 0; i2 < 65; i2++) {
            LOW_BITS_MASK[i2] = value;
            value = (value << 1) | 1;
        }
        HIGH_BITS_MASK = new long[65];
        long value2 = -1;
        for (int i3 = 0; i3 < 65; i3++) {
            HIGH_BITS_MASK[64 - i3] = value2;
            value2 <<= 1;
        }
    }

    private BitwiseUtils() {
    }

    public static long getLowBitsMask(int bitCount) {
        if (bitCount < 0 || bitCount > 64) {
            throw new IllegalArgumentException("bitCount " + bitCount + " out of range");
        }
        return LOW_BITS_MASK[bitCount];
    }

    public static long getMidBitsMask(int totalBitCount, int highBitCount) {
        if (totalBitCount < 1 || totalBitCount > 64) {
            throw new IllegalArgumentException("totalBitCount " + totalBitCount + " out of range");
        }
        if (highBitCount < 1 || highBitCount > totalBitCount) {
            throw new IllegalArgumentException("highBitCount " + highBitCount + " out of range");
        }
        return HIGH_BITS_MASK[(64 - totalBitCount) + highBitCount] & LOW_BITS_MASK[totalBitCount];
    }

    public static long getHighBitsMask(int bitCount) {
        if (bitCount < 1 || bitCount > 64) {
            throw new IllegalArgumentException("bitCount " + bitCount + " out of range");
        }
        return HIGH_BITS_MASK[bitCount];
    }

    public static long extractLowBits(int bitCount, long value) {
        if (bitCount < 1 || bitCount > 64) {
            throw new IllegalArgumentException("bitCount " + bitCount + " out of range");
        }
        if (bitCount == 64) {
            return value;
        }
        long mask = getLowBitsMask(bitCount);
        return mask & value;
    }

    public static long getSingleBitMask(int bit) {
        if (bit < 0 || bit > 63) {
            throw new IllegalArgumentException("bit " + bit + " out of range");
        }
        return SINGLE_BIT_MASK[bit];
    }

    public static void checkValueInRange(int bitCount, long value, boolean signedValue) {
        if (signedValue) {
            checkSignedValueInRange(bitCount, value);
        } else {
            checkUnsignedValueInRange(bitCount, value);
        }
    }

    public static void checkSignedValueInRange(int bitCount, long value) {
        if (bitCount < 1 || bitCount > 64) {
            throw new IllegalArgumentException("bitCount " + bitCount + " out of range");
        }
        long minSignedValue = minSignedValue(bitCount);
        long maxSignedValue = maxSignedValue(bitCount);
        if (value < minSignedValue || value > maxSignedValue) {
            throw new IllegalArgumentException("value " + value + " out of range");
        }
    }

    public static void checkUnsignedValueInRange(int bitCount, long value) {
        if (bitCount < 0 || bitCount > 63) {
            throw new IllegalArgumentException("bitCount " + bitCount + " out of range");
        }
        long maxUnsignedValue = maxUnsignedValue(bitCount);
        if (value < 0 || value > maxUnsignedValue) {
            throw new IllegalArgumentException("value " + value + " out of range");
        }
    }

    public static long signExtendToLong(int bitCount, long value) {
        if (bitCount > 64) {
            throw new IllegalArgumentException("bitCount " + bitCount + " out of range");
        }
        if (bitCount == 64) {
            return value;
        }
        long signBitMask = getSingleBitMask(bitCount - 1);
        if ((signBitMask & value) == signBitMask) {
            return value | getHighBitsMask(64 - bitCount);
        }
        return value & getLowBitsMask(bitCount);
    }

    public static long maxValue(int bitCount, boolean signedValue) {
        if (signedValue) {
            return maxSignedValue(bitCount);
        }
        return maxUnsignedValue(bitCount);
    }

    public static long maxSignedValue(int bitCount) {
        if (bitCount < 1 || bitCount > 64) {
            throw new IllegalArgumentException("bitCount " + bitCount + " out of range");
        }
        return LOW_BITS_MASK[bitCount - 1];
    }

    public static long maxUnsignedValue(int bitCount) {
        if (bitCount < 1 || bitCount > 63) {
            throw new IllegalArgumentException("bitCount " + bitCount + " out of range");
        }
        return LOW_BITS_MASK[bitCount];
    }

    public static long minValue(int bitCount, boolean signedValue) {
        if (signedValue) {
            return minSignedValue(bitCount);
        }
        if (bitCount < 1 || bitCount > 63) {
            throw new IllegalArgumentException("bitCount " + bitCount + " out of range");
        }
        return 0L;
    }

    public static long minSignedValue(int bitCount) {
        if (bitCount < 1 || bitCount > 64) {
            throw new IllegalArgumentException("bitCount " + bitCount + " out of range");
        }
        return HIGH_BITS_MASK[65 - bitCount];
    }

    public static String toUnsignedString(int bitCount, long value) {
        String binaryString = Long.toBinaryString(value);
        if (binaryString.length() > bitCount) {
            throw new IllegalArgumentException("value=" + value + " is not representable in " + bitCount + " bits");
        }
        StringBuilder builder = new StringBuilder(bitCount);
        for (int i = 0; i < bitCount - binaryString.length(); i++) {
            builder.append('0');
        }
        builder.append(binaryString);
        return builder.toString();
    }
}
