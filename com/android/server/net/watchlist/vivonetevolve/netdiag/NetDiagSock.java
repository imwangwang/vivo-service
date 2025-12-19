package com.android.server.net.watchlist.vivonetevolve.netdiag;

import java.util.Objects;

/* loaded from: classes.dex */
public class NetDiagSock {
    public static final int AF_INET = 2;
    public static final int AF_INET6 = 10;
    private short mInetFamily = -1;
    private short mSrcPort = -1;
    private short mDstPort = -1;
    private int[] mSrcAddr = null;
    private int[] mDstAddr = null;

    public void setInetFamily(short inetFamily) {
        this.mInetFamily = inetFamily;
    }

    public short getInetFamily() {
        return this.mInetFamily;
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

    public int hashCode() {
        int result = (((((1 * 31) + Objects.hash(Short.valueOf(this.mInetFamily))) * 31) + Objects.hash(Short.valueOf(this.mSrcPort))) * 31) + Objects.hash(Short.valueOf(this.mDstPort));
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
        return result;
    }

    public boolean equals(Object o) {
        if (o == null || !(o instanceof NetDiagSock)) {
            return false;
        }
        NetDiagSock e = (NetDiagSock) o;
        if (this.mInetFamily != e.mInetFamily || this.mSrcPort != e.mSrcPort || this.mDstPort != e.mDstPort) {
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
            return true;
        }
        return true;
    }
}
