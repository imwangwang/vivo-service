package com.android.storage.block.read;

import com.android.storage.io.read.TypedInputStream;
import com.android.storage.util.Visitor;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.file.OpenOption;

/* loaded from: classes.dex */
public final class BlockFileReader implements AutoCloseable {
    private static final ByteBuffer EMPTY_BYTE_BUFFER = ByteBuffer.allocate(0).asReadOnlyBuffer();
    private BlockInfo[] mBlockInfos;
    private FileChannel mFileChannel;
    private char mMagic;
    private final boolean mMemoryMapBlocks;
    private Character mRequiredMagic;
    private Integer mRequiredMinVersion;
    private int mVersion;

    public interface BlockFileVisitor extends Visitor {
        void visitBlock(Block block) throws Visitor.VisitException;

        void visitBlockInfo(BlockInfo blockInfo) throws Visitor.VisitException;

        void visitFileHeader(char c, int i, int i2) throws Visitor.VisitException;
    }

    private BlockFileReader(boolean memoryMapBlocks) {
        this.mMemoryMapBlocks = memoryMapBlocks;
    }

    private void setRequiredMagic(char magic) {
        this.mRequiredMagic = Character.valueOf(magic);
    }

    private void setRequiredMinVersion(int requiredMinVersion) {
        this.mRequiredMinVersion = Integer.valueOf(requiredMinVersion);
    }

    public static BlockFileReader open(boolean memoryMapBlocks, File file, char requiredMagic, int requiredMinVersion) throws IOException {
        BlockFileReader reader = new BlockFileReader(memoryMapBlocks);
        reader.setRequiredMagic(requiredMagic);
        reader.setRequiredMinVersion(requiredMinVersion);
        reader.open(file);
        return reader;
    }

    public static BlockFileReader open(boolean memoryMapBlocks, File file) throws IOException {
        BlockFileReader reader = new BlockFileReader(memoryMapBlocks);
        reader.open(file);
        return reader;
    }

    private void open(File file) throws IOException {
        TypedInputStream tis = new TypedInputStream(new FileInputStream(file));
        try {
            this.mMagic = tis.readChar();
            if (this.mRequiredMagic != null && this.mMagic != this.mRequiredMagic.charValue()) {
                throw new IOException("Bad magic: expected " + Integer.toHexString(this.mMagic) + " but was " + Integer.toHexString(this.mMagic));
            }
            this.mVersion = tis.readInt();
            if (this.mRequiredMinVersion != null && this.mVersion < this.mRequiredMinVersion.intValue()) {
                throw new IOException("Bad version: " + this.mVersion + ", reader requires at least " + this.mRequiredMinVersion);
            }
            tis.skipBytes(10);
            int blockCount = tis.readInt();
            this.mBlockInfos = new BlockInfo[blockCount];
            for (int i = 0; i < blockCount; i++) {
                int blockInfoSize = tis.readInt();
                if (blockInfoSize < 25) {
                    throw new IOException("Minimum block info size:25");
                }
                int blockType = tis.readInt();
                long blockStartByteOffset = tis.readLong();
                long blockDataSizeBytes = tis.readLong();
                byte[] extraBytes = tis.readTinyVarByteArray();
                this.mBlockInfos[i] = new BlockInfo(i, blockType, blockStartByteOffset, blockDataSizeBytes, extraBytes);
            }
            tis.close();
            this.mFileChannel = FileChannel.open(file.toPath(), new OpenOption[0]);
        } catch (Throwable th) {
            try {
                tis.close();
                throw th;
            } catch (Throwable th2) {
                th.addSuppressed(th2);
                throw th;
            }
        }
    }

    @Override // java.lang.AutoCloseable
    public void close() throws IOException {
        this.mFileChannel.close();
    }

    public BlockInfo getBlockInfo(int blockId) {
        checkFileOpen();
        return this.mBlockInfos[blockId];
    }

    public Block getBlock(int blockId) throws IOException {
        ByteBuffer allBlockBuffer;
        checkFileOpen();
        BlockInfo blockInfo = this.mBlockInfos[blockId];
        if (blockInfo.getBlockSizeBytes() == 0) {
            return new Block(blockId, blockInfo.getType(), EMPTY_BYTE_BUFFER);
        }
        if (this.mMemoryMapBlocks) {
            allBlockBuffer = this.mFileChannel.map(FileChannel.MapMode.READ_ONLY, blockInfo.getBlockStartByteOffset(), blockInfo.getBlockSizeBytes());
            if (allBlockBuffer.order() != ByteOrder.BIG_ENDIAN) {
                throw new IllegalStateException("Byte order must be BIG_ENDIAN");
            }
        } else {
            long blockSizeBytesLong = blockInfo.getBlockSizeBytes();
            if (blockSizeBytesLong > 2147483647L) {
                throw new IOException("Block too large to read into memory. Try mapping instead.");
            }
            int blockSizeBytes = (int) blockSizeBytesLong;
            ByteBuffer allBlockBuffer2 = ByteBuffer.allocate(blockSizeBytes);
            this.mFileChannel.position(blockInfo.getBlockStartByteOffset());
            int bytesRead = this.mFileChannel.read(allBlockBuffer2);
            if (bytesRead != blockSizeBytes) {
                throw new IllegalStateException("Unable to read " + blockSizeBytes + ", only read" + bytesRead);
            }
            allBlockBuffer2.rewind();
            allBlockBuffer = allBlockBuffer2.asReadOnlyBuffer();
        }
        int actualId = allBlockBuffer.getInt();
        if (actualId != blockId) {
            throw new IllegalStateException("Expected id=" + blockId + ", but was " + actualId);
        }
        int actualType = allBlockBuffer.getInt();
        if (actualType != blockInfo.getType()) {
            throw new IllegalStateException("Expected type=" + blockInfo.getType() + ", but was " + actualType);
        }
        ByteBuffer blockDataBytes = allBlockBuffer.slice();
        return new Block(actualId, actualType, blockDataBytes);
    }

    public int getBlockCount() {
        checkFileOpen();
        return this.mBlockInfos.length;
    }

    public void visit(BlockFileVisitor visitor) throws Visitor.VisitException {
        checkFileOpen();
        try {
            visitor.begin();
            visitor.visitFileHeader(this.mMagic, this.mVersion, this.mBlockInfos.length);
            for (int i = 0; i < this.mBlockInfos.length; i++) {
                visitor.visitBlockInfo(this.mBlockInfos[i]);
            }
            for (int i2 = 0; i2 < getBlockCount(); i2++) {
                try {
                    visitor.visitBlock(getBlock(i2));
                } catch (IOException e) {
                    throw new Visitor.VisitException(e);
                }
            }
        } finally {
            visitor.end();
        }
    }

    private void checkFileOpen() {
        if (!this.mFileChannel.isOpen()) {
            throw new IllegalStateException("BlockFile is closed.");
        }
    }
}
