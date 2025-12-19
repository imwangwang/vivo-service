package com.android.timezone.location.storage.tzs2range.read;

import com.android.storage.block.read.BlockData;
import com.android.storage.util.Visitor;
import com.android.timezone.location.storage.tzs2range.BankedTzIdSets;
import com.android.timezone.location.storage.tzs2range.TzS2RangeFileFormat;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes.dex */
public final class HeaderBlock {
    private final BankedTzIdSets mBankedTzIdSets;
    private final TzS2RangeFileFormat mFileFormat;

    public interface HeaderBlockVisitor extends Visitor {
        void visitBankedTzIdSets(BankedTzIdSets bankedTzIdSets);

        void visitFileFormat(TzS2RangeFileFormat tzS2RangeFileFormat);
    }

    private HeaderBlock(BlockData blockData) {
        BlockData blockData2 = blockData;
        int offset = 0 + 1;
        int dataS2Level = blockData2.getUnsignedByte(0);
        int offset2 = offset + 1;
        int prefixBitCount = blockData2.getUnsignedByte(offset);
        int offset3 = offset2 + 1;
        int suffixBitCount = blockData2.getUnsignedByte(offset2);
        int offset4 = offset3 + 1;
        int suffixRecordBitCount = blockData2.getUnsignedByte(offset3);
        int offset5 = offset4 + 1;
        int endCellIdOffsetBitCount = blockData2.getUnsignedByte(offset4);
        int offset6 = offset5 + 1;
        int suffixTableBlockIdOffset = blockData2.getUnsignedByte(offset5);
        this.mFileFormat = new TzS2RangeFileFormat(dataS2Level, prefixBitCount, suffixBitCount, suffixTableBlockIdOffset, suffixRecordBitCount, endCellIdOffsetBitCount);
        char stringCount = blockData2.getChar(offset6);
        int offset7 = offset6 + 2;
        List<String> strings = new ArrayList<>(stringCount);
        for (int i = 0; i < stringCount; i++) {
            byte[] bytes = blockData2.getTinyByteArray(offset7);
            offset7 += bytes.length + 1;
            String string = new String(bytes, StandardCharsets.UTF_8);
            strings.add(string.intern());
        }
        BankedTzIdSets.Builder bankedTzIdSetsBuilder = new BankedTzIdSets.Builder();
        bankedTzIdSetsBuilder.setStringsByIndex(strings);
        int offset8 = offset7 + 1;
        int bankCount = blockData2.getUnsignedByte(offset7);
        int bankIndex = 0;
        while (bankIndex < bankCount) {
            BankedTzIdSets.Builder.BankBuilder bankBuilder = bankedTzIdSetsBuilder.newBank();
            int offset9 = offset8 + 1;
            int setCount = blockData2.getUnsignedByte(offset8);
            int setIndex = 0;
            while (setIndex < setCount) {
                char stringCount2 = stringCount;
                char[] stringIdsAsCharArray = blockData2.getTinyCharArray(offset9);
                offset9 += (stringIdsAsCharArray.length * 2) + 1;
                List<Integer> stringIds = new ArrayList<>();
                int prefixBitCount2 = prefixBitCount;
                int prefixBitCount3 = stringIdsAsCharArray.length;
                List<String> strings2 = strings;
                int i2 = 0;
                while (i2 < prefixBitCount3) {
                    char stringIdAsChar = stringIdsAsCharArray[i2];
                    stringIds.add(Integer.valueOf(stringIdAsChar));
                    i2++;
                    stringIdsAsCharArray = stringIdsAsCharArray;
                }
                bankBuilder.addTzIdSet(stringIds);
                setIndex++;
                blockData2 = blockData;
                stringCount = stringCount2;
                prefixBitCount = prefixBitCount2;
                strings = strings2;
            }
            bankIndex++;
            blockData2 = blockData;
            offset8 = offset9;
        }
        this.mBankedTzIdSets = bankedTzIdSetsBuilder.build();
    }

    public static HeaderBlock wrap(BlockData blockData) {
        return new HeaderBlock(blockData);
    }

    public TzS2RangeFileFormat getFileFormat() {
        return this.mFileFormat;
    }

    public BankedTzIdSets getBankedTzIdSets() {
        return this.mBankedTzIdSets;
    }

    public void visit(HeaderBlockVisitor visitor) throws Visitor.VisitException {
        try {
            visitor.begin();
            visitor.visitFileFormat(this.mFileFormat);
            visitor.visitBankedTzIdSets(this.mBankedTzIdSets);
        } finally {
            visitor.end();
        }
    }
}
