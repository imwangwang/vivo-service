package vendor.vivoservices.x.com.android.net.module.util.netlink.xfrm;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import vendor.vivoservices.x.com.android.net.module.util.Struct;

/* loaded from: classes2.dex */
public class StructXfrmReplayStateEsn {
    private static final int XFRMA_REPLAY_ESN_BMP_LEN_MAX = 128;
    private final byte[] mBitmap;
    private final StructXfrmReplayStateEsnWithoutBitmap mWithoutBitmap;

    private StructXfrmReplayStateEsn(StructXfrmReplayStateEsnWithoutBitmap withoutBitmap, byte[] bitmap) {
        this.mWithoutBitmap = withoutBitmap;
        this.mBitmap = bitmap;
        validate();
    }

    public StructXfrmReplayStateEsn(long bmpLen, long oSeq, long seq, long oSeqHi, long seqHi, long replayWindow, byte[] bitmap) {
        this.mWithoutBitmap = new StructXfrmReplayStateEsnWithoutBitmap(bmpLen, oSeq, seq, oSeqHi, seqHi, replayWindow);
        this.mBitmap = (byte[]) bitmap.clone();
        validate();
    }

    private void validate() {
        if (this.mWithoutBitmap.mBmpLenInBytes != this.mBitmap.length) {
            throw new IllegalArgumentException("mWithoutBitmap.mBmpLenInBytes not aligned with bitmap. mWithoutBitmap.mBmpLenInBytes: " + this.mWithoutBitmap.mBmpLenInBytes + " bitmap.length " + this.mBitmap.length);
        }
    }

    public static StructXfrmReplayStateEsn parse(ByteBuffer buf) {
        StructXfrmReplayStateEsnWithoutBitmap withoutBitmap = (StructXfrmReplayStateEsnWithoutBitmap) Struct.parse(StructXfrmReplayStateEsnWithoutBitmap.class, buf);
        if (withoutBitmap == null) {
            return null;
        }
        byte[] bitmap = new byte[withoutBitmap.mBmpLenInBytes];
        buf.get(bitmap);
        return new StructXfrmReplayStateEsn(withoutBitmap, bitmap);
    }

    public void writeToByteBuffer(ByteBuffer buf) {
        this.mWithoutBitmap.writeToByteBuffer(buf);
        buf.put(this.mBitmap);
    }

    public int getStructSize() {
        return this.mBitmap.length + 24;
    }

    public byte[] getBitmap() {
        return (byte[]) this.mBitmap.clone();
    }

    public long getBmpLen() {
        return this.mWithoutBitmap.bmpLen;
    }

    public long getReplayWindow() {
        return this.mWithoutBitmap.replayWindow;
    }

    public long getTxSequenceNumber() {
        return getSequenceNumber(this.mWithoutBitmap.oSeqHi, this.mWithoutBitmap.oSeq);
    }

    public long getRxSequenceNumber() {
        return getSequenceNumber(this.mWithoutBitmap.seqHi, this.mWithoutBitmap.seq);
    }

    static long getSequenceNumber(long hi, long low) {
        ByteBuffer buffer = ByteBuffer.allocate(8);
        buffer.order(ByteOrder.BIG_ENDIAN);
        buffer.putInt((int) hi).putInt((int) low);
        buffer.rewind();
        return buffer.getLong();
    }

    public static class StructXfrmReplayStateEsnWithoutBitmap extends Struct {
        public static final int STRUCT_SIZE = 24;

        @Struct.Field(order = 0, type = Struct.Type.U32)
        public final long bmpLen;

        @Struct.Computed
        private final int mBmpLenInBytes;

        @Struct.Field(order = 1, type = Struct.Type.U32)
        public final long oSeq;

        @Struct.Field(order = 3, type = Struct.Type.U32)
        public final long oSeqHi;

        @Struct.Field(order = 5, type = Struct.Type.U32)
        public final long replayWindow;

        @Struct.Field(order = 2, type = Struct.Type.U32)
        public final long seq;

        @Struct.Field(order = 4, type = Struct.Type.U32)
        public final long seqHi;

        public StructXfrmReplayStateEsnWithoutBitmap(long bmpLen, long oSeq, long seq, long oSeqHi, long seqHi, long replayWindow) {
            this.bmpLen = bmpLen;
            this.oSeq = oSeq;
            this.seq = seq;
            this.oSeqHi = oSeqHi;
            this.seqHi = seqHi;
            this.replayWindow = replayWindow;
            if (bmpLen > 128) {
                throw new IllegalArgumentException("Invalid bmpLen " + bmpLen);
            }
            if (4 * bmpLen * 8 == replayWindow) {
                this.mBmpLenInBytes = ((int) bmpLen) * 4;
                return;
            }
            throw new IllegalArgumentException("bmpLen not aligned with replayWindow. bmpLen: " + bmpLen + " replayWindow " + replayWindow);
        }
    }
}
