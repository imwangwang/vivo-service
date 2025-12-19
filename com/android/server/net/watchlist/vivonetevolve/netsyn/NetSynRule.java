package com.android.server.net.watchlist.vivonetevolve.netsyn;

import android.text.TextUtils;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Objects;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NetSynRule {
    private static String LOG_TAG = "VNE-NSRule";
    private static final int NAME_LEN = 16;
    private static final int NET_SYN_COND_MAX_LEN = 32;
    public static final int NET_SYN_MATCH_TYPE_THREAD_NAME = 1;
    public static final int UNLIMITED_UID = 268435455;
    private int mUid = -1;
    private int mRtoMs = -1;
    private int mRetries = -1;
    private int mType = -1;
    private String mCondPName = "";
    private String mCondTName = "";

    public void setUid(int uid) {
        this.mUid = uid;
    }

    public int getUid() {
        return this.mUid;
    }

    public void setRtoMs(int rtoMs) {
        this.mRtoMs = rtoMs;
    }

    public int getRtoMs() {
        return this.mRtoMs;
    }

    public void setRetries(int retries) {
        this.mRetries = retries;
    }

    public int getRetries() {
        return this.mRetries;
    }

    public void setType(int type) {
        this.mType = type;
    }

    public int getType() {
        return this.mType;
    }

    public void setCondPName(String condPName) {
        this.mCondPName = condPName;
    }

    public String getCondPName() {
        return this.mCondPName;
    }

    public void setCondTName(String condTName) {
        this.mCondTName = condTName;
    }

    public String getCondTName() {
        return this.mCondTName;
    }

    public static int getContentLen() {
        int contentLen = 0 + 4;
        return contentLen + 4 + 4 + 4 + 32;
    }

    /* renamed from: clone, reason: merged with bridge method [inline-methods] */
    public NetSynRule m2967clone() {
        NetSynRule cloneRule = new NetSynRule();
        cloneRule.setUid(this.mUid);
        cloneRule.setRtoMs(this.mRtoMs);
        cloneRule.setRetries(this.mRetries);
        cloneRule.setType(this.mType);
        if (1 == this.mType) {
            cloneRule.setCondPName(this.mCondPName);
            cloneRule.setCondTName(this.mCondTName);
        }
        return cloneRule;
    }

    public boolean readContentFrom(ByteBuffer byteBuffer) {
        if (byteBuffer != null) {
            try {
                if (byteBuffer.remaining() >= getContentLen()) {
                    byteBuffer.order(ByteOrder.nativeOrder());
                    this.mUid = byteBuffer.getInt();
                    this.mRtoMs = byteBuffer.getInt();
                    this.mRetries = byteBuffer.getInt();
                    this.mType = byteBuffer.getInt();
                    if (1 == this.mType) {
                        byte[] pNameBytes = new byte[16];
                        byteBuffer.get(pNameBytes, 0, 16);
                        StringBuilder pNameBuilder = new StringBuilder();
                        for (int i = 0; i < pNameBytes.length && pNameBytes[i] != 0; i++) {
                            pNameBuilder.append((char) pNameBytes[i]);
                        }
                        this.mCondPName = pNameBuilder.toString();
                        byte[] tNameBytes = new byte[16];
                        byteBuffer.get(tNameBytes, 0, 16);
                        StringBuilder tNameBuilder = new StringBuilder();
                        for (int i2 = 0; i2 < tNameBytes.length && tNameBytes[i2] != 0; i2++) {
                            tNameBuilder.append((char) tNameBytes[i2]);
                        }
                        this.mCondTName = tNameBuilder.toString();
                    }
                    return true;
                }
            } catch (Exception e) {
                logd("readContentFrom " + e.getMessage());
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
            byteBuffer.putInt(this.mUid);
            byteBuffer.putInt(this.mRtoMs);
            byteBuffer.putInt(this.mRetries);
            byteBuffer.putInt(this.mType);
            if (1 == this.mType) {
                byte[] pNameBytes = new byte[16];
                for (int i = 0; i < 16; i++) {
                    if (!TextUtils.isEmpty(this.mCondPName) && i < this.mCondPName.length()) {
                        pNameBytes[i] = (byte) this.mCondPName.charAt(i);
                    } else {
                        pNameBytes[i] = 0;
                    }
                }
                byteBuffer.put(pNameBytes);
                byte[] tNameBytes = new byte[16];
                for (int i2 = 0; i2 < 16; i2++) {
                    if (!TextUtils.isEmpty(this.mCondTName) && i2 < this.mCondTName.length()) {
                        tNameBytes[i2] = (byte) this.mCondTName.charAt(i2);
                    } else {
                        tNameBytes[i2] = 0;
                    }
                }
                byteBuffer.put(tNameBytes);
            }
            return true;
        } catch (Exception e) {
            logd("writeContentTo " + e.getMessage());
            return false;
        }
    }

    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("U(").append(this.mUid).append("),").append("T(").append(this.mRtoMs).append("),").append("R(").append(this.mRetries).append("),").append("T(").append(this.mType).append("),");
        if (1 == this.mType) {
            sb.append("C(").append(this.mCondPName).append(" <-> ").append(this.mCondTName).append(")");
        }
        return sb.toString();
    }

    public int hashCode() {
        int result = (((((((1 * 31) + Objects.hash(Integer.valueOf(this.mUid))) * 31) + Objects.hash(Integer.valueOf(this.mRtoMs))) * 31) + Objects.hash(Integer.valueOf(this.mRetries))) * 31) + Objects.hash(Integer.valueOf(this.mType));
        if (1 == this.mType) {
            return (((result * 31) + Objects.hash(this.mCondPName)) * 31) + Objects.hash(this.mCondTName);
        }
        return result;
    }

    public boolean equals(Object o) {
        if (o == null || !(o instanceof NetSynRule)) {
            return false;
        }
        NetSynRule e = (NetSynRule) o;
        if (this.mUid != e.mUid || this.mRtoMs != e.mRtoMs || this.mRetries != e.mRetries || this.mType != e.mType) {
            return false;
        }
        if (1 == this.mType) {
            if ((this.mCondPName != null && e.mCondPName == null) || (this.mCondPName == null && e.mCondPName != null)) {
                return false;
            }
            if (this.mCondPName != null && e.mCondPName != null && !TextUtils.equals(this.mCondPName, e.mCondPName)) {
                return false;
            }
            if ((this.mCondTName != null && e.mCondTName == null) || (this.mCondTName == null && e.mCondTName != null)) {
                return false;
            }
            if (this.mCondTName != null && e.mCondTName != null && !TextUtils.equals(this.mCondTName, e.mCondTName)) {
                return false;
            }
        }
        return true;
    }

    protected void logd(String logStr) {
        VSlog.d(LOG_TAG, logStr);
    }
}
