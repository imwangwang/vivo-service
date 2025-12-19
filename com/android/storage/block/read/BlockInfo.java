package com.android.storage.block.read;

import com.android.storage.util.Visitor;
import java.util.Arrays;
import java.util.Objects;

/* loaded from: classes.dex */
public final class BlockInfo {
    private final long mBlockSizeBytes;
    private final long mBlockStartByteOffset;
    private final byte[] mExtraBytes;
    private final int mId;
    private final int mType;

    public interface BlockInfoVisitor extends Visitor {
        void visit(BlockInfo blockInfo) throws Visitor.VisitException;
    }

    public BlockInfo(int id, int type, long blockStartByteOffset, long blockSizeBytes, byte[] extraBytes) {
        this.mId = id;
        this.mType = type;
        this.mBlockStartByteOffset = blockStartByteOffset;
        this.mBlockSizeBytes = blockSizeBytes;
        this.mExtraBytes = extraBytes;
    }

    public int getId() {
        return this.mId;
    }

    public int getType() {
        return this.mType;
    }

    public byte[] getExtraBytes() {
        return this.mExtraBytes;
    }

    public long getBlockStartByteOffset() {
        return this.mBlockStartByteOffset;
    }

    public long getBlockSizeBytes() {
        return this.mBlockSizeBytes;
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        BlockInfo blockInfo = (BlockInfo) o;
        if (this.mId == blockInfo.mId && this.mType == blockInfo.mType && this.mBlockStartByteOffset == blockInfo.mBlockStartByteOffset && this.mBlockSizeBytes == blockInfo.mBlockSizeBytes && Arrays.equals(this.mExtraBytes, blockInfo.mExtraBytes)) {
            return true;
        }
        return false;
    }

    public int hashCode() {
        int result = Objects.hash(Integer.valueOf(this.mId), Integer.valueOf(this.mType), Long.valueOf(this.mBlockStartByteOffset), Long.valueOf(this.mBlockSizeBytes));
        return (result * 31) + Arrays.hashCode(this.mExtraBytes);
    }

    public String toString() {
        return "BlockInfo{mId=" + this.mId + "(" + Integer.toHexString(this.mId) + "), mType=" + this.mType + ", mBlockStartByteOffset=" + this.mBlockStartByteOffset + ", mBlockSizeBytes=" + this.mBlockSizeBytes + ", mExtraBytes=" + Arrays.toString(this.mExtraBytes) + '}';
    }

    public void visit(BlockInfoVisitor blockInfoVisitor) throws Visitor.VisitException {
        try {
            blockInfoVisitor.begin();
            blockInfoVisitor.visit(this);
        } finally {
            blockInfoVisitor.end();
        }
    }
}
