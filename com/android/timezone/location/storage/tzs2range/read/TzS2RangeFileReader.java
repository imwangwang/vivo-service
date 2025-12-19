package com.android.timezone.location.storage.tzs2range.read;

import com.android.storage.block.read.Block;
import com.android.storage.block.read.BlockFileReader;
import com.android.storage.block.read.BlockInfo;
import com.android.storage.s2.S2Support;
import com.android.storage.util.Conditions;
import com.android.storage.util.Visitor;
import com.android.timezone.location.storage.tzs2range.BankedTzIdSets;
import com.android.timezone.location.storage.tzs2range.SuffixTableRange;
import com.android.timezone.location.storage.tzs2range.TzS2Range;
import com.android.timezone.location.storage.tzs2range.TzS2RangeFileFormat;
import com.android.timezone.location.storage.tzs2range.read.SuffixTableBlock;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Objects;

/* loaded from: classes.dex */
public final class TzS2RangeFileReader implements AutoCloseable {
    private final BlockFileReader mBlockFileReader;
    private boolean mClosed;
    private TzS2RangeFileFormat mFileFormat;
    private HeaderBlock mHeaderBlock;
    private SuffixTableExtraInfo[] mSuffixTableExtraInfos;

    public interface TzS2RangeFileVisitor extends Visitor {
        void visitHeaderBlock(HeaderBlock headerBlock) throws Visitor.VisitException;

        void visitSuffixTableBlock(SuffixTableBlock suffixTableBlock) throws Visitor.VisitException;

        void visitSuffixTableExtraInfo(SuffixTableExtraInfo suffixTableExtraInfo) throws Visitor.VisitException;
    }

    private TzS2RangeFileReader(BlockFileReader blockFileReader) {
        this.mBlockFileReader = (BlockFileReader) Objects.requireNonNull(blockFileReader);
    }

    public static TzS2RangeFileReader open(File file) throws IOException {
        BlockFileReader blockFileReader = BlockFileReader.open(false, file, TzS2RangeFileFormat.MAGIC, 1);
        TzS2RangeFileReader tzS2RangeFileReader = new TzS2RangeFileReader(blockFileReader);
        tzS2RangeFileReader.initialize();
        return tzS2RangeFileReader;
    }

    private void initialize() throws IOException {
        BlockInfo firstBlockInfo = this.mBlockFileReader.getBlockInfo(0);
        if (firstBlockInfo.getType() == 1) {
            Block firstBlock = this.mBlockFileReader.getBlock(0);
            if (firstBlock.getType() != 1) {
                throw new IllegalArgumentException("firstBlock.getType()=" + firstBlock.getType() + " must be 1");
            }
            this.mHeaderBlock = HeaderBlock.wrap(firstBlock.getData());
            this.mFileFormat = this.mHeaderBlock.getFileFormat();
            this.mSuffixTableExtraInfos = new SuffixTableExtraInfo[this.mFileFormat.getMaxPrefixValue() + 1];
            for (int prefix = 0; prefix < this.mSuffixTableExtraInfos.length; prefix++) {
                int blockId = this.mFileFormat.getSuffixTableBlockIdOffset() + prefix;
                BlockInfo blockInfo = this.mBlockFileReader.getBlockInfo(blockId);
                int type = blockInfo.getType();
                if (type == 10) {
                    this.mSuffixTableExtraInfos[prefix] = SuffixTableExtraInfo.create(this.mFileFormat, blockInfo);
                } else {
                    throw new IllegalStateException("Unknown block type=" + type);
                }
            }
            return;
        }
        throw new IllegalArgumentException("headerBlockInfo.getType()=" + firstBlockInfo.getType() + " must be 1");
    }

