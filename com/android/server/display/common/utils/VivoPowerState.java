package com.android.server.display.common.utils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import com.android.server.display.common.callback.IPowerStateCallback;
import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoPowerState {
    static final String TAG = "VivoPowerState";
    private final Context mContext;
    private ScreenStatusReceiver mScreenStatusReceiver;
    private static volatile VivoPowerState mVivoPowerState = null;
    public static int SCREEN_OFF = 0;
    public static int SCREEN_ON = 1;
    private static final ArrayList<IPowerStateCallback> mPowerStateListeners = new ArrayList<>();
    private Object mPowerLock = new Object();
    private int mScreenState = -1;
    private boolean mScreenOn = true;

    private VivoPowerState(Context context) {
        this.mContext = context;
        registScreenStatusReceiver();
    }

    public static VivoPowerState getInstance(Context context) {
        VivoPowerState vivoPowerState;
        synchronized (VivoPowerState.class) {
            if (mVivoPowerState == null) {
                mVivoPowerState = new VivoPowerState(context);
            }
            vivoPowerState = mVivoPowerState;
        }
        return vivoPowerState;
    }

    class ScreenStatusReceiver extends BroadcastReceiver {
        ScreenStatusReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if ("android.intent.action.SCREEN_ON".equals(action)) {
                if (!VivoPowerState.this.mScreenOn) {
                    VivoPowerState.this.mScreenOn = true;
                    synchronized (VivoPowerState.mPowerStateListeners) {
                        for (int i = VivoPowerState.mPowerStateListeners.size() - 1; i >= 0; i--) {
                            IPowerStateCallback listener = (IPowerStateCallback) VivoPowerState.mPowerStateListeners.get(i);
                            listener.onPowerOn();
                            listener.onScreenStatusChanged(context, intent);
                        }
                    }
                    return;
                }
                return;
            }
            if ("android.intent.action.SCREEN_OFF".equals(action)) {
                if (VivoPowerState.this.mScreenOn) {
                    VivoPowerState.this.mScreenOn = false;
                    synchronized (VivoPowerState.mPowerStateListeners) {
                        for (int i2 = VivoPowerState.mPowerStateListeners.size() - 1; i2 >= 0; i2--) {
                            IPowerStateCallback listener2 = (IPowerStateCallback) VivoPowerState.mPowerStateListeners.get(i2);
                            listener2.onPowerOff();
                            listener2.onScreenStatusChanged(context, intent);
                        }
                    }
                    return;
                }
                return;
            }
            if ("android.intent.action.USER_PRESENT".equals(action)) {
                synchronized (VivoPowerState.mPowerStateListeners) {
                    for (int i3 = VivoPowerState.mPowerStateListeners.size() - 1; i3 >= 0; i3--) {
                        ((IPowerStateCallback) VivoPowerState.mPowerStateListeners.get(i3)).onScreenStatusChanged(context, intent);
                    }
                }
            }
        }
    }

    private void registScreenStatusReceiver() {
        this.mScreenStatusReceiver = new ScreenStatusReceiver();
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.BOOT_COMPLETED");
        intentFilter.addAction("android.intent.action.SCREEN_ON");
        intentFilter.addAction("android.intent.action.SCREEN_OFF");
        intentFilter.addAction("android.intent.action.USER_PRESENT");
        this.mContext.registerReceiver(this.mScreenStatusReceiver, intentFilter, 2);
    }

    private void unregistScreenStatusReceiver() {
        if (this.mScreenStatusReceiver != null) {
            this.mContext.unregisterReceiver(this.mScreenStatusReceiver);
        }
    }

    public static void registerPowerListener(IPowerStateCallback listener) {
        synchronized (mPowerStateListeners) {
            if (!mPowerStateListeners.contains(listener)) {
                mPowerStateListeners.add(listener);
                VSlog.d(TAG, "registerPowerListener:  " + listener);
            }
        }
    }

    public static void unregisterPowerListener(IPowerStateCallback listener) {
        synchronized (mPowerStateListeners) {
            if (mPowerStateListeners.contains(listener)) {
                mPowerStateListeners.remove(listener);
                VSlog.d(TAG, "unregisterPowerListener:  " + listener);
            }
        }
    }
}
