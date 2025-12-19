package com.android.server.net.watchlist.vivonetevolve.netlink;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetEvolveMsgDispatcher extends Handler {
    private static final int EVENT_DISTRIBUTE_MSG_TO_MODULE = 0;
    private static final String TAG = "VNE-MsgDispatcher";
    private Map<Integer, Set<VivoNetEvolveMsgHandler>> mAllMsgHandlers;
    private Context mContext;

    public VivoNetEvolveMsgDispatcher(Context context, Looper looper) {
        super(looper);
        this.mAllMsgHandlers = new HashMap();
        this.mContext = context;
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) {
        switch (msg.what) {
            case 0:
                distributeMsgToModule((VivoNetEvolveMsg) msg.obj);
                break;
        }
    }

    public void registerConcernMsg(Set<Integer> msgIds, VivoNetEvolveMsgHandler handler) {
        Set<VivoNetEvolveMsgHandler> concernHandlers;
        if (msgIds == null || msgIds.isEmpty() || handler == null) {
            return;
        }
        for (Integer msgId : msgIds) {
            if (this.mAllMsgHandlers.containsKey(msgId)) {
                concernHandlers = this.mAllMsgHandlers.get(msgId);
            } else {
                concernHandlers = new HashSet<>();
                this.mAllMsgHandlers.put(msgId, concernHandlers);
            }
            logd("msg = " + msgId + " concerned by " + handler);
            concernHandlers.add(handler);
        }
    }

    public void dispatchVneMsg(VivoNetEvolveMsg msg) {
        if (!this.mAllMsgHandlers.containsKey(Integer.valueOf(msg.getMsgId()))) {
            logd("msg = " + msg.getMsgId() + " can not dispatchVneMsg, concerned by no module");
        } else {
            sendMessage(obtainMessage(0, msg));
        }
    }

    private void distributeMsgToModule(VivoNetEvolveMsg msg) {
        Set<VivoNetEvolveMsgHandler> concernedHandlers = this.mAllMsgHandlers.get(Integer.valueOf(msg.getMsgId()));
        if (concernedHandlers != null && !concernedHandlers.isEmpty()) {
            for (VivoNetEvolveMsgHandler handler : concernedHandlers) {
                handler.handleVivoNetEvolveMsg(msg.mo2849clone());
            }
        }
    }

    private static void logd(String s) {
        VSlog.d(TAG, s);
    }
}