    public void visit(TzS2RangeFileVisitor visitor) throws Visitor.VisitException {
        try {
            visitor.begin();
            visitor.visitHeaderBlock(this.mHeaderBlock);
            for (int i = 0; i < this.mSuffixTableExtraInfos.length; i++) {
                visitor.visitSuffixTableExtraInfo(this.mSuffixTableExtraInfos[i]);
            }
            for (int i2 = 0; i2 < this.mSuffixTableExtraInfos.length; i2++) {
                try {
                    SuffixTableBlock suffixTableBlock = getSuffixTableBlockForPrefix(i2);
                    visitor.visitSuffixTableBlock(suffixTableBlock);
                } catch (IOException e) {
                    throw new Visitor.VisitException(e);
                }
            }
        } finally {
            visitor.end();
        }
    }

    public Entry findEntryByCellId(long cellId) throws IOException {
        checkNotClosed();
        int dataS2Level = this.mFileFormat.getS2Level();
        int searchS2Level = S2Support.getS2Level(cellId);
        if (dataS2Level != searchS2Level) {
            throw new IllegalArgumentException("data S2 level=" + dataS2Level + ", search S2 level=" + searchS2Level);
        }
        int prefix = this.mFileFormat.extractPrefixValueFromCellId(cellId);
        SuffixTableBlock suffixTableBlock = getSuffixTableBlockForPrefix(prefix);
        SuffixTableBlock.Entry suffixTableEntry = suffixTableBlock.findEntryByCellId(cellId);
        if (suffixTableEntry == null) {
            return null;
        }
        return new Entry(suffixTableEntry);
    }

    private SuffixTableExtraInfo getSuffixTableExtraInfoForPrefix(int prefixValue) {
        Conditions.checkArgInRange("prefixValue", prefixValue, "minPrefixValue", 0, "maxPrefixValue", this.mFileFormat.getMaxPrefixValue());
        return this.mSuffixTableExtraInfos[prefixValue];
    }

    private SuffixTableBlock getSuffixTableBlockForPrefix(int prefix) throws IOException {
        SuffixTableExtraInfo suffixTableExtraInfo = getSuffixTableExtraInfoForPrefix(prefix);
        if (suffixTableExtraInfo.isEmpty()) {
            return SuffixTableBlock.createEmpty(this.mFileFormat, prefix);
        }
        Block block = this.mBlockFileReader.getBlock(this.mFileFormat.getSuffixTableBlockIdOffset() + prefix);
        SuffixTableBlock suffixTableBlock = SuffixTableBlock.createPopulated(this.mFileFormat, block.getData());
        if (prefix != suffixTableBlock.getPrefix()) {
            throw new IllegalArgumentException("prefixValue=" + prefix + " != suffixTableBlock.getPrefix()=" + suffixTableBlock.getPrefix());
        }
        return suffixTableBlock;
    }

    @Override // java.lang.AutoCloseable
    public void close() throws IOException {
        this.mClosed = true;
        this.mHeaderBlock = null;
        this.mBlockFileReader.close();
    }

    private void checkNotClosed() throws IOException {
        if (this.mClosed) {
            throw new IOException("Closed");
        }
    }

    public int getS2Level() throws IOException {
        checkNotClosed();
        return this.mHeaderBlock.getFileFormat().getS2Level();
    }

    public final class Entry {
        private final SuffixTableBlock.Entry mSuffixTableEntry;
        private TzS2Range mTzS2Range;

        Entry(SuffixTableBlock.Entry suffixTableEntry) {
            this.mSuffixTableEntry = suffixTableEntry;
        }

        public TzS2Range getTzS2Range() {
            if (this.mTzS2Range == null) {
                SuffixTableRange suffixTableRange = this.mSuffixTableEntry.getSuffixTableRange();
                long rangeStartCellId = suffixTableRange.getStartCellId();
                long rangeEndCellId = suffixTableRange.getEndCellId();
                int tzIdSetId = suffixTableRange.getTzIdSetId();
                BankedTzIdSets.Bank tzIdBank = TzS2RangeFileReader.this.mHeaderBlock.getBankedTzIdSets().getBank(this.mSuffixTableEntry.getTzIdSetBank());
                List<String> tzIds = tzIdBank.getTzIdSet(tzIdSetId).getTzIds();
                this.mTzS2Range = new TzS2Range(rangeStartCellId, rangeEndCellId, tzIds);
            }
            return this.mTzS2Range;
        }
    }
}
