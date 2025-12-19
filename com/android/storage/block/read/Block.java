package com.android.storage.block.read;

import com.android.storage.util.Visitor;
import java.nio.ByteBuffer;
import java.util.Objects;

/* loaded from: classes.dex */
public final class Block {
    private final BlockData mBlockData;
    private final int mId;
    private final int mType;

    public interface BlockVisitor extends Visitor {
        void visit(Block block) throws Visitor.VisitException;
    }

    public Block(int id, int type, ByteBuffer dataBytes) {
        this.mId = id;
        this.mType = type;
        this.mBlockData = new BlockData((ByteBuffer) Objects.requireNonNull(dataBytes));
    }

    public int getId() {
        return this.mId;
    }

    public int getType() {
        return this.mType;
    }

    public BlockData getData() {
        return this.mBlockData;
    }

    public void visit(BlockVisitor visitor) throws Visitor.VisitException {
        try {
            visitor.begin();
            visitor.visit(this);
        } finally {
            visitor.end();
        }
    }
}
