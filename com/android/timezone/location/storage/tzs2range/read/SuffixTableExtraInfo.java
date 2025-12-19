package com.android.timezone.location.storage.tzs2range.read;

import com.android.storage.block.read.BlockInfo;
import com.android.storage.io.read.TypedInputStream;
import com.android.storage.util.Conditions;
import com.android.timezone.location.storage.tzs2range.TzS2RangeFileFormat;
import java.io.ByteArrayInputStream;
import java.io.IOException;

/* loaded from: classes.dex */
public final class SuffixTableExtraInfo {
    private final int mEntryCount;
    private final int mPrefix;

    public SuffixTableExtraInfo(int prefix, int entryCount) {
        if (prefix < 0) {
            throw new IllegalArgumentException("prefix=" + prefix + " must be >= 0");
        }
        this.mPrefix = prefix;
        if (entryCount < 0) {
            throw new IllegalArgumentException("entryCount=" + entryCount + " must be >= 0");
        }
        this.mEntryCount = entryCount;
    }

    public static SuffixTableExtraInfo create(TzS2RangeFileFormat fileFormat, BlockInfo blockInfo) {
        if (blockInfo.getType() != 10) {
            throw new IllegalArgumentException("blockType=" + blockInfo.getType() + " is not of expected type=10");
        }
        int prefix = blockInfo.getId() - fileFormat.getSuffixTableBlockIdOffset();
        if (blockInfo.getBlockSizeBytes() == 0) {
            return new SuffixTableExtraInfo(prefix, 0);
        }
        byte[] extraBytes = blockInfo.getExtraBytes();
        if (extraBytes == null || extraBytes.length == 0) {
            throw new IllegalArgumentException("Extra bytes null or empty in blockInfo=" + blockInfo);
        }
        try {
            TypedInputStream typedInputStream = new TypedInputStream(new ByteArrayInputStream(extraBytes));
            try {
                int entryCount = typedInputStream.readInt();
                Conditions.checkStateInRange("entryCount", entryCount, "minSuffixValue", 0, "maxSuffixValue", fileFormat.getMaxSuffixValue());
                SuffixTableExtraInfo suffixTableExtraInfo = new SuffixTableExtraInfo(prefix, entryCount);
                typedInputStream.close();
                return suffixTableExtraInfo;
            } finally {
            }
        } catch (IOException e) {
            throw new IllegalStateException("Unexpected exception while reading a byte[]", e);
        }
    }

    public int getPrefix() {
        return this.mPrefix;
    }

    public int getEntryCount() {
        return this.mEntryCount;
    }

    public boolean isEmpty() {
        return this.mEntryCount == 0;
    }
}
