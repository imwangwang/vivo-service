package com.android.server.net.watchlist.vivonetevolve.netlink;

import com.android.server.net.watchlist.vivonetevolve.netaccelerator.NetAcceleratorMsg;
import com.android.server.net.watchlist.vivonetevolve.netdiag.NetDiagFilterMsg;
import com.android.server.net.watchlist.vivonetevolve.netdiag.NetDiagReportMsg;
import com.android.server.net.watchlist.vivonetevolve.netlimit.NetLimitConfUpdateMsg;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoKernelConnectedMsg;
import com.android.server.net.watchlist.vivonetevolve.netproc.NetProcFilterMsg;
import com.android.server.net.watchlist.vivonetevolve.netproc.NetProcReportMsg;
import com.android.server.net.watchlist.vivonetevolve.netqoe.NetQoeFilterMsg;
import com.android.server.net.watchlist.vivonetevolve.netqoe.NetQoeReportMsg;
import com.android.server.net.watchlist.vivonetevolve.netsyn.NetSynFilterMsg;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;

/* loaded from: classes.dex */
public abstract class VivoNetEvolveMsgFactory {
    public static final int MSG_ID_KERNEL_CHANNEL_CONNECTED = 0;
    public static final int MSG_ID_NETWORK_ACCELERATOR_LIST = 7;
    public static final int MSG_ID_NETWORK_DIAG_FILTER = 3;
    public static final int MSG_ID_NETWORK_DIAG_REPORT = 4;
    public static final int MSG_ID_NETWORK_PROC_FILTER = 5;
    public static final int MSG_ID_NETWORK_PROC_REPORT = 6;
    public static final int MSG_ID_NETWORK_QOE_FILTER = 8;
    public static final int MSG_ID_NETWORK_QOE_REPORT = 9;
    public static final int MSG_ID_NETWORK_SYN_FILTER = 10;
    public static final int MSG_ID_UPDATE_NET_LIMIT_CONF = 2;
    private static Map<Integer, VivoNetEvolveMsgFactory> sMsgFactories = new HashMap();

    public abstract VivoNetEvolveMsg buildNewInstance();

    static {
        sMsgFactories.put(0, new VivoKernelConnectedMsg.Factory());
        sMsgFactories.put(2, new NetLimitConfUpdateMsg.Factory());
        sMsgFactories.put(3, new NetDiagFilterMsg.Factory());
        sMsgFactories.put(4, new NetDiagReportMsg.Factory());
        sMsgFactories.put(5, new NetProcFilterMsg.Factory());
        sMsgFactories.put(6, new NetProcReportMsg.Factory());
        sMsgFactories.put(7, new NetAcceleratorMsg.Factory());
        sMsgFactories.put(8, new NetQoeFilterMsg.Factory());
        sMsgFactories.put(9, new NetQoeReportMsg.Factory());
        sMsgFactories.put(10, new NetSynFilterMsg.Factory());
    }

    public static VivoNetEvolveMsg parseMsgFrom(ByteBuffer byteBuffer) {
        if (byteBuffer != null && byteBuffer.remaining() >= 4) {
            try {
                byteBuffer.order(ByteOrder.nativeOrder());
                int msgId = byteBuffer.getInt();
                VivoNetEvolveMsgFactory factory = sMsgFactories.get(Integer.valueOf(msgId));
                if (factory != null) {
                    VivoNetEvolveMsg msg = factory.buildNewInstance();
                    msg.readContentFrom(byteBuffer);
                    return msg;
                }
                return null;
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    public static VivoNetEvolveMsg buildEmptyMsg(int msgId) {
        VivoNetEvolveMsgFactory factory = sMsgFactories.get(Integer.valueOf(msgId));
        if (factory != null) {
            VivoNetEvolveMsg msg = factory.buildNewInstance();
            return msg;
        }
        return null;
    }
}
