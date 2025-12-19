package com.android.server.usb;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoUsbDeviceManagerImpl implements IVivoUsbDeviceManager {
    static final String ACTION_BBKLOG_CHANGED = "android.vivo.bbklog.action.CHANGED";
    static final String TAG = "VivoUsbDeviceManager";
    private Context mContext;
    private UsbDeviceManager mUsbDeviceManager;

    public VivoUsbDeviceManagerImpl(UsbDeviceManager usbDeviceManager, Context context) {
        this.mContext = context;
        this.mUsbDeviceManager = usbDeviceManager;
        registerBbklogReceiver();
    }

    private void registerBbklogReceiver() {
        BroadcastReceiver bbklogReceiver = new BroadcastReceiver() { // from class: com.android.server.usb.VivoUsbDeviceManagerImpl.1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                boolean status = "on".equals(intent.getStringExtra("adblog_status"));
                VSlog.d(VivoUsbDeviceManagerImpl.TAG, "*****SWITCH LOG TO " + status);
                UsbDeviceManager unused = VivoUsbDeviceManagerImpl.this.mUsbDeviceManager;
                UsbDeviceManager.DEBUG = status;
            }
        };
        this.mContext.registerReceiver(bbklogReceiver, new IntentFilter("android.vivo.bbklog.action.CHANGED"), 2);
    }

    public void dummy() {
    }
}
