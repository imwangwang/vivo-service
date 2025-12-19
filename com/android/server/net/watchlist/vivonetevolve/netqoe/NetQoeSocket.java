package com.android.server.net.watchlist.vivonetevolve.netqoe;

import android.text.TextUtils;
import com.android.server.display.common.config.LcmContext;
import com.android.server.multilandswin.config.VivoMultiLandsAppConfig;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.server.pem.usage.URMessenger;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Objects;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NetQoeSocket {
    public static final int DST_ADDR_TYPE_GLOBAL = 1;
    public static final int DST_ADDR_TYPE_LOCAL = 3;
    public static final int DST_ADDR_TYPE_LOOP = 2;
    public static final int DST_ADDR_TYPE_UNINTED = 0;
    public static final int DST_ADDR_TYPE_UNKNOWN = -1;
    private static String LOG_TAG = "VNE-NQSocket";
    private static final int NAME_LEN = 16;
    public static final int SOCKET_FAMILY_INET = 2;
    public static final int SOCKET_FAMILY_INET6 = 10;
    public static final int SOCKET_PROTOCOL_TCP = 6;
    public static final int SOCKET_PROTOCOL_UDP = 17;
    private int mUid = -1;
    private int mNid = -1;
    private String mPName = "";
    private String mTName = "";
    private int mQoeFlag = 0;
    private short mFamily = -1;
    private short mProtocol = -1;
    private int[] mSrcAddr = null;
    private int[] mDstAddr = null;
    private short mSrcPort = 0;
    private short mDstPort = 0;
    private int mDstAddrType = 0;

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

    public void setPName(String pName) {
        this.mPName = pName;
    }

    public String getPName() {
        return this.mPName;
    }

    public void setTName(String tName) {
        this.mTName = tName;
    }

    public String getTName() {
        return this.mTName;
    }

    public void setQoeFlag(int flag) {
        this.mQoeFlag = flag;
    }

    public int getQoeFlag() {
        return this.mQoeFlag;
    }

    public void setFamily(short family) {
        this.mFamily = family;
    }

    public short getFamily() {
        return this.mFamily;
    }

    public void setProtocol(short protocol) {
        this.mProtocol = protocol;
    }

    public short getProtocol() {
        return this.mProtocol;
    }

    public void setSrcAddr(int[] addr) {
        this.mSrcAddr = addr;
    }

    public int[] getSrcAddr() {
        return this.mSrcAddr;
    }

    public void setDstAddr(int[] addr) {
        this.mDstAddr = addr;
    }

    public int[] getDstAddr() {
        return this.mDstAddr;
    }

    public void setSrcPort(short port) {
        this.mSrcPort = port;
    }

    public short getSrcPort() {
        return this.mSrcPort;
    }

    public void setDstPort(short port) {
        this.mDstPort = port;
    }

    public short getDstPort() {
        return this.mDstPort;
    }

    public static int getContentLen() {
        int contentLen = 0 + 8;
        return contentLen + 32 + 4 + 2 + 2 + 32 + 4;
    }

    /* renamed from: clone, reason: merged with bridge method [inline-methods] */
    public NetQoeSocket m2881clone() {
        NetQoeSocket cloneSocket = new NetQoeSocket();
        cloneSocket.setUid(this.mUid);
        cloneSocket.setNid(this.mNid);
        cloneSocket.setPName(this.mPName);
        cloneSocket.setTName(this.mTName);
        cloneSocket.setQoeFlag(this.mQoeFlag);
        cloneSocket.setFamily(this.mFamily);
        cloneSocket.setProtocol(this.mProtocol);
        cloneSocket.setSrcAddr(this.mSrcAddr);
        cloneSocket.setDstAddr(this.mDstAddr);
        cloneSocket.setSrcPort(this.mSrcPort);
        cloneSocket.setDstPort(this.mDstPort);
        return cloneSocket;
    }

    public NetQoeInetAddr getDstAddrInfo() {
        NetQoeInetAddr dstAddrInfo = new NetQoeInetAddr();
        dstAddrInfo.setFamily(this.mFamily);
        dstAddrInfo.setProtocol(this.mProtocol);
        dstAddrInfo.setInetAddr(this.mDstAddr);
        return dstAddrInfo;
    }

    public int getDstAddrType() {
        if (this.mDstAddrType == 0) {
            if (6 == this.mProtocol) {
                if (isDstLoopAddr()) {
                    this.mDstAddrType = 2;
                } else if (isDstLocalAddr()) {
                    this.mDstAddrType = 3;
                } else if (isDstGlobalAddr()) {
                    this.mDstAddrType = 1;
                } else {
                    this.mDstAddrType = -1;
                }
            } else {
                this.mDstAddrType = -1;
            }
        }
        return this.mDstAddrType;
    }

    public boolean isDstLoopAddr() {
        if (this.mDstAddr == null || this.mDstAddr.length != 4) {
            return false;
        }
        if (2 == this.mFamily) {
            if (2130706432 == (this.mDstAddr[0] & VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR)) {
                return true;
            }
        } else if (10 == this.mFamily && -25165824 == (this.mDstAddr[0] & (-4194304))) {
            return true;
        }
        return false;
    }

    public boolean isDstLocalAddr() {
        if (this.mDstAddr == null || this.mDstAddr.length != 4) {
            return false;
        }
        if (2 == this.mFamily || 10 == this.mFamily) {
            return !isDstGlobalAddr();
        }
        return false;
    }

    public boolean isDstGlobalAddr() {
        if (this.mDstAddr == null || this.mDstAddr.length != 4) {
            return false;
        }
        if (2 == this.mFamily) {
            return (this.mDstAddr[0] == 0 || 2130706432 == (this.mDstAddr[0] & VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR) || 167772160 == (this.mDstAddr[0] & VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR) || -1408237568 == (this.mDstAddr[0] & (-1048576)) || -1062731776 == (this.mDstAddr[0] & URMessenger.MSG_MAIN_MASK) || -1442971648 == (this.mDstAddr[0] & URMessenger.MSG_MAIN_MASK) || -1073741312 == (this.mDstAddr[0] & (-256)) || -971898880 == (this.mDstAddr[0] & (-131072))) ? false : true;
        }
        if (10 != this.mFamily || -25165824 == (this.mDstAddr[0] & (-4194304)) || -20971520 == (this.mDstAddr[0] & (-4194304))) {
            return false;
        }
        return ((this.mDstAddr[0] == 0 && this.mDstAddr[1] == 0 && this.mDstAddr[2] == 0 && this.mDstAddr[3] == 0) || 1 == this.mDstAddr[3]) ? false : true;
    }

    public boolean readContentFrom(ByteBuffer byteBuffer) {
        if (byteBuffer != null) {
            try {
                if (byteBuffer.remaining() >= getContentLen()) {
                    byteBuffer.order(ByteOrder.nativeOrder());
                    this.mUid = byteBuffer.getInt();
                    this.mNid = byteBuffer.getInt();
                    byte[] pNameBytes = new byte[16];
                    byteBuffer.get(pNameBytes, 0, 16);
                    StringBuilder pNameBuilder = new StringBuilder();
                    for (int i = 0; i < pNameBytes.length && pNameBytes[i] != 0; i++) {
                        pNameBuilder.append((char) pNameBytes[i]);
                    }
                    this.mPName = pNameBuilder.toString();
                    byte[] tNameBytes = new byte[16];
                    byteBuffer.get(tNameBytes, 0, 16);
                    StringBuilder tNameBuilder = new StringBuilder();
                    for (int i2 = 0; i2 < tNameBytes.length && tNameBytes[i2] != 0; i2++) {
                        tNameBuilder.append((char) tNameBytes[i2]);
                    }
                    this.mTName = tNameBuilder.toString();
                    this.mQoeFlag = byteBuffer.getInt();
                    this.mFamily = byteBuffer.getShort();
                    this.mProtocol = byteBuffer.getShort();
                    byteBuffer.order(ByteOrder.BIG_ENDIAN);
                    int[] srcAddr = new int[4];
                    for (int i3 = 0; i3 < 4; i3++) {
                        srcAddr[i3] = byteBuffer.getInt();
                    }
                    this.mSrcAddr = srcAddr;
                    int[] dstAddr = new int[4];
                    for (int i4 = 0; i4 < 4; i4++) {
                        dstAddr[i4] = byteBuffer.getInt();
                    }
                    this.mDstAddr = dstAddr;
                    byteBuffer.order(ByteOrder.nativeOrder());
                    this.mSrcPort = byteBuffer.getShort();
                    this.mDstPort = byteBuffer.getShort();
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
            byteBuffer.putInt(this.mNid);
            byte[] pNameBytes = new byte[16];
            for (int i = 0; i < 16; i++) {
                if (!TextUtils.isEmpty(this.mPName) && i < this.mPName.length()) {
                    pNameBytes[i] = (byte) this.mPName.charAt(i);
                } else {
                    pNameBytes[i] = 0;
                }
            }
            byteBuffer.put(pNameBytes);
            byte[] tNameBytes = new byte[16];
            for (int i2 = 0; i2 < 16; i2++) {
                if (!TextUtils.isEmpty(this.mTName) && i2 < this.mTName.length()) {
                    tNameBytes[i2] = (byte) this.mTName.charAt(i2);
                } else {
                    tNameBytes[i2] = 0;
                }
            }
            byteBuffer.put(tNameBytes);
            byteBuffer.putInt(this.mQoeFlag);
            byteBuffer.putShort(this.mFamily);
            byteBuffer.putShort(this.mProtocol);
            byteBuffer.order(ByteOrder.BIG_ENDIAN);
            for (int i3 = 0; i3 < 4; i3++) {
                byteBuffer.putInt(this.mSrcAddr[i3]);
            }
            for (int i4 = 0; i4 < 4; i4++) {
                byteBuffer.putInt(this.mDstAddr[i4]);
            }
            byteBuffer.order(ByteOrder.nativeOrder());
            byteBuffer.putShort(this.mSrcPort);
            byteBuffer.putShort(this.mDstPort);
            return true;
        } catch (Exception e) {
            logd("writeContentTo " + e.getMessage());
            return false;
        }
    }

    public String getDstAddrStr() {
        if (this.mDstAddr == null || this.mDstAddr.length != 4) {
            return "";
        }
        StringBuilder addrBuilder = new StringBuilder();
        if (2 == this.mFamily) {
            addrBuilder.append((this.mDstAddr[0] >> 24) & 255).append(LcmContext.LCM_JSON_DELIMITER_OBJ).append((this.mDstAddr[0] >> 16) & 255).append(LcmContext.LCM_JSON_DELIMITER_OBJ).append((this.mDstAddr[0] >> 8) & 255).append(LcmContext.LCM_JSON_DELIMITER_OBJ).append(this.mDstAddr[0] & 255);
        } else if (10 == this.mFamily) {
            if (this.mDstAddr[0] == 0 && this.mDstAddr[1] == 0 && 65535 == this.mDstAddr[2]) {
                addrBuilder.append((this.mDstAddr[3] >> 24) & 255).append(LcmContext.LCM_JSON_DELIMITER_OBJ).append((this.mDstAddr[3] >> 16) & 255).append(LcmContext.LCM_JSON_DELIMITER_OBJ).append((this.mDstAddr[3] >> 8) & 255).append(LcmContext.LCM_JSON_DELIMITER_OBJ).append(this.mDstAddr[3] & 255);
            } else {
                addrBuilder.append(String.format("%04x", Integer.valueOf((this.mDstAddr[0] >> 16) & 65535))).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(String.format("%04x", Integer.valueOf(this.mDstAddr[0] & 65535))).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(String.format("%04x", Integer.valueOf((this.mDstAddr[1] >> 16) & 65535))).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(String.format("%04x", Integer.valueOf(this.mDstAddr[1] & 65535))).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(String.format("%04x", Integer.valueOf((this.mDstAddr[2] >> 16) & 65535))).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(String.format("%04x", Integer.valueOf(this.mDstAddr[2] & 65535))).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(String.format("%04x", Integer.valueOf((this.mDstAddr[3] >> 16) & 65535))).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(String.format("%04x", Integer.valueOf(this.mDstAddr[3] & 65535)));
            }
        }
        return addrBuilder.toString();
    }

    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("U(").append(this.mUid).append("),").append("N(").append(this.mNid).append("),").append("P(").append(this.mPName).append(" <-> ").append(this.mTName).append("),").append("Q(").append(this.mQoeFlag).append("),").append("F(").append((int) this.mFamily).append("),").append("P(").append((int) this.mProtocol).append("),").append("T(").append(getDstAddrType()).append("),").append("S(").append(Short.toUnsignedInt(this.mSrcPort)).append("),").append("D(").append(Short.toUnsignedInt(this.mDstPort)).append(")");
        return sb.toString();
    }

    public int hashCode() {
        int result = (((((((((((((1 * 31) + Objects.hash(Integer.valueOf(this.mUid))) * 31) + Objects.hash(Integer.valueOf(this.mNid))) * 31) + Objects.hash(this.mPName)) * 31) + Objects.hash(this.mTName)) * 31) + Objects.hash(Integer.valueOf(this.mQoeFlag))) * 31) + Objects.hash(Short.valueOf(this.mFamily))) * 31) + Objects.hash(Short.valueOf(this.mProtocol));
        if (this.mSrcAddr != null) {
            for (int src : this.mSrcAddr) {
                result = (result * 31) + Objects.hash(Integer.valueOf(src));
            }
        }
        if (this.mDstAddr != null) {
            for (int dst : this.mDstAddr) {
                result = (result * 31) + Objects.hash(Integer.valueOf(dst));
            }
        }
        return (((result * 31) + Objects.hash(Short.valueOf(this.mSrcPort))) * 31) + Objects.hash(Short.valueOf(this.mDstPort));
    }

    public boolean equals(Object o) {
        if (o == null || !(o instanceof NetQoeSocket)) {
            return false;
        }
        NetQoeSocket e = (NetQoeSocket) o;
        if (this.mUid != e.mUid || this.mNid != e.mNid) {
            return false;
        }
        if ((this.mPName != null && e.mPName == null) || (this.mPName == null && e.mPName != null)) {
            return false;
        }
        if (this.mPName != null && e.mPName != null && !TextUtils.equals(this.mPName, e.mPName)) {
            return false;
        }
        if ((this.mTName != null && e.mTName == null) || (this.mTName == null && e.mTName != null)) {
            return false;
        }
        if ((this.mTName != null && e.mTName != null && !TextUtils.equals(this.mTName, e.mTName)) || this.mQoeFlag != e.mQoeFlag || this.mFamily != e.mFamily || this.mProtocol != e.mProtocol) {
            return false;
        }
        if ((this.mSrcAddr != null && e.mSrcAddr == null) || (this.mSrcAddr == null && e.mSrcAddr != null)) {
            return false;
        }
        if (this.mSrcAddr != null && e.mSrcAddr != null) {
            if (this.mSrcAddr.length != e.mSrcAddr.length) {
                return false;
            }
            for (int i = 0; i < this.mSrcAddr.length; i++) {
                if (this.mSrcAddr[i] != e.mSrcAddr[i]) {
                    return false;
                }
            }
        }
        if ((this.mDstAddr != null && e.mDstAddr == null) || (this.mDstAddr == null && e.mDstAddr != null)) {
            return false;
        }
        if (this.mDstAddr != null && e.mDstAddr != null) {
            if (this.mDstAddr.length != e.mDstAddr.length) {
                return false;
            }
            for (int i2 = 0; i2 < this.mDstAddr.length; i2++) {
                if (this.mDstAddr[i2] != e.mDstAddr[i2]) {
                    return false;
                }
            }
        }
        int i3 = this.mSrcPort;
        if (i3 != e.mSrcPort || this.mDstPort != e.mDstPort) {
            return false;
        }
        return true;
    }

    protected void logd(String logStr) {
        VSlog.d(LOG_TAG, logStr);
    }
}
