package com.android.server.net.watchlist.vivonetevolve.netsyn;

import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

/* loaded from: classes.dex */
public class NetSynFilterMsg extends VivoNetEvolveMsg {
    public static final int NET_SYN_DISABLED = 0;
    public static final int NET_SYN_ENABLED = 1;
    private boolean mNetSynEnabled = false;
    private int mSystemDefaultNetId = -1;
    private int mVpnNetId = -1;
    private Set<Integer> mNetSynNetwork = new HashSet();
    private Set<NetSynRule> mNetSynRules = new HashSet();

    public void setNetSynEnabled(boolean enabled) {
        this.mNetSynEnabled = enabled;
    }

    public boolean getNetSynEnabled() {
        return this.mNetSynEnabled;
    }

    public void setSystemDefaultNetId(int netId) {
        this.mSystemDefaultNetId = netId;
    }

    public int getSystemDefaultNetId() {
        return this.mSystemDefaultNetId;
    }

    public void setVpnNetId(int netId) {
        this.mVpnNetId = netId;
    }

    public int getVpnNetId() {
        return this.mVpnNetId;
    }

    public void setNetSynNetwork(Set<Integer> network) {
        this.mNetSynNetwork.clear();
        this.mNetSynNetwork.addAll(network);
    }

    public Set<Integer> getNetSynNetwork() {
        return this.mNetSynNetwork;
    }

    public void setNetSynRules(Set<NetSynRule> rules) {
        this.mNetSynRules.clear();
        this.mNetSynRules.addAll(rules);
    }

    public Set<NetSynRule> getNetSynRules() {
        return this.mNetSynRules;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public int getContentLen() {
        int contentLen = 0 + 4 + 4 + 4 + 4 + 4 + 4;
        if (!this.mNetSynNetwork.isEmpty()) {
            contentLen += this.mNetSynNetwork.size() * 4;
        }
        if (!this.mNetSynRules.isEmpty()) {
            return contentLen + (this.mNetSynRules.size() * NetSynRule.getContentLen());
        }
        return contentLen;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    /* renamed from: clone */
    public VivoNetEvolveMsg mo2849clone() {
        NetSynFilterMsg cloneMsg = new NetSynFilterMsg();
        cloneMsg.setMsgId(10);
        cloneMsg.setNetSynEnabled(this.mNetSynEnabled);
        cloneMsg.setSystemDefaultNetId(this.mSystemDefaultNetId);
        cloneMsg.setVpnNetId(this.mVpnNetId);
        if (!this.mNetSynNetwork.isEmpty()) {
            Set<Integer> clonedNetworks = new HashSet<>();
            for (Integer nid : this.mNetSynNetwork) {
                clonedNetworks.add(nid);
            }
            cloneMsg.setNetSynNetwork(clonedNetworks);
        }
        if (!this.mNetSynRules.isEmpty()) {
            Set<NetSynRule> clonedRules = new HashSet<>();
            for (NetSynRule rule : this.mNetSynRules) {
                clonedRules.add(rule.m2967clone());
            }
            cloneMsg.setNetSynRules(clonedRules);
        }
        return cloneMsg;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public boolean readContentFrom(ByteBuffer byteBuffer) {
        this.mNetSynNetwork.clear();
        this.mNetSynRules.clear();
        if (byteBuffer != null) {
            try {
                if (byteBuffer.remaining() > 0) {
                    byteBuffer.order(ByteOrder.nativeOrder());
                    int netSynEnabledValue = byteBuffer.getInt();
                    if (1 == netSynEnabledValue) {
                        this.mNetSynEnabled = true;
                    } else {
                        this.mNetSynEnabled = false;
                    }
                    this.mSystemDefaultNetId = byteBuffer.getInt();
                    this.mVpnNetId = byteBuffer.getInt();
                    int networkLen = byteBuffer.getInt();
                    int ruleLen = byteBuffer.getInt();
                    Set<Integer> networks = new HashSet<>();
                    if (networkLen > 0) {
                        for (int i = 0; i < networkLen; i++) {
                            int nid = byteBuffer.getInt();
                            networks.add(Integer.valueOf(nid));
                        }
                    }
                    this.mNetSynNetwork = networks;
                    Set<NetSynRule> rules = new HashSet<>();
                    if (ruleLen > 0) {
                        for (int i2 = 0; i2 < ruleLen; i2++) {
                            NetSynRule rule = new NetSynRule();
                            rule.readContentFrom(byteBuffer);
                            rules.add(rule);
                        }
                    }
                    this.mNetSynRules = rules;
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
            byteBuffer.putInt(this.mNetSynEnabled ? 1 : 0);
            byteBuffer.putInt(this.mSystemDefaultNetId);
            byteBuffer.putInt(this.mVpnNetId);
            byteBuffer.putInt(this.mNetSynNetwork.size());
            byteBuffer.putInt(this.mNetSynRules.size());
            if (!this.mNetSynNetwork.isEmpty()) {
                Iterator<Integer> it = this.mNetSynNetwork.iterator();
                while (it.hasNext()) {
                    int nid = it.next().intValue();
                    byteBuffer.putInt(nid);
                }
            }
            if (!this.mNetSynRules.isEmpty()) {
                for (NetSynRule rule : this.mNetSynRules) {
                    rule.writeContentTo(byteBuffer);
                }
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public String toString() {
        return "[NetSynEnabled = " + this.mNetSynEnabled + ", systemDefaultNetId = " + this.mSystemDefaultNetId + ", vpnNetId = " + this.mVpnNetId + ", synNet = " + this.mNetSynNetwork + ", uidRules = " + this.mNetSynRules + "]";
    }

    public static class Factory extends VivoNetEvolveMsgFactory {
        @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory
        public VivoNetEvolveMsg buildNewInstance() {
            NetSynFilterMsg msg = new NetSynFilterMsg();
            msg.setMsgId(10);
            return msg;
        }
    }
}
