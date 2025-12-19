package com.android.server.net.watchlist.vivonetevolve.netlink;

import java.nio.ByteBuffer;

/* loaded from: classes.dex */
public abstract class VivoNetEvolveMsg {
    public static final int MSG_ID_LEN = 4;
    protected int mMsgId;

    @Override // 
    /* renamed from: clone, reason: merged with bridge method [inline-methods] */
    public abstract VivoNetEvolveMsg mo2849clone();

    public abstract int getContentLen();

    public abstract boolean readContentFrom(ByteBuffer byteBuffer);

    public abstract boolean writeContentTo(ByteBuffer byteBuffer);

    public void setMsgId(int msgId) {
        this.mMsgId = msgId;
    }

    public int getMsgId() {
        return this.mMsgId;
    }
}
