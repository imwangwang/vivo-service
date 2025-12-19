package com.android.timezone.location.storage.tzs2range.read;

import com.android.storage.block.read.BlockData;
import com.android.storage.s2.S2Support;
import com.android.storage.table.packed.read.IntValueTypedPackedTable;
import com.android.storage.util.BitwiseUtils;
import com.android.storage.util.Visitor;
import com.android.timezone.location.storage.tzs2range.SuffixTableRange;
import com.android.timezone.location.storage.tzs2range.TzS2RangeFileFormat;
import java.util.Objects;

/* loaded from: classes.dex */
public final class SuffixTableBlock {
    private final SuffixTableBlockDelegate mDelegate;
    private final TzS2RangeFileFormat mFileFormat;
    private final int mPrefix;

    public static abstract class Entry {
        public abstract int getIndex();

        public abstract SuffixTableRange getSuffixTableRange();

        public abstract int getTzIdSetBank();
    }

    interface SuffixTableBlockDelegate {
        Entry findEntryByCellId(long j);

        Entry findEntryByIndex(int i);

        int getEntryCount();

        int getPrefix();

        int getTzIdSetBank();
    }

    public interface SuffixTableBlockVisitor extends Visitor {
        void visit(SuffixTableBlock suffixTableBlock) throws Visitor.VisitException;
    }

    private SuffixTableBlock(TzS2RangeFileFormat fileFormat, SuffixTableBlockDelegate delegate) {
        this.mFileFormat = (TzS2RangeFileFormat) Objects.requireNonNull(fileFormat);
        this.mDelegate = (SuffixTableBlockDelegate) Objects.requireNonNull(delegate);
        this.mPrefix = delegate.getPrefix();
    }

    public static SuffixTableBlock createPopulated(TzS2RangeFileFormat fileFormat, BlockData blockData) {
        if (blockData.getSize() == 0) {
            throw new IllegalArgumentException("blockData=" + blockData + ", is zero length");
        }
        IntValueTypedPackedTable packedTable = new IntValueTypedPackedTable(blockData);
        PopulatedSuffixTableBlock delegate = new PopulatedSuffixTableBlock(fileFormat, packedTable);
        return new SuffixTableBlock(fileFormat, delegate);
    }

    public static SuffixTableBlock createEmpty(TzS2RangeFileFormat fileFormat, int prefix) {
        return new SuffixTableBlock(fileFormat, new UnpopulatedSuffixTableBlock(prefix));
    }

    public int getPrefix() {
        return this.mDelegate.getPrefix();
    }

    public int getTzIdSetBank() {
        return this.mDelegate.getTzIdSetBank();
    }

    public Entry findEntryByCellId(long cellId) {
        if (S2Support.getS2Level(cellId) != this.mFileFormat.getS2Level()) {
            throw new IllegalArgumentException(S2Support.cellIdToString(cellId) + " s2 level is not " + this.mFileFormat.getS2Level());
        }
        if (this.mFileFormat.extractPrefixValueFromCellId(cellId) != this.mPrefix) {
            String prefixBitString = BitwiseUtils.toUnsignedString(this.mFileFormat.getPrefixBitCount(), this.mPrefix);
            throw new IllegalArgumentException(cellId + "(" + this.mFileFormat.cellIdToString(cellId) + ") does not have prefix bits " + this.mPrefix + " (" + prefixBitString + ")");
        }
        return this.mDelegate.findEntryByCellId(cellId);
    }

    public Entry getEntryByIndex(int i) {
        return this.mDelegate.findEntryByIndex(i);
    }

    public int getEntryCount() {
        return this.mDelegate.getEntryCount();
    }

    public void visit(SuffixTableBlockVisitor visitor) throws Visitor.VisitException {
        try {
            visitor.begin();
            visitor.visit(this);
        } finally {
            visitor.end();
        }
    }
}
