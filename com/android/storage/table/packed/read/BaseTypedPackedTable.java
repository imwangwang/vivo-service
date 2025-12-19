package com.android.storage.table.packed.read;

import com.android.storage.block.read.BlockData;
import com.android.storage.table.packed.read.PackedTableReader;
import com.android.storage.table.reader.Table;
import com.android.storage.table.reader.Table.TableEntry;
import java.util.Objects;

/* loaded from: classes.dex */
abstract class BaseTypedPackedTable<E extends Table.TableEntry<E>> implements Table<E> {
    protected final PackedTableReader mTableReader;

    protected abstract E createEntry(PackedTableReader.Entry entry);

    BaseTypedPackedTable(BlockData blockData, int maxValueTypeBits) {
        this(blockData, maxValueTypeBits, false);
    }

    BaseTypedPackedTable(BlockData blockData, int maxValueTypeBits, boolean useBigSharedData) {
        this.mTableReader = new PackedTableReader(blockData, useBigSharedData);
        if (this.mTableReader.getValueSizeBits() > maxValueTypeBits) {
            throw new IllegalArgumentException("The supplied packed table block can hold values greater than " + maxValueTypeBits + " bits. Use a wider value type.");
        }
    }

    @Override // com.android.storage.table.reader.Table
    public byte[] getSharedData() {
        return this.mTableReader.getSharedData();
    }

    @Override // com.android.storage.table.reader.Table
    public E getEntryByIndex(int i) {
        return (E) createEntry(this.mTableReader.getEntryByIndex(i));
    }

    @Override // com.android.storage.table.reader.Table
    public int getEntryCount() {
        return this.mTableReader.getEntryCount();
    }

    @Override // com.android.storage.table.reader.Table
    public E getEntry(int i) {
        return (E) wrapEntryOrNull(this.mTableReader.getEntry(i));
    }

    E wrapEntryOrNull(PackedTableReader.Entry entry) {
        if (entry == null) {
            return null;
        }
        return (E) createEntry(entry);
    }

    abstract class BasePackedTableEntry implements Table.TableEntry<E> {
        protected final PackedTableReader.Entry mEntry;

        public abstract boolean equals(Object obj);

        public abstract String toString();

        BasePackedTableEntry(PackedTableReader.Entry entry) {
            this.mEntry = (PackedTableReader.Entry) Objects.requireNonNull(entry);
        }

        @Override // com.android.storage.table.reader.Table.TableEntry
        public int getKey() {
            return this.mEntry.getKey();
        }

        @Override // com.android.storage.table.reader.Table.TableEntry
        public int getIndex() {
            return this.mEntry.getIndex();
        }

        @Override // com.android.storage.table.reader.Table.TableEntry
        public E getPrevious() {
            return (E) BaseTypedPackedTable.this.wrapEntryOrNull(this.mEntry.getPrevious());
        }

        @Override // com.android.storage.table.reader.Table.TableEntry
        public E getNext() {
            return (E) BaseTypedPackedTable.this.wrapEntryOrNull(this.mEntry.getNext());
        }

        public int hashCode() {
            return getKey();
        }
    }
}
