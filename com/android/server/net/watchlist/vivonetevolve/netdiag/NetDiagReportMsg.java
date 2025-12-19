package com.android.server.net.watchlist.vivonetevolve.netdiag;

import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NetDiagReportMsg extends VivoNetEvolveMsg {
    private static String LOG_TAG = "VNE-NDRMsg";
    public static int DIAG_TYPE_SOCK_DESTROY = 0;
    public static int DIAG_TYPE_SOCK_ACTIVE = 1;
    public static int DIAG_TYPE_HANDSHAKE = 2;
    public static int DIAG_TYPE_RTTESTI = 3;
    public static int DIAG_TYPE_RETRANS = 4;
    public static int DIAG_TYPE_RCVOOO = 5;
    public static int DIAG_TYPE_MAX = 5;
    private int mUid = -1;
    private int mNid = -1;
    private short mDiagType = -1;
    private short mInetFamily = -1;
    private int[] mSrcAddr = null;
    private int[] mDstAddr = null;
    private short mSrcPort = -1;
    private short mDstPort = -1;
    private int mRttMin = -1;
    private int mRttAve = -1;
    private int mRttVar = -1;
    private int mRttRcv = -1;
    private int mSegOut = -1;
    private int mPackLost = -1;
    private int mPackRetrans = -1;
    private int mReordSeen = -1;
    private int mSegIn = -1;
    private int mPackRcvOoo = -1;
    private long mByteSent = -1;
    private long mByteRetrans = -1;

    public void setUid(int uid) {
        this.mUid = uid;
    }

    public int getUid() {
        return this.mUid;
    }

    public void setNid(int nid) {
        this.mNid = nid;
    }

    public int getNid() {
        return this.mNid;
    }

    public void setDiagType(short diagType) {
        this.mDiagType = diagType;
    }

    public short getDiagType() {
        return this.mDiagType;
    }

    public void setInetFamily(short inetFamily) {
        this.mInetFamily = inetFamily;
    }

    public short getInetFamily() {
        return this.mInetFamily;
    }

    public void setSrcAddr(int[] srcAddr) {
        this.mSrcAddr = srcAddr;
    }

    public int[] getSrcAddr() {
        return this.mSrcAddr;
    }

    public void setDstAddr(int[] dstAddr) {
        this.mDstAddr = dstAddr;
    }

    public int[] getDstAddr() {
        return this.mDstAddr;
    }

    public void setSrcPort(short srcPort) {
        this.mSrcPort = srcPort;
    }

    public short getSrcPort() {
        return this.mSrcPort;
    }

    public void setDstPort(short dstPort) {
        this.mDstPort = dstPort;
    }

    public short getDstPort() {
        return this.mDstPort;
    }

    public void setRttMin(int rttMin) {
        this.mRttMin = rttMin;
    }

    public int getRttMin() {
        return this.mRttMin;
    }

    public void setRttAve(int rttAve) {
        this.mRttAve = rttAve;
    }

    public int getRttAve() {
        return this.mRttAve;
    }

    public void setRttVar(int rttVar) {
        this.mRttVar = rttVar;
    }

    public int getRttVar() {
        return this.mRttVar;
    }

    public void setRttRcv(int rttRcv) {
        this.mRttRcv = rttRcv;
    }

    public int getRttRcv() {
        return this.mRttRcv;
    }

    public void setSegOut(int segOut) {
        this.mSegOut = segOut;
    }

    public int getSegOut() {
        return this.mSegOut;
    }

    public void setPackLost(int packLost) {
        this.mPackLost = packLost;
    }

    public int getPackLost() {
        return this.mPackLost;
    }

    public void setPackRetrans(int packRetrans) {
        this.mPackRetrans = packRetrans;
    }

    public int getPackRetrans() {
        return this.mPackRetrans;
    }

    public void setReordSeen(int reordSeen) {
        this.mReordSeen = reordSeen;
    }

    public int getReordSeen() {
        return this.mReordSeen;
    }

    public void setSegIn(int segIn) {
        this.mSegIn = segIn;
    }

    public int getSegIn() {
        return this.mSegIn;
    }

    public void setPackRcvOoo(int packRcvOoo) {
        this.mPackRcvOoo = packRcvOoo;
    }

    public int getPackRcvOoo() {
        return this.mPackRcvOoo;
    }

    public void setByteSent(long byteSent) {
        this.mByteSent = byteSent;
    }

    public long getByteSent() {
        return this.mByteSent;
    }

    public void setByteRetrans(long byteRetrans) {
        this.mByteRetrans = byteRetrans;
    }

    public long getByteRetrans() {
        return this.mByteRetrans;
    }

    public NetDiagSock getNetDiagSock() {
        NetDiagSock sock = new NetDiagSock();
        sock.setInetFamily(this.mInetFamily);
        sock.setSrcPort(this.mSrcPort);
        sock.setDstPort(this.mDstPort);
        sock.setSrcAddr(this.mSrcAddr);
        sock.setDstAddr(this.mDstAddr);
        return sock;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public int getContentLen() {
        int contentLen = 0 + 4;
        return contentLen + 8 + 2 + 2 + 32 + 4 + 16 + 16 + 8 + 16;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    /* renamed from: clone */
    public VivoNetEvolveMsg mo2849clone() {
        NetDiagReportMsg cloneMsg = new NetDiagReportMsg();
        cloneMsg.setMsgId(4);
        cloneMsg.setUid(this.mUid);
        cloneMsg.setNid(this.mNid);
        cloneMsg.setDiagType(this.mDiagType);
        cloneMsg.setInetFamily(this.mInetFamily);
        cloneMsg.setSrcAddr(this.mSrcAddr);
        cloneMsg.setDstAddr(this.mDstAddr);
        cloneMsg.setSrcPort(this.mSrcPort);
        cloneMsg.setDstPort(this.mDstPort);
        cloneMsg.setRttMin(this.mRttMin);
        cloneMsg.setRttAve(this.mRttAve);
        cloneMsg.setRttVar(this.mRttVar);
        cloneMsg.setRttRcv(this.mRttRcv);
        cloneMsg.setSegOut(this.mSegOut);
        cloneMsg.setPackLost(this.mPackLost);
        cloneMsg.setPackRetrans(this.mPackRetrans);
        cloneMsg.setReordSeen(this.mReordSeen);
        cloneMsg.setSegIn(this.mSegIn);
        cloneMsg.setPackRcvOoo(this.mPackRcvOoo);
        cloneMsg.setByteSent(this.mByteSent);
        cloneMsg.setByteRetrans(this.mByteRetrans);
        return cloneMsg;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public boolean readContentFrom(ByteBuffer byteBuffer) {
        if (byteBuffer != null) {
            try {
                if (byteBuffer.remaining() > 0) {
                    byteBuffer.order(ByteOrder.nativeOrder());
                    this.mUid = byteBuffer.getInt();
                    this.mNid = byteBuffer.getInt();
                    this.mDiagType = byteBuffer.getShort();
                    this.mInetFamily = byteBuffer.getShort();
                    int[] srcAddr = new int[4];
                    for (int i = 0; i < 4; i++) {
                        srcAddr[i] = byteBuffer.getInt();
                    }
                    this.mSrcAddr = srcAddr;
                    int[] dstAddr = new int[4];
                    for (int i2 = 0; i2 < 4; i2++) {
                        dstAddr[i2] = byteBuffer.getInt();
                    }
                    this.mDstAddr = dstAddr;
                    this.mSrcPort = byteBuffer.getShort();
                    this.mDstPort = byteBuffer.getShort();
                    this.mRttMin = byteBuffer.getInt();
                    this.mRttAve = byteBuffer.getInt();
                    this.mRttVar = byteBuffer.getInt();
                    this.mRttRcv = byteBuffer.getInt();
                    this.mSegOut = byteBuffer.getInt();
                    this.mPackLost = byteBuffer.getInt();
                    this.mPackRetrans = byteBuffer.getInt();
                    this.mReordSeen = byteBuffer.getInt();
                    this.mSegIn = byteBuffer.getInt();
                    this.mPackRcvOoo = byteBuffer.getInt();
                    this.mByteSent = ((byteBuffer.getInt() << 32) & (-4294967296L)) | (byteBuffer.getInt() & 4294967295L);
                    this.mByteRetrans = ((byteBuffer.getInt() << 32) & (-4294967296L)) | (byteBuffer.getInt() & 4294967295L);
                    return true;
                }
                return false;
            } catch (Exception e) {
                logd("readContentFrom" + e.getMessage());
                return false;
            }
        }
        return false;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public boolean writeContentTo(ByteBuffer byteBuffer) {
        if (byteBuffer == null || byteBuffer.remaining() < getContentLen()) {
            return false;
        }
        try {
            byteBuffer.order(ByteOrder.nativeOrder());
            byteBuffer.putInt(this.mUid);
            byteBuffer.putInt(this.mNid);
            byteBuffer.putShort(this.mDiagType);
            byteBuffer.putShort(this.mInetFamily);
            for (int i = 0; i < 4; i++) {
                byteBuffer.putInt(this.mSrcAddr[i]);
            }
            for (int i2 = 0; i2 < 4; i2++) {
                byteBuffer.putInt(this.mDstAddr[i2]);
            }
            byteBuffer.putShort(this.mSrcPort);
            byteBuffer.putShort(this.mDstPort);
            byteBuffer.putInt(this.mRttMin);
            byteBuffer.putInt(this.mRttAve);
            byteBuffer.putInt(this.mRttVar);
            byteBuffer.putInt(this.mRttRcv);
            byteBuffer.putInt(this.mSegOut);
            byteBuffer.putInt(this.mPackLost);
            byteBuffer.putInt(this.mPackRetrans);
            byteBuffer.putInt(this.mReordSeen);
            byteBuffer.putInt(this.mSegIn);
            byteBuffer.putInt(this.mPackRcvOoo);
            byteBuffer.putInt((int) ((this.mByteSent >> 32) & 4294967295L));
            byteBuffer.putInt((int) (this.mByteSent & 4294967295L));
            byteBuffer.putInt((int) ((this.mByteRetrans >> 32) & 4294967295L));
            byteBuffer.putInt((int) (this.mByteRetrans & 4294967295L));
            return true;
        } catch (Exception e) {
            logd("writeContentTo" + e.getMessage());
            return false;
        }
    }

    public String toString() {
        return "[Uid = " + this.mUid + ", Nid = " + this.mNid + ", DiagType = " + ((int) this.mDiagType) + ", InetFamily = " + ((int) this.mInetFamily) + ", SrcPort = " + (this.mSrcPort & 65535) + ", DstPort = " + (this.mDstPort & 65535) + ", RttMin = " + this.mRttMin + ", RttAve = " + this.mRttAve + ", RttVar = " + this.mRttVar + ", RttRcv = " + this.mRttRcv + ", SegOut = " + this.mSegOut + ", PackLost = " + this.mPackLost + ", PackRetrans = " + this.mPackRetrans + ", ReordSeen = " + this.mReordSeen + ", SegIn = " + this.mSegIn + ", PackRcvOoo = " + this.mPackRcvOoo + ", ByteSent = " + this.mByteSent + ", ByteRetrans = " + this.mByteRetrans + "]";
    }

    public static class Factory extends VivoNetEvolveMsgFactory {
        @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory
        public VivoNetEvolveMsg buildNewInstance() {
            NetDiagReportMsg msg = new NetDiagReportMsg();
            msg.setMsgId(4);
            return msg;
        }
    }

    protected void logd(String logStr) {
        VSlog.d(LOG_TAG, logStr);
    }
}
