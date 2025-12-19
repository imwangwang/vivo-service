package com.android.server.net.watchlist.vivonetevolve.netqoe;

import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NetQoeReportMsg extends VivoNetEvolveMsg {
    private static String LOG_TAG = "VNE-NQRMsg";
    public static final int QOE_REPORT_TYPE_EXCEPTION = 3;
    public static final int QOE_REPORT_TYPE_NONE = 0;
    public static final int QOE_REPORT_TYPE_SOCKDESTROY = 1;
    public static final int QOE_REPORT_TYPE_SOCKDETAIL = 2;
    private int mReportType = 0;
    private Map<NetQoeSocket, NetQoeRecord> mNetQoeRecords = new HashMap();

    public void setReportType(int reportType) {
        this.mReportType = reportType;
    }

    public int getReportType() {
        return this.mReportType;
    }

    public void setNetQoeRecords(Map<NetQoeSocket, NetQoeRecord> netQoeRecords) {
        this.mNetQoeRecords.clear();
        if (netQoeRecords != null && !netQoeRecords.isEmpty()) {
            this.mNetQoeRecords.putAll(netQoeRecords);
        }
    }

    public Map<NetQoeSocket, NetQoeRecord> getNetQoeRecords() {
        return this.mNetQoeRecords;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public int getContentLen() {
        int contentLen = 0 + 4 + 4 + 4;
        if (!this.mNetQoeRecords.isEmpty()) {
            return contentLen + (this.mNetQoeRecords.size() * (NetQoeSocket.getContentLen() + NetQoeRecord.getContentLen()));
        }
        return contentLen;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    /* renamed from: clone */
    public VivoNetEvolveMsg mo2849clone() {
        NetQoeReportMsg cloneMsg = new NetQoeReportMsg();
        cloneMsg.setMsgId(9);
        cloneMsg.setReportType(this.mReportType);
        if (!this.mNetQoeRecords.isEmpty()) {
            for (NetQoeSocket socket : this.mNetQoeRecords.keySet()) {
                cloneMsg.mNetQoeRecords.put(socket.m2881clone(), this.mNetQoeRecords.get(socket).m2880clone());
            }
        }
        return cloneMsg;
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg
    public boolean readContentFrom(ByteBuffer byteBuffer) {
        if (byteBuffer != null) {
            try {
                if (byteBuffer.remaining() > 0) {
                    byteBuffer.order(ByteOrder.nativeOrder());
                    this.mReportType = byteBuffer.getInt();
                    int recordNum = byteBuffer.getInt();
                    if (byteBuffer.remaining() >= (NetQoeSocket.getContentLen() + NetQoeRecord.getContentLen()) * recordNum) {
                        for (int i = 0; i < recordNum; i++) {
                            NetQoeSocket socket = new NetQoeSocket();
                            socket.readContentFrom(byteBuffer);
                            NetQoeRecord record = new NetQoeRecord();
                            record.readContentFrom(byteBuffer);
                            this.mNetQoeRecords.put(socket, record);
                        }
                        return true;
                    }
                    return true;
                }
                return false;
            } catch (Exception e) {
                logd("readContentFrom" + e.getMessage());
                return false;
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
            byteBuffer.putInt(this.mReportType);
            byteBuffer.putInt(this.mNetQoeRecords.size());
            if (!this.mNetQoeRecords.isEmpty()) {
                for (NetQoeSocket socket : this.mNetQoeRecords.keySet()) {
                    socket.writeContentTo(byteBuffer);
                    this.mNetQoeRecords.get(socket).writeContentTo(byteBuffer);
                }
                return true;
            }
            return true;
        } catch (Exception e) {
            logd("writeContentTo" + e.getMessage());
            return false;
        }
    }

    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("{T[").append(this.mReportType).append("]\n");
        for (NetQoeSocket socket : this.mNetQoeRecords.keySet()) {
            sb.append("S[").append(socket.toString()).append("] = ").append("R[").append(this.mNetQoeRecords.get(socket).toString()).append("]").append("\n");
        }
        sb.append("}");
        return sb.toString();
    }

    public static class Factory extends VivoNetEvolveMsgFactory {
        @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory
        public VivoNetEvolveMsg buildNewInstance() {
            NetQoeReportMsg msg = new NetQoeReportMsg();
            msg.setMsgId(9);
            return msg;
        }
    }

    protected void logd(String logStr) {
        VSlog.d(LOG_TAG, logStr);
    }
}
