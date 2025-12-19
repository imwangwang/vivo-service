package com.android.timezone.location.storage.tzs2range;

import com.android.storage.s2.S2Support;
import com.android.storage.util.BitwiseUtils;
import com.android.storage.util.Conditions;
import java.util.Objects;

/* loaded from: classes.dex */
public final class TzS2RangeFileFormat {
    public static final int BLOCK_TYPE_HEADER = 1;
    public static final int BLOCK_TYPE_PADDING = 20;
    public static final int BLOCK_TYPE_SUFFIX_TABLE = 10;
    public static final char MAGIC = 45007;
    public static final int VERSION = 1;
    private final int mDataS2Level;
    private final int mMaxPrefixValue;
    private final int mMaxSuffixValue;
    private final int mPrefixBitCount;
    private final int mSuffixBitCount;
    private final int mSuffixTableBlockIdOffset;
    private final int mTableEntryBitCount;
    private final int mTableEntryByteCount;
    private final int mTableEntryMaxRangeLengthValue;
    private final int mTableEntryMaxTzIdSetIdValue;
    private final int mTableEntryRangeLengthBitCount;
    private final int mTableEntryTzIdSetIdBitCount;
    private final int mUnusedCellIdBitCount;

    public TzS2RangeFileFormat(int s2Level, int prefixBitCount, int suffixBitCount, int suffixTableBlockIdOffset, int tableEntryBitCount, int entryRangeLengthBitCount) {
        Conditions.checkArgInRange("s2Level", s2Level, 0, 30);
        Conditions.checkArgInRange("prefixBitCount", prefixBitCount, 4, 31);
        Conditions.checkArgInRange("tableEntryKeyBitCount", suffixBitCount, 1, 31);
        int tableEntryValueBitCount = tableEntryBitCount - suffixBitCount;
        Conditions.checkArgInRange("tableEntryValueBitCount", tableEntryValueBitCount, 1, 32);
        if (S2Support.storageBitCountForLevel(s2Level) != prefixBitCount + suffixBitCount) {
            throw new IllegalArgumentException("prefixBitCount=" + prefixBitCount + " + suffixBitCount=" + suffixBitCount + " must be correct for the s2Level (" + S2Support.storageBitCountForLevel(s2Level) + ")");
        }
        if (suffixTableBlockIdOffset < 1) {
            throw new IllegalArgumentException("suffixTableBlockIdOffset=" + suffixTableBlockIdOffset + " must be >= 1");
        }
        if (tableEntryBitCount < 0 || tableEntryBitCount % 8 != 0 || tableEntryBitCount > 64) {
            throw new IllegalArgumentException("suffixTableEntryBitCount=" + tableEntryBitCount + " must be >= 0, be divisible by 8, and be no more than 64 bits");
        }
        Conditions.checkArgInRange("entryRangeLengthBitCount", entryRangeLengthBitCount, 2, Math.min(tableEntryBitCount - 2, 31));
        this.mDataS2Level = s2Level;
        this.mPrefixBitCount = prefixBitCount;
        int cellIdIndexBitCount = prefixBitCount - 3;
        this.mMaxPrefixValue = (int) ((5 << cellIdIndexBitCount) | BitwiseUtils.maxUnsignedValue(cellIdIndexBitCount));
        this.mSuffixBitCount = suffixBitCount;
        this.mMaxSuffixValue = (int) BitwiseUtils.maxUnsignedValue(suffixBitCount);
        this.mUnusedCellIdBitCount = 64 - (prefixBitCount + suffixBitCount);
        this.mTableEntryBitCount = tableEntryBitCount;
        this.mTableEntryByteCount = tableEntryBitCount / 8;
        this.mTableEntryRangeLengthBitCount = entryRangeLengthBitCount;
        this.mTableEntryMaxRangeLengthValue = (int) BitwiseUtils.maxUnsignedValue(entryRangeLengthBitCount);
        this.mTableEntryTzIdSetIdBitCount = tableEntryBitCount - (suffixBitCount + entryRangeLengthBitCount);
        this.mTableEntryMaxTzIdSetIdValue = (int) BitwiseUtils.maxUnsignedValue(this.mTableEntryTzIdSetIdBitCount);
        this.mSuffixTableBlockIdOffset = suffixTableBlockIdOffset;
    }

