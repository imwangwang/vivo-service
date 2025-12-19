package com.android.server.net.watchlist.vivonetevolve.netlink;

import java.nio.ByteBuffer;

/* loaded from: classes.dex */
public class VivoKernelConnectedMsg extends VivoNetEvolveMsg {
    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public int getContentLen() {
        return 0;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    /* renamed from: clone */
    public VivoNetEvolveMsg mo2849clone() {
        VivoKernelConnectedMsg cloneMsg = new VivoKernelConnectedMsg();
        cloneMsg.setMsgId(0);
        return cloneMsg;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public boolean readContentFrom(ByteBuffer byteBuffer) {
        return false;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public boolean writeContentTo(ByteBuffer byteBuffer) {
        return false;
    }

    public static class Factory extends VivoNetEvolveMsgFactory {
        @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory
        public VivoNetEvolveMsg buildNewInstance() {
            VivoKernelConnectedMsg msg = new VivoKernelConnectedMsg();
            msg.setMsgId(0);
            return msg;
        }
    }
}
