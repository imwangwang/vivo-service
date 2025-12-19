package com.android.storage.table.packed.read;

import com.android.storage.block.read.BlockData;
import com.android.storage.table.reader.IntValueTable;
import com.android.storage.table.reader.LongValueTable;
import com.android.storage.util.BitwiseUtils;
import java.util.Objects;

/* loaded from: classes.dex */
public final class PackedTableReader {
    public static final int BIT_FIELD_SIGNED_VALUE_MASK = 1;
    private final BlockData mBlockData;
    private final int mEntryCount;
    private final int mEntrySizeBits;
    private final int mEntrySizeBytes;
    private final int mHeaderLengthBytes;
    private final boolean mIntValueSupported;
    private final int mKeySizeBits;
    private final byte[] mSharedData;
    private final boolean mSignedValue;
    private final int mValueSizeBits;

    public PackedTableReader(BlockData blockData) {
        this(blockData, false);
    }

    public PackedTableReader(BlockData blockData, boolean useBigSharedData) {
        int offset;
        this.mBlockData = (BlockData) Objects.requireNonNull(blockData);
        if (useBigSharedData) {
            this.mSharedData = blockData.getByteArray(0);
            offset = 0 + this.mSharedData.length + 4;
        } else {
            this.mSharedData = blockData.getTinyByteArray(0);
            offset = 0 + this.mSharedData.length + 1;
        }
        int bitField = blockData.getUnsignedByte(offset);
        int offset2 = offset + 1;
        this.mSignedValue = (bitField & 1) > 0;
        this.mEntrySizeBytes = blockData.getUnsignedByte(offset2);
        int offset3 = offset2 + 1;
        if (this.mEntrySizeBytes > 8) {
            throw new IllegalStateException("Entries cannot exceed 8 bytes in width, entrySizeBytes=" + this.mEntrySizeBytes);
        }
        this.mEntrySizeBits = this.mEntrySizeBytes * 8;
        this.mKeySizeBits = blockData.getUnsignedByte(offset3);
        int offset4 = offset3 + 1;
        int maxKeySizeBits = Math.min(31, this.mEntrySizeBits - 1);
        if (this.mKeySizeBits < 1 || this.mKeySizeBits > maxKeySizeBits) {
            throw new IllegalStateException("keySizeBits must be >= 1 and <= " + maxKeySizeBits);
        }
        this.mValueSizeBits = this.mEntrySizeBits - this.mKeySizeBits;
        if (this.mSignedValue) {
            this.mIntValueSupported = this.mValueSizeBits <= 32;
        } else {
            this.mIntValueSupported = this.mValueSizeBits <= 31;
        }
        this.mHeaderLengthBytes = offset4;
        this.mEntryCount = (blockData.getSize() - this.mHeaderLengthBytes) / this.mEntrySizeBytes;
    }

    public int getEntrySizeBytes() {
        return this.mEntrySizeBytes;
    }

    public int getKeySizeBits() {
        return this.mKeySizeBits;
    }

    public boolean isValueSigned() {
        return this.mSignedValue;
    }

    public int getValueSizeBits() {
        return this.mValueSizeBits;
    }

    public byte[] getSharedData() {
        return this.mSharedData;
    }

    public int getEntryCount() {
        return this.mEntryCount;
    }

    public Entry getEntry(final int key) {
        BitwiseUtils.checkUnsignedValueInRange(this.mKeySizeBits, key);
        return findLongValueEntry(new LongValueTable.LongValueEntryMatcher() { // from class: com.android.storage.table.packed.read.PackedTableReader$$ExternalSyntheticLambda0
            @Override // com.android.storage.table.reader.LongValueTable.LongValueEntryMatcher
            public final int compare(int i, long j) {
                return PackedTableReader.lambda$getEntry$0(key, i, j);
            }
        });
    }

    static /* synthetic */ int lambda$getEntry$0(int key, int k, long v) {
        return key - k;
    }

    public Entry getEntryByIndex(int i) {
        long entryBytes = getEntryBytesForIndex(i);
        return new Entry(i, entryBytes);
    }

    public Entry findIntValueEntry(IntValueTable.IntValueEntryMatcher entryMatcher) {
        checkIntValueSupported();
        return findLongValueEntry(convertToLongValueEntryMatcher(entryMatcher));
    }

