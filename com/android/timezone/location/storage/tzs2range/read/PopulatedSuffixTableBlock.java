package com.android.timezone.location.storage.tzs2range.read;

import com.android.storage.s2.S2Support;
import com.android.storage.table.packed.read.IntValueTypedPackedTable;
import com.android.storage.table.reader.IntValueTable;
import com.android.storage.util.Conditions;
import com.android.timezone.location.storage.tzs2range.SuffixTableRange;
import com.android.timezone.location.storage.tzs2range.SuffixTableSharedData;
import com.android.timezone.location.storage.tzs2range.TzS2RangeFileFormat;
import com.android.timezone.location.storage.tzs2range.read.SuffixTableBlock;
import java.util.Objects;

/* loaded from: classes.dex */
final class PopulatedSuffixTableBlock implements SuffixTableBlock.SuffixTableBlockDelegate {
    private final TzS2RangeFileFormat mFileFormat;
    private final IntValueTypedPackedTable mPackedTable;
    private final int mPrefix;
    private final SuffixTableSharedData mSuffixTableSharedData;

    PopulatedSuffixTableBlock(TzS2RangeFileFormat fileFormat, IntValueTypedPackedTable packedTable) {
        this.mFileFormat = (TzS2RangeFileFormat) Objects.requireNonNull(fileFormat);
        this.mPackedTable = (IntValueTypedPackedTable) Objects.requireNonNull(packedTable);
        this.mSuffixTableSharedData = SuffixTableSharedData.fromBytes(packedTable.getSharedData());
        this.mPrefix = this.mSuffixTableSharedData.getTablePrefix();
    }

    @Override // com.android.timezone.location.storage.tzs2range.read.SuffixTableBlock.SuffixTableBlockDelegate
    public int getPrefix() {
        return this.mPrefix;
    }

    @Override // com.android.timezone.location.storage.tzs2range.read.SuffixTableBlock.SuffixTableBlockDelegate
    public SuffixTableBlock.Entry findEntryByCellId(long cellId) {
        int suffixValue = this.mFileFormat.extractSuffixValueFromCellId(cellId);
        S2CellMatcher matcher = new S2CellMatcher(this.mFileFormat, suffixValue);
        return findEntryWithMatcher(matcher);
    }

    @Override // com.android.timezone.location.storage.tzs2range.read.SuffixTableBlock.SuffixTableBlockDelegate
    public SuffixTableBlock.Entry findEntryByIndex(int i) {
        return new Entry((IntValueTable.TableEntry) this.mPackedTable.getEntryByIndex(i));
    }

    @Override // com.android.timezone.location.storage.tzs2range.read.SuffixTableBlock.SuffixTableBlockDelegate
    public int getEntryCount() {
        return this.mPackedTable.getEntryCount();
    }

    @Override // com.android.timezone.location.storage.tzs2range.read.SuffixTableBlock.SuffixTableBlockDelegate
    public int getTzIdSetBank() {
        return this.mSuffixTableSharedData.getTzIdSetBank();
    }

    private SuffixTableBlock.Entry findEntryWithMatcher(IntValueTable.IntValueEntryMatcher matcher) {
        IntValueTable.TableEntry suffixTableEntry = this.mPackedTable.findEntry(matcher);
        if (suffixTableEntry == null) {
            return null;
        }
        return new Entry(suffixTableEntry);
    }

    private static final class S2CellMatcher implements IntValueTable.IntValueEntryMatcher {
        private final TzS2RangeFileFormat mFileFormat;
        private final int mSuffixSearchValue;

        S2CellMatcher(TzS2RangeFileFormat fileFormat, int suffixSearchValue) {
            this.mFileFormat = (TzS2RangeFileFormat) Objects.requireNonNull(fileFormat);
            this.mSuffixSearchValue = suffixSearchValue;
        }

        @Override // com.android.storage.table.reader.IntValueTable.IntValueEntryMatcher
        public int compare(int key, int value) {
            if (this.mSuffixSearchValue < key) {
                return -1;
            }
            int rangeLength = this.mFileFormat.extractRangeLengthFromTableEntryValue(value);
            int rangeEndCellIdOffset = key + rangeLength;
            if (this.mSuffixSearchValue >= rangeEndCellIdOffset) {
                return 1;
            }
            return 0;
        }
    }

