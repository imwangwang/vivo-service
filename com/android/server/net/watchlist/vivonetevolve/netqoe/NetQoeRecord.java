package com.android.server.net.watchlist.vivonetevolve.netqoe;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NetQoeRecord {
    private static String LOG_TAG = "VNE-NQRecord";
    public static final int QOE_EVENT_HANDSHAKE = 1;
    public static final int QOE_EVENT_NONE = 0;
    public static final int QOE_EVENT_RCVOOO = 4;
    public static final int QOE_EVENT_RETRANS = 3;
    public static final int QOE_EVENT_RTTESTI = 2;
    private int mQoeEvent = 0;
    private int mCurRTT = 0;
    private int mMinRTT = 0;
    private int mSmtRTT = 0;
    private int mMedRTT = 0;
    private int mSndWnd = 0;
    private int mRcvWnd = 0;
    private int mPackOut = 0;
    private long mByteOut = 0;
    private int mPackRtx = 0;
    private long mByteRtx = 0;
    private int mPackIn = 0;
    private long mByteIn = 0;
    private int mDupAck = 0;
    private int mOooSeg = 0;

    public void setQoeEvent(int qoeEvent) {
        this.mQoeEvent = qoeEvent;
    }

    public int getQoeEvent() {
        return this.mQoeEvent;
    }

    public void setCurRTT(int curRTT) {
        this.mCurRTT = curRTT;
    }

    public int getCurRtt() {
        return this.mCurRTT;
    }

    public void setMinRTT(int minRTT) {
        this.mMinRTT = minRTT;
    }

    public int getMinRtt() {
        return this.mMinRTT;
    }

    public void setSmtRTT(int smtRTT) {
        this.mSmtRTT = smtRTT;
    }

    public int getSmtRtt() {
        return this.mSmtRTT;
    }

    public void setMedRTT(int medRTT) {
        this.mMedRTT = medRTT;
    }

    public int getMedRTT() {
        return this.mMedRTT;
    }

    public void setSndWnd(int sndWnd) {
        this.mSndWnd = sndWnd;
    }

    public int getSndWnd() {
        return this.mSndWnd;
    }

    public void setRcvWnd(int rcvWnd) {
        this.mRcvWnd = rcvWnd;
    }

    public int getRcvWnd() {
        return this.mRcvWnd;
    }

    public void setPackOut(int packOut) {
        this.mPackOut = packOut;
    }

    public int getPackOut() {
        return this.mPackOut;
    }

    public void setByteOut(long byteOut) {
        this.mByteOut = byteOut;
    }

    public long getByteOut() {
        return this.mByteOut;
    }

    public void setPackRtx(int packRtx) {
        this.mPackRtx = packRtx;
    }

    public int getPackRtx() {
        return this.mPackRtx;
    }

    public void setByteRtx(long byteRtx) {
        this.mByteRtx = byteRtx;
    }

    public long getByteRtx() {
        return this.mByteRtx;
    }

    public void setPackIn(int packIn) {
        this.mPackIn = packIn;
    }

    public int getPackIn() {
        return this.mPackIn;
    }

    public void setByteIn(long byteIn) {
        this.mByteIn = byteIn;
    }

    public long getByteIn() {
        return this.mByteIn;
    }

    public void setDupAck(int dupAck) {
        this.mDupAck = dupAck;
    }

    public int getDupAck() {
        return this.mDupAck;
    }

    public void setOooSeg(int oooSeg) {
        this.mOooSeg = oooSeg;
    }

    public int getOooSeg() {
        return this.mOooSeg;
    }

    public static int getContentLen() {
        int contentLen = 0 + 4;
        return contentLen + 16 + 8 + 12 + 12 + 12 + 8;
    }

    public boolean readContentFrom(ByteBuffer byteBuffer) {
        if (byteBuffer != null) {
            try {
                if (byteBuffer.remaining() >= getContentLen()) {
                    byteBuffer.order(ByteOrder.nativeOrder());
                    this.mQoeEvent = byteBuffer.getInt();
                    this.mCurRTT = byteBuffer.getInt();
                    this.mMinRTT = byteBuffer.getInt();
                    this.mSmtRTT = byteBuffer.getInt();
                    this.mMedRTT = byteBuffer.getInt();
                    this.mSndWnd = byteBuffer.getInt();
                    this.mRcvWnd = byteBuffer.getInt();
                    this.mPackOut = byteBuffer.getInt();
                    this.mByteOut = ((byteBuffer.getInt() << 32) & (-4294967296L)) | (byteBuffer.getInt() & 4294967295L);
                    this.mPackRtx = byteBuffer.getInt();
                    this.mByteRtx = ((byteBuffer.getInt() << 32) & (-4294967296L)) | (byteBuffer.getInt() & 4294967295L);
                    this.mPackIn = byteBuffer.getInt();
                    this.mByteIn = ((byteBuffer.getInt() << 32) & (-4294967296L)) | (byteBuffer.getInt() & 4294967295L);
                    this.mDupAck = byteBuffer.getInt();
                    this.mOooSeg = byteBuffer.getInt();
                    return true;
                }
                return false;
            } catch (Exception e) {
                logd("readContentFrom " + e.getMessage());
                return false;
            }
        }
        return false;
    }

    public boolean writeContentTo(ByteBuffer byteBuffer) {
        if (byteBuffer == null || byteBuffer.remaining() < getContentLen()) {
            return false;
        }
        try {
            byteBuffer.order(ByteOrder.nativeOrder());
            byteBuffer.putInt(this.mQoeEvent);
            byteBuffer.putInt(this.mCurRTT);
            byteBuffer.putInt(this.mMinRTT);
            byteBuffer.putInt(this.mSmtRTT);
            byteBuffer.putInt(this.mMedRTT);
            byteBuffer.putInt(this.mSndWnd);
            byteBuffer.putInt(this.mRcvWnd);
            byteBuffer.putInt(this.mPackOut);
            byteBuffer.putInt((int) ((this.mByteOut >> 32) & 4294967295L));
            byteBuffer.putInt((int) (this.mByteOut & 4294967295L));
            byteBuffer.putInt(this.mPackRtx);
            byteBuffer.putInt((int) ((this.mByteRtx >> 32) & 4294967295L));
            byteBuffer.putInt((int) (this.mByteRtx & 4294967295L));
            byteBuffer.putInt(this.mPackIn);
            byteBuffer.putInt((int) ((this.mByteIn >> 32) & 4294967295L));
            byteBuffer.putInt((int) (this.mByteIn & 4294967295L));
            byteBuffer.putInt(this.mDupAck);
            byteBuffer.putInt(this.mOooSeg);
            return true;
        } catch (Exception e) {
            logd("writeContentTo " + e.getMessage());
            return false;
        }
    }

    /* renamed from: clone, reason: merged with bridge method [inline-methods] */
    public NetQoeRecord m2880clone() {
        NetQoeRecord cloneRecord = new NetQoeRecord();
        cloneRecord.setQoeEvent(this.mQoeEvent);
        cloneRecord.setCurRTT(this.mCurRTT);
        cloneRecord.setMinRTT(this.mMinRTT);
        cloneRecord.setSmtRTT(this.mSmtRTT);
        cloneRecord.setMedRTT(this.mMedRTT);
        cloneRecord.setSndWnd(this.mSndWnd);
        cloneRecord.setRcvWnd(this.mRcvWnd);
        cloneRecord.setPackOut(this.mPackOut);
        cloneRecord.setByteOut(this.mByteOut);
        cloneRecord.setPackRtx(this.mPackRtx);
        cloneRecord.setByteRtx(this.mByteRtx);
        cloneRecord.setPackIn(this.mPackIn);
        cloneRecord.setByteIn(this.mByteIn);
        cloneRecord.setDupAck(this.mDupAck);
        cloneRecord.setOooSeg(this.mOooSeg);
        return cloneRecord;
    }

    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("QE(").append(this.mQoeEvent).append("),").append("CR(").append(this.mCurRTT).append("),").append("MR(").append(this.mMinRTT).append("),").append("SR(").append(this.mSmtRTT).append("),").append("MR(").append(this.mMedRTT).append("),").append("SW(").append(this.mSndWnd).append("),").append("RW(").append(this.mRcvWnd).append("),").append("PO(").append(this.mPackOut).append("),").append("BO(").append(this.mByteOut).append("),").append("PR(").append(this.mPackRtx).append("),").append("BR(").append(this.mByteRtx).append("),").append("PI(").append(this.mPackIn).append("),").append("BI(").append(this.mByteIn).append("),").append("DA(").append(this.mDupAck).append("),").append("OS(").append(this.mOooSeg).append(")");
        return sb.toString();
    }

    protected void logd(String logStr) {
        VSlog.d(LOG_TAG, logStr);
    }
}