    public Entry findLongValueEntry(LongValueTable.LongValueEntryMatcher entryMatcher) {
        int upper = this.mEntryCount - 1;
        return binarySearch(0, upper, entryMatcher);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public Entry binarySearch(int lower, int upper, LongValueTable.LongValueEntryMatcher entryMatcher) {
        while (lower <= upper) {
            int mid = (lower + upper) / 2;
            long entryBytes = getEntryBytesForIndex(mid);
            int entryKey = getKeyFromEntryBytes(entryBytes);
            long entryValue = getLongValueFromEntryBytes(entryBytes);
            int compareResult = entryMatcher.compare(entryKey, entryValue);
            if (compareResult > 0) {
                lower = mid + 1;
            } else if (compareResult < 0) {
                upper = mid - 1;
            } else {
                return new Entry(mid, entryBytes);
            }
        }
        return null;
    }

    private long getEntryBytesForIndex(int index) {
        if (index < 0 || index >= this.mEntryCount) {
            throw new IndexOutOfBoundsException();
        }
        int byteOffset = this.mHeaderLengthBytes + (this.mEntrySizeBytes * index);
        return this.mBlockData.getValueAsLong(this.mEntrySizeBytes, byteOffset, this.mSignedValue);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getKeyFromEntryBytes(long entryBytes) {
        return getKeyFromEntryBytes(this.mEntrySizeBits, this.mKeySizeBits, entryBytes);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getIntValueFromEntryBytes(long entryBytes) {
        checkIntValueSupported();
        long value = getLongValueFromEntryBytes(entryBytes);
        return (int) value;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public long getLongValueFromEntryBytes(long entryBytes) {
        long value = BitwiseUtils.extractLowBits(this.mValueSizeBits, entryBytes);
        if (this.mSignedValue) {
            return BitwiseUtils.signExtendToLong(this.mValueSizeBits, value);
        }
        return value;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkIntValueSupported() {
        if (!this.mIntValueSupported) {
            throw new IllegalStateException("value size is too big to support int, mSignedValue=" + this.mSignedValue + ", mValueSizeBits=" + this.mValueSizeBits);
        }
    }

    public final class Entry {
        private final long mEntryBytes;
        final int mIndex;
        private int mKey = -1;

        Entry(int index, long entryBytes) {
            this.mIndex = index;
            this.mEntryBytes = entryBytes;
        }

        public Entry getNext() {
            if (this.mIndex >= PackedTableReader.this.mEntryCount - 1) {
                return null;
            }
            int nextIndex = this.mIndex + 1;
            return PackedTableReader.this.getEntryByIndex(nextIndex);
        }

        public Entry getPrevious() {
            if (this.mIndex == 0) {
                return null;
            }
            int previousIndex = this.mIndex - 1;
            return PackedTableReader.this.getEntryByIndex(previousIndex);
        }

        public Entry findNearbyEntry(IntValueTable.IntValueEntryMatcher entryMatcher) {
            PackedTableReader.this.checkIntValueSupported();
            return findNearbyEntry(PackedTableReader.convertToLongValueEntryMatcher(entryMatcher));
        }

        public Entry findNearbyEntry(LongValueTable.LongValueEntryMatcher entryMatcher) {
            int lower;
            int upper;
            int key = getKey();
            int compare = entryMatcher.compare(key, getLongValue());
            if (compare == 0) {
                return this;
            }
            if (compare < 0) {
                lower = 0;
                upper = this.mIndex;
            } else {
                lower = this.mIndex;
                upper = PackedTableReader.this.mEntryCount - 1;
            }
            return PackedTableReader.this.binarySearch(lower, upper, entryMatcher);
        }

        public int getKey() {
            if (this.mKey == -1) {
                this.mKey = PackedTableReader.this.getKeyFromEntryBytes(this.mEntryBytes);
            }
            return this.mKey;
        }

        public int getIndex() {
            return this.mIndex;
        }

        public int getIntValue() {
            return PackedTableReader.this.getIntValueFromEntryBytes(this.mEntryBytes);
        }

        public long getLongValue() {
            return PackedTableReader.this.getLongValueFromEntryBytes(this.mEntryBytes);
        }

        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o == null || getClass() != o.getClass()) {
                return false;
            }
            Entry entry = (Entry) o;
            if (this.mIndex == entry.mIndex && this.mEntryBytes == entry.mEntryBytes) {
                return true;
            }
            return false;
        }

        public int hashCode() {
            return Objects.hash(Integer.valueOf(this.mIndex));
        }
    }

    private static int getKeyFromEntryBytes(int entrySizeBits, int keySizeBits, long entryBytes) {
        long mask = BitwiseUtils.getMidBitsMask(entrySizeBits, keySizeBits);
        long keyBits = mask & entryBytes;
        int valueSizeBits = entrySizeBits - keySizeBits;
        return (int) (keyBits >>> valueSizeBits);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static LongValueTable.LongValueEntryMatcher convertToLongValueEntryMatcher(final IntValueTable.IntValueEntryMatcher entryMatcher) {
        return new LongValueTable.LongValueEntryMatcher() { // from class: com.android.storage.table.packed.read.PackedTableReader$$ExternalSyntheticLambda1
            @Override // com.android.storage.table.reader.LongValueTable.LongValueEntryMatcher
            public final int compare(int i, long j) {
                return entryMatcher.compare(i, (int) j);
            }
        };
    }
}