    public final class Entry extends SuffixTableBlock.Entry {
        private final IntValueTable.TableEntry mSuffixTableEntry;
        private SuffixTableRange mSuffixTableRange;

        Entry(IntValueTable.TableEntry suffixTableEntry) {
            this.mSuffixTableEntry = (IntValueTable.TableEntry) Objects.requireNonNull(suffixTableEntry);
        }

        @Override // com.android.timezone.location.storage.tzs2range.read.SuffixTableBlock.Entry
        public int getIndex() {
            return this.mSuffixTableEntry.getIndex();
        }

        @Override // com.android.timezone.location.storage.tzs2range.read.SuffixTableBlock.Entry
        public int getTzIdSetBank() {
            return PopulatedSuffixTableBlock.this.mSuffixTableSharedData.getTzIdSetBank();
        }

        @Override // com.android.timezone.location.storage.tzs2range.read.SuffixTableBlock.Entry
        public SuffixTableRange getSuffixTableRange() {
            int endCellIdSuffix;
            int endCellPrefixValue;
            if (this.mSuffixTableRange == null) {
                int startCellIdSuffix = this.mSuffixTableEntry.getKey();
                Conditions.checkStateInRange("startCellIdSuffixBits", startCellIdSuffix, "minSuffixValue", 0, "maxSuffixValue", PopulatedSuffixTableBlock.this.mFileFormat.getMaxSuffixValue());
                long startCellId = PopulatedSuffixTableBlock.this.mFileFormat.createCellId(PopulatedSuffixTableBlock.this.mPrefix, startCellIdSuffix);
                int value = this.mSuffixTableEntry.getValue();
                int rangeLength = PopulatedSuffixTableBlock.this.mFileFormat.extractRangeLengthFromTableEntryValue(value);
                Conditions.checkStateInRange("rangeLength", rangeLength, "minRangeLength", 0, "maxRangeLength", PopulatedSuffixTableBlock.this.mFileFormat.getTableEntryMaxRangeLengthValue());
                int endCellIdSuffix2 = startCellIdSuffix + rangeLength;
                int endCellPrefixValue2 = PopulatedSuffixTableBlock.this.mPrefix;
                if (endCellIdSuffix2 <= PopulatedSuffixTableBlock.this.mFileFormat.getMaxSuffixValue()) {
                    endCellIdSuffix = endCellIdSuffix2;
                    endCellPrefixValue = endCellPrefixValue2;
                } else {
                    if (endCellIdSuffix2 != PopulatedSuffixTableBlock.this.mFileFormat.getMaxSuffixValue() + 1) {
                        throw new IllegalStateException("Range exceeds allowable cell IDs: startCellId=" + S2Support.cellIdToString(startCellId) + ", rangeLength=" + rangeLength);
                    }
                    int endCellPrefixValue3 = endCellPrefixValue2 + 1;
                    if (PopulatedSuffixTableBlock.this.mFileFormat.extractFaceIdFromPrefix(endCellPrefixValue3) > 5) {
                        endCellPrefixValue3 = 0;
                    }
                    endCellIdSuffix = 0;
                    endCellPrefixValue = endCellPrefixValue3;
                }
                long endCellId = PopulatedSuffixTableBlock.this.mFileFormat.createCellId(endCellPrefixValue, endCellIdSuffix);
                int tzIdSetId = PopulatedSuffixTableBlock.this.mFileFormat.extractTzIdSetIdFromTableEntryValue(value);
                this.mSuffixTableRange = new SuffixTableRange(startCellId, endCellId, tzIdSetId);
            }
            return this.mSuffixTableRange;
        }

        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o == null || getClass() != o.getClass()) {
                return false;
            }
            Entry entry = (Entry) o;
            return this.mSuffixTableEntry.equals(entry.mSuffixTableEntry);
        }

        public int hashCode() {
            return Objects.hash(this.mSuffixTableEntry);
        }

        public String toString() {
            return "Entry{mSuffixTableEntry=" + this.mSuffixTableEntry + '}';
        }
    }
}
