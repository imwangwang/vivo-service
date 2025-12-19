package com.android.server.accessibility;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.IBinder;
import android.os.RemoteCallbackList;
import com.vivo.common.utils.VLog;
import vivo.accessibilityenhance.server.IAccessibilityEnhanceClient;

/* loaded from: classes.dex */
public class VivoAccessibilityEnhanceManager implements IVivoAccessibilityEnhanceManager {
    private static final String TAG = "VivoAccessibilityEnhanceManager";
    private IBinder mAccessibilityBinder;
    private final Context mContext;
    private final RemoteCallbackList<IAccessibilityEnhanceClient> mClientLists = new RemoteCallbackList<IAccessibilityEnhanceClient>() { // from class: com.android.server.accessibility.VivoAccessibilityEnhanceManager.1
        @Override // android.os.RemoteCallbackList
        public void onCallbackDied(IAccessibilityEnhanceClient callback) {
            VivoAccessibilityEnhanceManager.this.unbindAccessibilityEnhanceService(callback);
        }
    };
    private final Object mLock = new Object();
    private final ServiceConnection serviceConnection = new ServiceConnection() { // from class: com.android.server.accessibility.VivoAccessibilityEnhanceManager.2
        @Override // android.content.ServiceConnection
        public void onServiceConnected(ComponentName componentName, IBinder binder) {
            VivoAccessibilityEnhanceManager.this.mAccessibilityBinder = binder;
            VivoAccessibilityEnhanceManager.this.handleSuccessCallback(null, binder);
        }

        @Override // android.content.ServiceConnection
        public void onServiceDisconnected(ComponentName componentName) {
            VivoAccessibilityEnhanceManager.this.mAccessibilityBinder = null;
            VivoAccessibilityEnhanceManager.this.handleFailCallback();
        }
    };

    public VivoAccessibilityEnhanceManager(Context context) {
        this.mContext = context;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSuccessCallback(IAccessibilityEnhanceClient client, IBinder binder) {
        VLog.d(TAG, "handleSuccessCallback executed");
        if (binder == null) {
            VLog.w(TAG, "handleSuccessCallback is not executed ,binder is null");
            return;
        }
        try {
            if (client != null) {
                client.notifyServicesStateChanged(binder, false);
                return;
            }
            synchronized (this.mLock) {
                try {
                    int count = this.mClientLists.beginBroadcast();
                    for (int index = 0; index < count; index++) {
                        IAccessibilityEnhanceClient enhanceClient = this.mClientLists.getBroadcastItem(index);
                        enhanceClient.notifyServicesStateChanged(binder, false);
                    }
                } finally {
                    this.mClientLists.finishBroadcast();
                }
            }
        } catch (Exception e) {
            VLog.e(TAG, "fail to execute handleSuccessCallback Exception is", e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleFailCallback() {
        VLog.d(TAG, "handleFailCallback executed");
        try {
            synchronized (this.mLock) {
                try {
                    int count = this.mClientLists.beginBroadcast();
                    for (int i = 0; i < count; i++) {
                        IAccessibilityEnhanceClient broadcastItem = this.mClientLists.getBroadcastItem(i);
                        broadcastItem.notifyServicesStateChanged((IBinder) null, true);
                    }
                } finally {
                    this.mClientLists.finishBroadcast();
                }
            }
        } catch (Exception e) {
            VLog.e(TAG, "fail to execute handleFailCallback Exception is", e);
        }
    }

    public void bindAccessibilityEnhanceService(IAccessibilityEnhanceClient client) {
        synchronized (this.mLock) {
            this.mClientLists.register(client);
            if (this.mAccessibilityBinder != null) {
                VLog.d(TAG, "bindAccessibilityEnhanceService is not executed ,binder is already exists");
                handleSuccessCallback(client, this.mAccessibilityBinder);
                return;
            }
            Intent intent = new Intent("vivo.accessibility.enhance.server");
            intent.setPackage("com.vivo.accessibilityenhance");
            try {
                this.mContext.bindService(intent, this.serviceConnection, 1);
            } catch (Throwable e) {
                VLog.e(TAG, "bindService failed", e);
            }
        }
    }

    public void unbindAccessibilityEnhanceService(IAccessibilityEnhanceClient client) {
        synchronized (this.mLock) {
            this.mClientLists.unregister(client);
            int count = this.mClientLists.beginBroadcast();
            this.mClientLists.finishBroadcast();
            if (count != 0) {
                VLog.d(TAG, "unbindService not executed ,some clients are still using");
            } else {
                if (this.mAccessibilityBinder == null) {
                    VLog.w(TAG, "do not need unbindService, binder is not exists");
                    return;
                }
                try {
                    this.mContext.unbindService(this.serviceConnection);
                } finally {
                    try {
                    } finally {
                    }
                }
            }
        }
    }
}
