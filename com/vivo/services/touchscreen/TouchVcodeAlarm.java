package com.vivo.services.touchscreen;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.SystemClock;
import android.os.SystemProperties;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class TouchVcodeAlarm {
    private static final String TAG = "BBKTouchVcodeAlarm";
    static final String TOUCH_DATA_COLLECT_ACTION = "android.intent.action.touchscreen.vcode";
    private static Handler mHandler;
    private static AlarmManager mManager;
    private static PendingIntent mPendingIntent;
    private static final long VCD_DAY_REPORT_PERIOD = SystemProperties.getLong("sys.touch.vcd.period", 86400000);
    private static ArrayList<Integer> vcodeEventArray = new ArrayList<>();
    private static final BroadcastReceiver mReceiver = new BroadcastReceiver() { // from class: com.vivo.services.touchscreen.TouchVcodeAlarm.1
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (action.equals(TouchVcodeAlarm.TOUCH_DATA_COLLECT_ACTION)) {
                VSlog.i(TouchVcodeAlarm.TAG, "receive TOUCH_DATA_COLLECT_ACTION");
                TouchVcodeAlarm.notifyTouchVcodeHandler();
                TouchVcodeAlarm.mManager.setExact(2, SystemClock.elapsedRealtime() + TouchVcodeAlarm.VCD_DAY_REPORT_PERIOD, TouchVcodeAlarm.mPendingIntent);
            }
        }
    };

    private static void regiterBroadcastReceiver(Context context) {
        IntentFilter filter = new IntentFilter();
        filter.addAction(TOUCH_DATA_COLLECT_ACTION);
        context.registerReceiver(mReceiver, filter, 2);
    }

    public static void startAlarm(Context context, Handler handler) {
        VSlog.i(TAG, "startAlarm! repeat period " + VCD_DAY_REPORT_PERIOD);
        mHandler = handler;
        mManager = (AlarmManager) context.getSystemService("alarm");
        Intent intent = new Intent(TOUCH_DATA_COLLECT_ACTION);
        mPendingIntent = PendingIntent.getBroadcast(context, 0, intent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
        regiterBroadcastReceiver(context);
        mManager.setExact(2, SystemClock.elapsedRealtime() + VCD_DAY_REPORT_PERIOD, mPendingIntent);
    }

    public static void cancelAlarm(Context context) {
        AlarmManager manager = (AlarmManager) context.getSystemService("alarm");
        manager.cancel(mPendingIntent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void notifyTouchVcodeHandler() {
        if (mHandler != null) {
            VSlog.i(TAG, "notifyTouchVcodeHandler start send msg");
            for (int i = 0; i < vcodeEventArray.size(); i++) {
                mHandler.sendMessage(mHandler.obtainMessage(vcodeEventArray.get(i).intValue()));
            }
            return;
        }
        VSlog.e(TAG, "mHandler is null , return !");
    }

    public static void addEventIdToArray(int eventId) {
        VSlog.i(TAG, "addEventIdToArray eventId = " + eventId);
        vcodeEventArray.add(Integer.valueOf(eventId));
    }
}
