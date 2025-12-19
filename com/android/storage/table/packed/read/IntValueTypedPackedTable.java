package com.android.storage.table.packed.read;

import com.android.storage.block.read.BlockData;
import com.android.storage.table.packed.read.PackedTableReader;
import com.android.storage.table.reader.IntValueTable;
import com.android.storage.table.reader.Table;

/* loaded from: classes.dex */
public final class IntValueTypedPackedTable extends BaseTypedPackedTable<IntValueTable.TableEntry> implements IntValueTable {
    @Override // com.android.storage.table.packed.read.BaseTypedPackedTable, com.android.storage.table.reader.Table
    public /* bridge */ /* synthetic */ Table.TableEntry getEntry(int i) {
        return super.getEntry(i);
    }

    @Override // com.android.storage.table.packed.read.BaseTypedPackedTable, com.android.storage.table.reader.Table
    public /* bridge */ /* synthetic */ Table.TableEntry getEntryByIndex(int i) {
        return super.getEntryByIndex(i);
    }

    @Override // com.android.storage.table.packed.read.BaseTypedPackedTable, com.android.storage.table.reader.Table
    public /* bridge */ /* synthetic */ int getEntryCount() {
        return super.getEntryCount();
    }

    @Override // com.android.storage.table.packed.read.BaseTypedPackedTable, com.android.storage.table.reader.Table
    public /* bridge */ /* synthetic */ byte[] getSharedData() {
        return super.getSharedData();
    }

    public IntValueTypedPackedTable(BlockData blockData) {
        this(blockData, false);
    }

    public IntValueTypedPackedTable(BlockData blockData, boolean useBigSharedData) {
        super(blockData, 32, useBigSharedData);
        boolean signedValue = this.mTableReader.isValueSigned();
        if (this.mTableReader.getValueSizeBits() == 32 && !signedValue) {
            throw new IllegalArgumentException("Cannot use unsigned with 32 bits");
        }
    }

    @Override // com.android.storage.table.reader.IntValueTable
    public IntValueTable.TableEntry findEntry(IntValueTable.IntValueEntryMatcher entryMatcher) {
        PackedTableReader.Entry entry = this.mTableReader.findIntValueEntry(entryMatcher);
        if (entry == null) {
            return null;
        }
        return createEntry(entry);
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // com.android.storage.table.packed.read.BaseTypedPackedTable
    public IntValueTable.TableEntry createEntry(PackedTableReader.Entry entry) {
        return new IntValuePackedTableEntry(entry);
    }

    private class IntValuePackedTableEntry extends BaseTypedPackedTable<IntValueTable.TableEntry>.BasePackedTableEntry implements IntValueTable.TableEntry {
        IntValuePackedTableEntry(PackedTableReader.Entry entry) {
            super(entry);
        }

        @Override // com.android.storage.table.reader.IntValueTable.TableEntry
        public int getValue() {
            return this.mEntry.getIntValue();
        }

        @Override // com.android.storage.table.reader.IntValueTable.TableEntry
        public IntValueTable.TableEntry findNearbyEntry(IntValueTable.IntValueEntryMatcher entryMatcher) {
            PackedTableReader.Entry nearbyEntry = this.mEntry.findNearbyEntry(entryMatcher);
            return IntValueTypedPackedTable.this.wrapEntryOrNull(nearbyEntry);
        }

        @Override // com.android.storage.table.packed.read.BaseTypedPackedTable.BasePackedTableEntry
        public boolean equals(Object other) {
            return IntValueTable.TableEntry.equal(this, other);
        }

        @Override // com.android.storage.table.packed.read.BaseTypedPackedTable.BasePackedTableEntry
        public String toString() {
            return IntValueTable.TableEntry.toString(this);
        }
    }
}