    public int getS2Level() {
        return this.mDataS2Level;
    }

    public int getPrefixBitCount() {
        return this.mPrefixBitCount;
    }

    public int getMaxPrefixValue() {
        return this.mMaxPrefixValue;
    }

    public int getSuffixBitCount() {
        return this.mSuffixBitCount;
    }

    public int getMaxSuffixValue() {
        return this.mMaxSuffixValue;
    }

    public int getTableEntryBitCount() {
        return this.mTableEntryBitCount;
    }

    public int getTableEntryByteCount() {
        return this.mTableEntryByteCount;
    }

    public int getTableEntryRangeLengthBitCount() {
        return this.mTableEntryRangeLengthBitCount;
    }

    public int getTableEntryMaxRangeLengthValue() {
        return this.mTableEntryMaxRangeLengthValue;
    }

    public int getMaxTzIdSetIdValue() {
        return this.mTableEntryMaxTzIdSetIdValue;
    }

    public int getSuffixTableBlockIdOffset() {
        return this.mSuffixTableBlockIdOffset;
    }

    public int extractPrefixValueFromCellId(long cellId) {
        checkS2Level("cellId", cellId);
        return (int) (cellId >>> (this.mSuffixBitCount + this.mUnusedCellIdBitCount));
    }

    public int extractSuffixValueFromCellId(long cellId) {
        checkS2Level("cellId", cellId);
        return ((int) (cellId >>> this.mUnusedCellIdBitCount)) & this.mMaxSuffixValue;
    }

    public int extractRangeLengthFromTableEntryValue(int value) {
        return extractRangeLength(value, this.mTableEntryRangeLengthBitCount + this.mTableEntryTzIdSetIdBitCount, this.mTableEntryRangeLengthBitCount);
    }

    private static int extractRangeLength(int value, int suffixRecordBitCount, int rangeLengthBitCount) {
        long mask = BitwiseUtils.getMidBitsMask(suffixRecordBitCount, rangeLengthBitCount);
        return (int) ((value & mask) >> (suffixRecordBitCount - rangeLengthBitCount));
    }

    public int extractTzIdSetIdFromTableEntryValue(int value) {
        return extractTzIdSetId(value, this.mTableEntryTzIdSetIdBitCount);
    }

    private static int extractTzIdSetId(int value, int bitCount) {
        long mask = BitwiseUtils.getLowBitsMask(bitCount);
        return (int) (value & mask);
    }

    public long createSuffixTableValue(int rangeLength, int tzIdSetId) {
        Conditions.checkArgInRange("rangeLength", rangeLength, 0, getTableEntryMaxRangeLengthValue());
        Conditions.checkArgInRange("tzIdSetId", tzIdSetId, 0, getMaxTzIdSetIdValue());
        long value = rangeLength << this.mTableEntryTzIdSetIdBitCount;
        return value | tzIdSetId;
    }

    public long createCellId(int prefixValue, int suffixValue) {
        Conditions.checkArgInRange("prefixValue", prefixValue, 0, this.mMaxPrefixValue);
        Conditions.checkArgInRange("suffixValue", suffixValue, 0, this.mMaxSuffixValue);
        long cellId = ((((prefixValue << this.mSuffixBitCount) | suffixValue) << 1) | 1) << (this.mUnusedCellIdBitCount - 1);
        checkS2Level("cellId", cellId);
        return cellId;
    }

    public int extractFaceIdFromPrefix(int prefixValue) {
        return prefixValue >>> (this.mPrefixBitCount - 3);
    }

    public int calculateRangeLength(long rangeStartCellId, long rangeEndCellId) {
        checkS2Level("rangeStartCellId", rangeStartCellId);
        checkS2Level("rangeEndCellId", rangeEndCellId);
        long rangeEndCellIdNumeric = rangeEndCellId >>> this.mUnusedCellIdBitCount;
        long rangeStartCellIdNumeric = rangeStartCellId >>> this.mUnusedCellIdBitCount;
        if (rangeStartCellIdNumeric >= rangeEndCellIdNumeric) {
            throw new IllegalArgumentException("rangeStartCellId=" + cellIdToString(rangeStartCellId) + " is >= rangeEndCellId=" + cellIdToString(rangeEndCellId));
        }
        long differenceNumeric = rangeEndCellIdNumeric - rangeStartCellIdNumeric;
        if (differenceNumeric < 0 || differenceNumeric > 2147483647L) {
            throw new IllegalArgumentException("rangeLength=" + differenceNumeric + " is outside of expected range");
        }
        return (int) differenceNumeric;
    }

