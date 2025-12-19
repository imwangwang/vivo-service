package com.vivo.services.vivolight;

import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.HashMap;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoLightInfoParse {
    private static final String DURAION = "duration";
    private static final String END_WAY = "end_way";
    private static final String KEY_VLIGHT_MAP = "vlight_map";
    public static final int MSG_INCOMING_C_D = 1;
    public static final int MSG_NOTIFICATION_C_D = 2;
    public static final String TAG = "DynamicLight-VCD";
    private static final String VCD_THREAD_NAME = "VLCD";
    private CDHandler mCDHandler;
    private VCDMap incomingMap = new VCDMap(1);
    private VCDMap notificationMap = new VCDMap(2);
    private HandlerThread mCDThread = new HandlerThread(VCD_THREAD_NAME);

    public VivoLightInfoParse() {
        this.mCDThread.start();
        this.mCDHandler = new CDHandler(this.mCDThread.getLooper());
    }

    public static HashMap<String, String> createIncomigHashMap(int endway, long durationMs) {
        HashMap<String, String> dataMap = new HashMap<>();
        dataMap.put(END_WAY, String.valueOf(endway));
        dataMap.put("duration", String.valueOf(durationMs));
        return dataMap;
    }

    public static HashMap<String, String> createNotifictaionHashMap(int endway, long durationMs) {
        HashMap<String, String> dataMap = new HashMap<>();
        dataMap.put(END_WAY, String.valueOf(endway));
        dataMap.put("duration", String.valueOf(durationMs));
        return dataMap;
    }

    public void systemToSendMessage(HashMap<String, String> vlightMap, int msg_type) {
        if (vlightMap == null) {
            VSlog.e(TAG, "VCD data error");
            return;
        }
        if (msg_type != 1 && msg_type != 2) {
            VSlog.e(TAG, "Invalid msg tyep: " + msg_type);
            return;
        }
        Message msg = this.mCDHandler.obtainMessage(msg_type);
        Bundle bundle = new Bundle();
        bundle.putSerializable(KEY_VLIGHT_MAP, vlightMap);
        msg.setData(bundle);
        this.mCDHandler.sendMessageDelayed(msg, 0L);
    }

    private class CDHandler extends Handler {
        public CDHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    VivoLightInfoParse.this.incomingMap.reportMsg(msg);
                    break;
                case 2:
                    VivoLightInfoParse.this.notificationMap.reportMsg(msg);
                    break;
                default:
                    VSlog.d(VivoLightInfoParse.TAG, "Invalid message type");
                    break;
            }
        }
    }

    private final class VCDMap {
        private static final String MODULE_ID = "F828";
        private String eventId;
        private int msgType;

        public VCDMap(int msgType) {
            this.msgType = msgType;
            if (msgType == 1) {
                this.eventId = "F828|10001";
            } else {
                this.eventId = "F828|10002";
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void reportMsg(Message message) {
            try {
                HashMap<String, String> vibratorMap = (HashMap) message.getData().getSerializable(VivoLightInfoParse.KEY_VLIGHT_MAP);
                VSlog.d(VivoLightInfoParse.TAG, "VCD full, vlight Map=" + vibratorMap);
                EventTransfer.getInstance().singleEvent(MODULE_ID, this.eventId, System.currentTimeMillis(), 0L, vibratorMap);
            } catch (Exception e) {
                VSlog.e(VivoLightInfoParse.TAG, "set VCD vlight error;" + e);
            }
        }
    }
}
