package com.android.server.net.watchlist.vivonetevolve.netlimit;

import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/* loaded from: classes.dex */
public class NetLimitConfUpdateMsg extends VivoNetEvolveMsg {
    public static final int NET_LIMIT_DISABLED = 0;
    public static final int NET_LIMIT_ENABLED = 1;
    private boolean mNetLimitEnabled = false;
    private int mSystemDefaultNetId = -1;
    private int mVpnNetId = -1;
    private Set<Integer> mNetLimitNetwork = new HashSet();
    private Map<Integer, NetLimitAction> mNetLimitAction = new HashMap();

    public void setNetLimitEnabled(boolean enabled) {
        this.mNetLimitEnabled = enabled;
    }

    public boolean getNetLimitEnabled() {
        return this.mNetLimitEnabled;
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

    public void setNetLimitNetwork(Set<Integer> network) {
        this.mNetLimitNetwork.clear();
        this.mNetLimitNetwork.addAll(network);
    }

    public Set<Integer> getNetLimitNetwork() {
        return this.mNetLimitNetwork;
    }

    public void setNetLimitAction(Map<Integer, NetLimitAction> action) {
        this.mNetLimitAction.clear();
        this.mNetLimitAction.putAll(action);
    }

    public Map<Integer, NetLimitAction> getNetLimitAction() {
        return this.mNetLimitAction;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public int getContentLen() {
        int contentLen = 0 + 4 + 4 + 4 + 4 + 4 + 4;
        if (!this.mNetLimitNetwork.isEmpty()) {
            contentLen += this.mNetLimitNetwork.size() * 4;
        }
        if (!this.mNetLimitAction.isEmpty()) {
            return contentLen + (this.mNetLimitAction.size() * 8);
        }
        return contentLen;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    /* renamed from: clone */
    public VivoNetEvolveMsg mo2849clone() {
        NetLimitConfUpdateMsg cloneMsg = new NetLimitConfUpdateMsg();
        cloneMsg.setMsgId(2);
        cloneMsg.setNetLimitEnabled(this.mNetLimitEnabled);
        cloneMsg.setSystemDefaultNetId(this.mSystemDefaultNetId);
        cloneMsg.setVpnNetId(this.mVpnNetId);
        if (!this.mNetLimitNetwork.isEmpty()) {
            Set<Integer> clonedNetworks = new HashSet<>();
            for (Integer nid : this.mNetLimitNetwork) {
                clonedNetworks.add(nid);
            }
            cloneMsg.setNetLimitNetwork(clonedNetworks);
        }
        if (!this.mNetLimitAction.isEmpty()) {
            Map<Integer, NetLimitAction> clonedActions = new HashMap<>();
            for (Integer uid : this.mNetLimitAction.keySet()) {
                clonedActions.put(uid, this.mNetLimitAction.get(uid).m2860clone());
            }
            cloneMsg.setNetLimitAction(clonedActions);
        }
        return cloneMsg;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public boolean readContentFrom(ByteBuffer byteBuffer) {
        this.mNetLimitAction.clear();
        if (byteBuffer != null) {
            try {
                if (byteBuffer.remaining() > 0) {
                    byteBuffer.order(ByteOrder.nativeOrder());
                    int netLimitEnabledValue = byteBuffer.getInt();
                    if (1 == netLimitEnabledValue) {
                        this.mNetLimitEnabled = true;
                    } else {
                        this.mNetLimitEnabled = false;
                    }
                    this.mSystemDefaultNetId = byteBuffer.getInt();
                    this.mVpnNetId = byteBuffer.getInt();
                    int networkLen = byteBuffer.getInt();
                    int actionLen = byteBuffer.getInt();
                    Set<Integer> networks = new HashSet<>();
                    if (networkLen > 0) {
                        for (int i = 0; i < networkLen; i++) {
                            int nid = byteBuffer.getInt();
                            networks.add(Integer.valueOf(nid));
                        }
                    }
                    this.mNetLimitNetwork = networks;
                    Map<Integer, NetLimitAction> actions = new HashMap<>();
                    if (actionLen > 0) {
                        for (int i2 = 0; i2 < actionLen; i2++) {
                            int uid = byteBuffer.getInt();
                            int actionConfValue = byteBuffer.getInt();
                            NetLimitAction action = new NetLimitAction();
                            action.setUid(uid);
                            action.readFromActionConfValue(actionConfValue);
                            actions.put(Integer.valueOf(uid), action);
                        }
                    }
                    this.mNetLimitAction = actions;
                    return true;
                }
            } catch (Exception e) {
                e.printStackTrace();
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
            byteBuffer.putInt(this.mNetLimitEnabled ? 1 : 0);
            byteBuffer.putInt(this.mSystemDefaultNetId);
            byteBuffer.putInt(this.mVpnNetId);
            byteBuffer.putInt(this.mNetLimitNetwork.size());
            byteBuffer.putInt(this.mNetLimitAction.size());
            if (!this.mNetLimitNetwork.isEmpty()) {
                Iterator<Integer> it = this.mNetLimitNetwork.iterator();
                while (it.hasNext()) {
                    int nid = it.next().intValue();
                    byteBuffer.putInt(nid);
                }
            }
            if (!this.mNetLimitAction.isEmpty()) {
                Iterator<Integer> it2 = this.mNetLimitAction.keySet().iterator();
                while (it2.hasNext()) {
                    int uid = it2.next().intValue();
                    byteBuffer.putInt(uid);
                    byteBuffer.putInt(this.mNetLimitAction.get(Integer.valueOf(uid)).writeToActionConfValue());
                }
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public String toString() {
        return "[NetLimitEnabled = " + this.mNetLimitEnabled + ", systemDefaultNetId = " + this.mSystemDefaultNetId + ", vpnNetId = " + this.mVpnNetId + ", limitNet = " + this.mNetLimitNetwork + ", uidAction = " + this.mNetLimitAction + "]";
    }

    public static class Factory extends VivoNetEvolveMsgFactory {
        @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory
        public VivoNetEvolveMsg buildNewInstance() {
            NetLimitConfUpdateMsg msg = new NetLimitConfUpdateMsg();
            msg.setMsgId(2);
            return msg;
        }
    }
}
