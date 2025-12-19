package com.android.server.net.watchlist.vivonetevolve.netaccelerator;

import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashSet;
import java.util.Set;

/* loaded from: classes.dex */
public class NetAcceleratorMsg extends VivoNetEvolveMsg {
    public static final int NET_ACCELERATOR_DISABLED = 0;
    public static final int NET_ACCELERATOR_ENABLED = 1;
    private boolean mAcceleratorEnabled = false;
    private Set<Integer> mAcceleratorUids = new HashSet();

    public void setAcceleratorEnabled(boolean enabled) {
        this.mAcceleratorEnabled = enabled;
    }

    public boolean getAcceleratorEnabled() {
        return this.mAcceleratorEnabled;
    }

    public void setAcceleratorUids(Set<Integer> acceleratorUids) {
        this.mAcceleratorUids.clear();
        this.mAcceleratorUids.addAll(acceleratorUids);
    }

    public Set<Integer> getAcceleratorUids() {
        return this.mAcceleratorUids;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public int getContentLen() {
        int contentLen = 0 + 4 + 4 + 4;
        if (!this.mAcceleratorUids.isEmpty()) {
            return contentLen + (this.mAcceleratorUids.size() * 4);
        }
        return contentLen;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    /* renamed from: clone */
    public VivoNetEvolveMsg mo2849clone() {
        NetAcceleratorMsg cloneMsg = new NetAcceleratorMsg();
        cloneMsg.setMsgId(7);
        cloneMsg.setAcceleratorEnabled(this.mAcceleratorEnabled);
        if (!this.mAcceleratorUids.isEmpty()) {
            Set<Integer> acceleratorUids = new HashSet<>();
            for (Integer uid : this.mAcceleratorUids) {
                acceleratorUids.add(uid);
            }
            cloneMsg.setAcceleratorUids(acceleratorUids);
        }
        return cloneMsg;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public boolean readContentFrom(ByteBuffer byteBuffer) {
        if (byteBuffer != null) {
            try {
                if (byteBuffer.remaining() > 0) {
                    byteBuffer.order(ByteOrder.nativeOrder());
                    int acceleratorEnabledValue = byteBuffer.getInt();
                    if (1 == acceleratorEnabledValue) {
                        this.mAcceleratorEnabled = true;
                    } else {
                        this.mAcceleratorEnabled = false;
                    }
                    int acceleratorUidLen = byteBuffer.getInt();
                    Set<Integer> acceleratorUids = new HashSet<>();
                    if (acceleratorUidLen > 0) {
                        for (int i = 0; i < acceleratorUidLen; i++) {
                            int uid = byteBuffer.getInt();
                            acceleratorUids.add(Integer.valueOf(uid));
                        }
                    }
                    this.mAcceleratorUids = acceleratorUids;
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
            byteBuffer.putInt(this.mAcceleratorEnabled ? 1 : 0);
            byteBuffer.putInt(this.mAcceleratorUids.size());
            if (!this.mAcceleratorUids.isEmpty()) {
                for (Integer uid : this.mAcceleratorUids) {
                    byteBuffer.putInt(uid.intValue());
                }
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public String toString() {
        return "[NetAcceleratorEnabled = " + this.mAcceleratorEnabled + ", NetAcceleratorUids = " + this.mAcceleratorUids + "]";
    }

    public static class Factory extends VivoNetEvolveMsgFactory {
        @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory
        public VivoNetEvolveMsg buildNewInstance() {
            NetAcceleratorMsg msg = new NetAcceleratorMsg();
            msg.setMsgId(7);
            return msg;
        }
    }
}
