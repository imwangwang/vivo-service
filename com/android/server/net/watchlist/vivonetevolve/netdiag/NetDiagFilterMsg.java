package com.android.server.net.watchlist.vivonetevolve.netdiag;

import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NetDiagFilterMsg extends VivoNetEvolveMsg {
    private static String LOG_TAG = "VNE-NDFMsg";
    public static final int NET_DIAG_DISABLED = 0;
    public static final int NET_DIAG_ENABLED = 1;
    private static final int UNLIMIT_UID_LEN = -1;
    private boolean mNetDiagEnabled = false;
    private int mSystemDefaultNetId = -1;
    private int mVpnNetId = -1;
    private Set<Integer> mDiagNetId = new HashSet();
    private boolean mUnlimitUid = false;
    private Set<Integer> mDiagUid = new HashSet();

    public void setNetDiagEnabled(boolean enabled) {
        this.mNetDiagEnabled = enabled;
    }

    public boolean getNetDiagEnabled() {
        return this.mNetDiagEnabled;
    }

    public void setSystemDefaultNetId(int systemDefaultNetId) {
        this.mSystemDefaultNetId = systemDefaultNetId;
    }

    public int getSystemDefaultNetId() {
        return this.mSystemDefaultNetId;
    }

    public void setVpnNetId(int vpnNetId) {
        this.mVpnNetId = vpnNetId;
    }

    public int getVpnNetId() {
        return this.mVpnNetId;
    }

    public void setNetDiagNetwork(Set<Integer> network) {
        this.mDiagNetId.clear();
        this.mDiagNetId.addAll(network);
    }

    public Set<Integer> getNetDiagNetwork() {
        return this.mDiagNetId;
    }

    public void setUnlimitUid() {
        this.mDiagUid.clear();
        this.mUnlimitUid = true;
    }

    public boolean isUnlimitUid() {
        return this.mUnlimitUid;
    }

    public void setNetDiagUid(Set<Integer> uid) {
        this.mUnlimitUid = false;
        this.mDiagUid.clear();
        this.mDiagUid.addAll(uid);
    }

    public Set<Integer> getNetDiagUid() {
        return this.mDiagUid;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public int getContentLen() {
        int contentLen = 0 + 4 + 4 + 4 + 4 + 4 + 4;
        if (!this.mDiagNetId.isEmpty()) {
            contentLen += this.mDiagNetId.size() * 4;
        }
        if (!this.mUnlimitUid && !this.mDiagUid.isEmpty()) {
            return contentLen + (this.mDiagUid.size() * 4);
        }
        return contentLen;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    /* renamed from: clone */
    public VivoNetEvolveMsg mo2849clone() {
        NetDiagFilterMsg cloneMsg = new NetDiagFilterMsg();
        cloneMsg.setMsgId(3);
        cloneMsg.setNetDiagEnabled(this.mNetDiagEnabled);
        cloneMsg.setSystemDefaultNetId(this.mSystemDefaultNetId);
        cloneMsg.setVpnNetId(this.mVpnNetId);
        if (!this.mDiagNetId.isEmpty()) {
            Set<Integer> clonedNetworks = new HashSet<>();
            for (Integer nid : this.mDiagNetId) {
                clonedNetworks.add(nid);
            }
            cloneMsg.setNetDiagNetwork(clonedNetworks);
        }
        if (this.mUnlimitUid) {
            cloneMsg.setUnlimitUid();
        } else if (!this.mDiagUid.isEmpty()) {
            Set<Integer> clonedUids = new HashSet<>();
            for (Integer uid : this.mDiagUid) {
                clonedUids.add(uid);
            }
            cloneMsg.setNetDiagUid(clonedUids);
        }
        return cloneMsg;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public boolean readContentFrom(ByteBuffer byteBuffer) {
        if (byteBuffer != null) {
            try {
                if (byteBuffer.remaining() > 0) {
                    byteBuffer.order(ByteOrder.nativeOrder());
                    int netDiagEnabledValue = byteBuffer.getInt();
                    if (1 == netDiagEnabledValue) {
                        this.mNetDiagEnabled = true;
                    } else {
                        this.mNetDiagEnabled = false;
                    }
                    this.mSystemDefaultNetId = byteBuffer.getInt();
                    this.mVpnNetId = byteBuffer.getInt();
                    int nidLen = byteBuffer.getInt();
                    int uidLen = byteBuffer.getInt();
                    Set<Integer> networks = new HashSet<>();
                    if (nidLen > 0) {
                        for (int i = 0; i < nidLen; i++) {
                            int nid = byteBuffer.getInt();
                            networks.add(Integer.valueOf(nid));
                        }
                    }
                    this.mDiagNetId = networks;
                    if (-1 == uidLen) {
                        this.mUnlimitUid = true;
                        this.mDiagUid.clear();
                    } else {
                        this.mUnlimitUid = false;
                        Set<Integer> uids = new HashSet<>();
                        if (uidLen > 0) {
                            for (int i2 = 0; i2 < uidLen; i2++) {
                                int uid = byteBuffer.getInt();
                                uids.add(Integer.valueOf(uid));
                            }
                        }
                        this.mDiagUid = uids;
                    }
                    return true;
                }
            } catch (Exception e) {
                logd("readContentFrom" + e.getMessage());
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
            byteBuffer.putInt(this.mMsgId);
            byteBuffer.putInt(this.mNetDiagEnabled ? 1 : 0);
            byteBuffer.putInt(this.mSystemDefaultNetId);
            byteBuffer.putInt(this.mVpnNetId);
            byteBuffer.putInt(this.mDiagNetId.size());
            if (this.mUnlimitUid) {
                byteBuffer.putInt(-1);
            } else {
                byteBuffer.putInt(this.mDiagUid.size());
            }
            if (!this.mDiagNetId.isEmpty()) {
                Iterator<Integer> it = this.mDiagNetId.iterator();
                while (it.hasNext()) {
                    int nid = it.next().intValue();
                    byteBuffer.putInt(nid);
                }
            }
            if (!this.mUnlimitUid && !this.mDiagUid.isEmpty()) {
                Iterator<Integer> it2 = this.mDiagUid.iterator();
                while (it2.hasNext()) {
                    int uid = it2.next().intValue();
                    byteBuffer.putInt(uid);
                }
            }
            return true;
        } catch (Exception e) {
            logd("writeContentTo" + e.getMessage());
            return false;
        }
    }

    public String toString() {
        return "[NetDiagEnabled = " + this.mNetDiagEnabled + ", systemDefaultNetId = " + this.mSystemDefaultNetId + ", vpnNetId = " + this.mVpnNetId + ", DiagNetId = " + this.mDiagNetId + ", DiagUid = " + (this.mUnlimitUid ? "UNLIMITED" : this.mDiagUid) + "]";
    }

    public static class Factory extends VivoNetEvolveMsgFactory {
        @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory
        public VivoNetEvolveMsg buildNewInstance() {
            NetDiagFilterMsg msg = new NetDiagFilterMsg();
            msg.setMsgId(3);
            return msg;
        }
    }

    protected void logd(String logStr) {
        VSlog.d(LOG_TAG, logStr);
    }
}
