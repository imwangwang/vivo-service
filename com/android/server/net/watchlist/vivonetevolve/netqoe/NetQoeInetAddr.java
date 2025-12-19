package com.android.server.net.watchlist.vivonetevolve.netqoe;

import java.util.Objects;

/* loaded from: classes.dex */
public class NetQoeInetAddr {
    private short mFamily = -1;
    private short mProtocol = -1;
    private int[] mInetAddr = null;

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

    public void setInetAddr(int[] inetAddr) {
        this.mInetAddr = inetAddr;
    }

    public int[] getInetAddr() {
        return this.mInetAddr;
    }

    public int hashCode() {
        int result = (((1 * 31) + Objects.hash(Short.valueOf(this.mFamily))) * 31) + Objects.hash(Short.valueOf(this.mProtocol));
        if (this.mInetAddr != null) {
            for (int addr : this.mInetAddr) {
                result = (result * 31) + Objects.hash(Integer.valueOf(addr));
            }
        }
        return result;
    }

    public boolean equals(Object o) {
        if (o == null || !(o instanceof NetQoeInetAddr)) {
            return false;
        }
        NetQoeInetAddr e = (NetQoeInetAddr) o;
        if (this.mFamily != e.mFamily || this.mProtocol != e.mProtocol) {
            return false;
        }
        if ((this.mInetAddr != null && e.mInetAddr == null) || (this.mInetAddr == null && e.mInetAddr != null)) {
            return false;
        }
        if (this.mInetAddr != null && e.mInetAddr != null) {
            if (this.mInetAddr.length != e.mInetAddr.length) {
                return false;
            }
            for (int i = 0; i < this.mInetAddr.length; i++) {
                if (this.mInetAddr[i] != e.mInetAddr[i]) {
                    return false;
                }
            }
            return true;
        }
        return true;
    }
}
