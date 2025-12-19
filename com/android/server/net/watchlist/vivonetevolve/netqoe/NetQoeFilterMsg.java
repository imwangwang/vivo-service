package com.android.server.net.watchlist.vivonetevolve.netqoe;

import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NetQoeFilterMsg extends VivoNetEvolveMsg implements VivoNetEvolveConstants {
    private static String LOG_TAG = "VNE-NQFMsg";
    public static final int NET_QOE_DISABLED = 0;
    public static final int NET_QOE_ENABLED = 1;
    private boolean mNetQoeEnabled = false;
    private int mSystemDefaultNetId = -1;
    private int mVpnNetId = -1;
    private Set<Integer> mQoeDiagNid = new HashSet();
    private boolean mUnlimitUid = false;
    private Set<Integer> mQoeDiagUid = new HashSet();

    public void setNetQoeEnabled(boolean enabled) {
        this.mNetQoeEnabled = enabled;
    }

    public boolean getNetQoeEnabled() {
        return this.mNetQoeEnabled;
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

    public void setQoeDiagNetwork(Set<Integer> network) {
        this.mQoeDiagNid.clear();
        this.mQoeDiagNid.addAll(network);
    }

    public Set<Integer> getQoeDiagNetwork() {
        return this.mQoeDiagNid;
    }

    public void setUnlimitUid() {
        this.mQoeDiagUid.clear();
        this.mUnlimitUid = true;
    }

    public boolean isUnlimitUid() {
        return this.mUnlimitUid;
    }

    public void setQoeDiagUid(Set<Integer> uid) {
        this.mUnlimitUid = false;
        this.mQoeDiagUid.clear();
        this.mQoeDiagUid.addAll(uid);
    }

    public Set<Integer> getQoeDiagUid() {
        return this.mQoeDiagUid;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public int getContentLen() {
        int contentLen = 0 + 4 + 4 + 4 + 4 + 4 + 4;
        if (!this.mQoeDiagNid.isEmpty()) {
            contentLen += this.mQoeDiagNid.size() * 4;
        }
        if (!this.mUnlimitUid && !this.mQoeDiagUid.isEmpty()) {
            return contentLen + (this.mQoeDiagUid.size() * 4);
        }
        return contentLen;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    /* renamed from: clone */
    public VivoNetEvolveMsg mo2849clone() {
        NetQoeFilterMsg cloneMsg = new NetQoeFilterMsg();
        cloneMsg.setMsgId(8);
        cloneMsg.setNetQoeEnabled(this.mNetQoeEnabled);
        cloneMsg.setSystemDefaultNetId(this.mSystemDefaultNetId);
        cloneMsg.setVpnNetId(this.mVpnNetId);
        if (!this.mQoeDiagNid.isEmpty()) {
            Set<Integer> clonedNetworks = new HashSet<>();
            for (Integer nid : this.mQoeDiagNid) {
                clonedNetworks.add(nid);
            }
            cloneMsg.setQoeDiagNetwork(clonedNetworks);
        }
        if (this.mUnlimitUid) {
            cloneMsg.setUnlimitUid();
        } else if (!this.mQoeDiagUid.isEmpty()) {
            Set<Integer> clonedUids = new HashSet<>();
            for (Integer uid : this.mQoeDiagUid) {
                clonedUids.add(uid);
            }
            cloneMsg.setQoeDiagUid(clonedUids);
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
                        this.mNetQoeEnabled = true;
                    } else {
                        this.mNetQoeEnabled = false;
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
                    this.mQoeDiagNid = networks;
                    if (268435455 == uidLen) {
                        this.mUnlimitUid = true;
                        this.mQoeDiagUid.clear();
                    } else {
                        this.mUnlimitUid = false;
                        Set<Integer> uids = new HashSet<>();
                        if (uidLen > 0) {
                            for (int i2 = 0; i2 < uidLen; i2++) {
                                int uid = byteBuffer.getInt();
                                uids.add(Integer.valueOf(uid));
                            }
                        }
                        this.mQoeDiagUid = uids;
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
            byteBuffer.putInt(this.mNetQoeEnabled ? 1 : 0);
            byteBuffer.putInt(this.mSystemDefaultNetId);
            byteBuffer.putInt(this.mVpnNetId);
            byteBuffer.putInt(this.mQoeDiagNid.size());
            if (this.mUnlimitUid) {
                byteBuffer.putInt(268435455);
            } else {
                byteBuffer.putInt(this.mQoeDiagUid.size());
            }
            if (!this.mQoeDiagNid.isEmpty()) {
                Iterator<Integer> it = this.mQoeDiagNid.iterator();
                while (it.hasNext()) {
                    int nid = it.next().intValue();
                    byteBuffer.putInt(nid);
                }
            }
            if (!this.mUnlimitUid && !this.mQoeDiagUid.isEmpty()) {
                Iterator<Integer> it2 = this.mQoeDiagUid.iterator();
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
        return "[NetQoeEnabled = " + this.mNetQoeEnabled + ", systemDefaultNetId = " + this.mSystemDefaultNetId + ", vpnNetId = " + this.mVpnNetId + ", QoeDiagNid = " + this.mQoeDiagNid + ", QoeDiagUid = " + (this.mUnlimitUid ? "UNLIMITED" : this.mQoeDiagUid) + "]";
    }

    public static class Factory extends VivoNetEvolveMsgFactory {
        @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory
        public VivoNetEvolveMsg buildNewInstance() {
            NetQoeFilterMsg msg = new NetQoeFilterMsg();
            msg.setMsgId(8);
            return msg;
        }
    }

    protected void logd(String logStr) {
        VSlog.d(LOG_TAG, logStr);
    }
}
