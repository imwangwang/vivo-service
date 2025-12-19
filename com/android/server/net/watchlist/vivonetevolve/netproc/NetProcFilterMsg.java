package com.android.server.net.watchlist.vivonetevolve.netproc;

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
public class NetProcFilterMsg extends VivoNetEvolveMsg implements VivoNetEvolveConstants {
    private static String LOG_TAG = "VNE-NPFMsg";
    private boolean mNetProcEnabled = false;
    private int mSystemDefaultNetId = -1;
    private int mVpnNetId = -1;
    private Set<Integer> mMonitorNetId = new HashSet();
    private boolean mUnlimitUid = false;
    private Set<Integer> mMonitorUid = new HashSet();

    public void setNetProcEnabled(boolean enabled) {
        this.mNetProcEnabled = enabled;
    }

    public boolean getNetProcEnabled() {
        return this.mNetProcEnabled;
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

    public void setProcMonitorNetwork(Set<Integer> network) {
        this.mMonitorNetId.clear();
        this.mMonitorNetId.addAll(network);
    }

    public Set<Integer> getProcMonitorNetwork() {
        return this.mMonitorNetId;
    }

    public void setUnlimitUid() {
        this.mMonitorUid.clear();
        this.mUnlimitUid = true;
    }

    public boolean isUnlimitUid() {
        return this.mUnlimitUid;
    }

    public void setNetProcMonitorUid(Set<Integer> uid) {
        this.mUnlimitUid = false;
        this.mMonitorUid.clear();
        this.mMonitorUid.addAll(uid);
    }

    public Set<Integer> getNetProcMonitorUid() {
        return this.mMonitorUid;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public int getContentLen() {
        int contentLen = 0 + 4 + 4 + 4 + 4 + 4 + 4;
        if (!this.mMonitorNetId.isEmpty()) {
            contentLen += this.mMonitorNetId.size() * 4;
        }
        if (!this.mUnlimitUid && !this.mMonitorUid.isEmpty()) {
            return contentLen + (this.mMonitorUid.size() * 4);
        }
        return contentLen;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    /* renamed from: clone */
    public VivoNetEvolveMsg mo2849clone() {
        NetProcFilterMsg cloneMsg = new NetProcFilterMsg();
        cloneMsg.setMsgId(5);
        cloneMsg.setNetProcEnabled(this.mNetProcEnabled);
        cloneMsg.setSystemDefaultNetId(this.mSystemDefaultNetId);
        cloneMsg.setVpnNetId(this.mVpnNetId);
        if (!this.mMonitorNetId.isEmpty()) {
            Set<Integer> clonedNetworks = new HashSet<>();
            for (Integer nid : this.mMonitorNetId) {
                clonedNetworks.add(nid);
            }
            cloneMsg.setProcMonitorNetwork(clonedNetworks);
        }
        if (this.mUnlimitUid) {
            cloneMsg.setUnlimitUid();
        } else if (!this.mMonitorUid.isEmpty()) {
            Set<Integer> clonedUids = new HashSet<>();
            for (Integer uid : this.mMonitorUid) {
                clonedUids.add(uid);
            }
            cloneMsg.setNetProcMonitorUid(clonedUids);
        }
        return cloneMsg;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public boolean readContentFrom(ByteBuffer byteBuffer) {
        if (byteBuffer != null) {
            try {
                if (byteBuffer.remaining() > 0) {
                    byteBuffer.order(ByteOrder.nativeOrder());
                    int netProcEnabledValue = byteBuffer.getInt();
                    if (1 == netProcEnabledValue) {
                        this.mNetProcEnabled = true;
                    } else {
                        this.mNetProcEnabled = false;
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
                    this.mMonitorNetId = networks;
                    if (268435455 == uidLen) {
                        this.mUnlimitUid = true;
                        this.mMonitorUid.clear();
                    } else {
                        this.mUnlimitUid = false;
                        Set<Integer> uids = new HashSet<>();
                        if (uidLen > 0) {
                            for (int i2 = 0; i2 < uidLen; i2++) {
                                int uid = byteBuffer.getInt();
                                uids.add(Integer.valueOf(uid));
                            }
                        }
                        this.mMonitorUid = uids;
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
            byteBuffer.putInt(this.mNetProcEnabled ? 1 : 0);
            byteBuffer.putInt(this.mSystemDefaultNetId);
            byteBuffer.putInt(this.mVpnNetId);
            byteBuffer.putInt(this.mMonitorNetId.size());
            if (this.mUnlimitUid) {
                byteBuffer.putInt(268435455);
            } else {
                byteBuffer.putInt(this.mMonitorUid.size());
            }
            if (!this.mMonitorNetId.isEmpty()) {
                Iterator<Integer> it = this.mMonitorNetId.iterator();
                while (it.hasNext()) {
                    int nid = it.next().intValue();
                    byteBuffer.putInt(nid);
                }
            }
            if (!this.mUnlimitUid && !this.mMonitorUid.isEmpty()) {
                Iterator<Integer> it2 = this.mMonitorUid.iterator();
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
        return "[NetProcEnabled = " + this.mNetProcEnabled + ", systemDefaultNetId = " + this.mSystemDefaultNetId + ", vpnNetId = " + this.mVpnNetId + ", MonitorNetId = " + this.mMonitorNetId + ", MonitorUid = " + (this.mUnlimitUid ? "UNLIMITED" : this.mMonitorUid) + "]";
    }

    public static class Factory extends VivoNetEvolveMsgFactory {
        @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory
        public VivoNetEvolveMsg buildNewInstance() {
            NetProcFilterMsg msg = new NetProcFilterMsg();
            msg.setMsgId(5);
            return msg;
        }
    }

    protected void logd(String logStr) {
        VSlog.d(LOG_TAG, logStr);
    }
}
