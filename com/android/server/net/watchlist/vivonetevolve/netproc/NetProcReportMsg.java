package com.android.server.net.watchlist.vivonetevolve.netproc;

import android.text.TextUtils;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NetProcReportMsg extends VivoNetEvolveMsg {
    private static String LOG_TAG = "VNE-NPRMsg";
    private static final int PROC_NAME_LEN = 16;
    private String mProcName;
    private int mUid = -1;
    private int mPid = -1;
    private int mTid = -1;

    public void setUid(int uid) {
        this.mUid = uid;
    }

    public int getUid() {
        return this.mUid;
    }

    public void setPid(int pid) {
        this.mPid = pid;
    }

    public int getPid() {
        return this.mPid;
    }

    public void setTid(int tid) {
        this.mTid = tid;
    }

    public int getTid() {
        return this.mTid;
    }

    public void setProcName(String procName) {
        this.mProcName = procName;
    }

    public String getProcName() {
        return this.mProcName;
    }

    public NetProcInfo getNetProcInfo() {
        NetProcInfo info = new NetProcInfo();
        info.setUid(this.mUid);
        info.setPid(this.mPid);
        info.setTid(this.mTid);
        info.setProcName(this.mProcName);
        return info;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public int getContentLen() {
        int contentLen = 0 + 4;
        return contentLen + 12 + 16;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    /* renamed from: clone */
    public VivoNetEvolveMsg mo2849clone() {
        NetProcReportMsg cloneMsg = new NetProcReportMsg();
        cloneMsg.setMsgId(6);
        cloneMsg.setUid(this.mUid);
        cloneMsg.setPid(this.mPid);
        cloneMsg.setTid(this.mTid);
        cloneMsg.setProcName(this.mProcName);
        return cloneMsg;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public boolean readContentFrom(ByteBuffer byteBuffer) {
        if (byteBuffer != null) {
            try {
                if (byteBuffer.remaining() > 0) {
                    byteBuffer.order(ByteOrder.nativeOrder());
                    this.mUid = byteBuffer.getInt();
                    this.mPid = byteBuffer.getInt();
                    this.mTid = byteBuffer.getInt();
                    byte[] procNameBytes = new byte[16];
                    byteBuffer.get(procNameBytes, 0, 16);
                    StringBuilder procNameBuilder = new StringBuilder();
                    for (int i = 0; i < procNameBytes.length && procNameBytes[i] != 0; i++) {
                        procNameBuilder.append((char) procNameBytes[i]);
                    }
                    this.mProcName = procNameBuilder.toString();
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
            byteBuffer.putInt(this.mUid);
            byteBuffer.putInt(this.mPid);
            byteBuffer.putInt(this.mTid);
            if (!TextUtils.isEmpty(this.mProcName)) {
                byte[] procNameBytes = this.mProcName.getBytes();
                if (byteBuffer != null && byteBuffer.remaining() > procNameBytes.length) {
                    byteBuffer.order(ByteOrder.nativeOrder());
                    byteBuffer.put(procNameBytes);
                    byteBuffer.put((byte) 0);
                    return true;
                }
            }
        } catch (Exception e) {
            logd("writeContentTo" + e.getMessage());
        }
        return false;
    }

    public String toString() {
        return "[Name:" + this.mProcName + ", Uid:" + this.mUid + ", Pid:" + this.mPid + ", Tid:" + this.mTid + "]";
    }

    public static class Factory extends VivoNetEvolveMsgFactory {
        @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory
        public VivoNetEvolveMsg buildNewInstance() {
            NetProcReportMsg msg = new NetProcReportMsg();
            msg.setMsgId(6);
            return msg;
        }
    }

    protected void logd(String logStr) {
        VSlog.d(LOG_TAG, logStr);
    }
}