    public String cellIdToString(long cellId) {
        int prefix = extractPrefixValueFromCellId(cellId);
        int suffix = extractSuffixValueFromCellId(cellId);
        String prefixBitsString = BitwiseUtils.toUnsignedString(this.mPrefixBitCount, prefix);
        String suffixBitsString = BitwiseUtils.toUnsignedString(this.mSuffixBitCount, suffix);
        return "cellId{prefix=" + prefix + " (" + prefixBitsString + "), suffix=" + suffix + " (" + suffixBitsString + ")}";
    }

    public String toString() {
        return "TzS2RangeFileFormat{mDataS2Level=" + this.mDataS2Level + ", mPrefixBitCount=" + this.mPrefixBitCount + ", mMaxPrefixValue=" + this.mMaxPrefixValue + ", mSuffixBitCount=" + this.mSuffixBitCount + ", mMaxSuffixValue=" + this.mMaxSuffixValue + ", mTableEntryBitCount=" + this.mTableEntryBitCount + ", mTableEntryRangeLengthBitCount=" + this.mTableEntryRangeLengthBitCount + ", mTableEntryMaxRangeLengthValue=" + this.mTableEntryMaxRangeLengthValue + ", mTableEntryTzIdSetIdBitCount=" + this.mTableEntryTzIdSetIdBitCount + ", mTableEntryMaxTzIdSetIdValue=" + this.mTableEntryMaxTzIdSetIdValue + ", mSuffixTableBlockIdOffset=" + this.mSuffixTableBlockIdOffset + ", mUnusedCellIdBitCount=" + this.mUnusedCellIdBitCount + '}';
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        TzS2RangeFileFormat that = (TzS2RangeFileFormat) o;
        if (this.mDataS2Level == that.mDataS2Level && this.mPrefixBitCount == that.mPrefixBitCount && this.mMaxPrefixValue == that.mMaxPrefixValue && this.mSuffixBitCount == that.mSuffixBitCount && this.mMaxSuffixValue == that.mMaxSuffixValue && this.mTableEntryBitCount == that.mTableEntryBitCount && this.mTableEntryRangeLengthBitCount == that.mTableEntryRangeLengthBitCount && this.mTableEntryMaxRangeLengthValue == that.mTableEntryMaxRangeLengthValue && this.mTableEntryTzIdSetIdBitCount == that.mTableEntryTzIdSetIdBitCount && this.mTableEntryMaxTzIdSetIdValue == that.mTableEntryMaxTzIdSetIdValue && this.mSuffixTableBlockIdOffset == that.mSuffixTableBlockIdOffset && this.mUnusedCellIdBitCount == that.mUnusedCellIdBitCount) {
            return true;
        }
        return false;
    }

    public int hashCode() {
        return Objects.hash(Integer.valueOf(this.mDataS2Level), Integer.valueOf(this.mPrefixBitCount), Integer.valueOf(this.mMaxPrefixValue), Integer.valueOf(this.mSuffixBitCount), Integer.valueOf(this.mMaxSuffixValue), Integer.valueOf(this.mTableEntryBitCount), Integer.valueOf(this.mTableEntryRangeLengthBitCount), Integer.valueOf(this.mTableEntryMaxRangeLengthValue), Integer.valueOf(this.mTableEntryTzIdSetIdBitCount), Integer.valueOf(this.mTableEntryMaxTzIdSetIdValue), Integer.valueOf(this.mSuffixTableBlockIdOffset), Integer.valueOf(this.mUnusedCellIdBitCount));
    }

    private void checkS2Level(String name, long cellId) {
        if (S2Support.getS2Level(cellId) != this.mDataS2Level) {
            throw new IllegalArgumentException(name + "=" + S2Support.cellIdToString(cellId) + " is at the wrong level");
        }
    }
}
