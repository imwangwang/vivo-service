package com.android.server.net.watchlist.vivonetevolve.vlqoe;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.TextUtils;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLStuckMonitor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoVLViewStuckMonitor extends Handler implements VivoVLStuckMonitor {
    public static final String KEY_MONITOR_APP = "monitorApp";
    public static final String KEY_NEW_CONTROL_TYPE = "newControlType";
    public static final String KEY_OLD_CONTROL_TYPE = "oldControlType";
    public static final String KEY_VCD_REASON = "vcdRea";
    private static final int MSG_EVENT_WIFI_VIEW_STUCK_CHANGED = 0;
    private static final String TAG = "VNE-VVLVSM";
    private static final String WIFI_VIEW_STUCK_ACTION = "com.vivo.wifi.uicontrol.stall.Report";
    private List<String> mConcernVLAppNames;
    private Context mContext;
    private boolean mMoniting;
    private Map<VivoVLStuckMonitor.VivoVLStuckListener, Handler> mVLStuckListeners;
    private VivoNetEvolve mVNE;
    private IntentFilter mWifiViewStuckFilter;
    private BroadcastReceiver mWifiViewStuckListener;

    private static class ViewStuckInfo {
        public String mMonitorApp;
        public String mNewControlTypeStr;
        public String mOldControlTypeStr;
        public String mVcdReason;

        private ViewStuckInfo() {
        }
    }

    public VivoVLViewStuckMonitor(Context context, Looper looper, VivoNetEvolve vne, List<String> monitorAppNames) {
        super(looper);
        this.mWifiViewStuckListener = new BroadcastReceiver() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLViewStuckMonitor.1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                String action = intent.getAction();
                if (VivoVLViewStuckMonitor.WIFI_VIEW_STUCK_ACTION.equals(action)) {
                    String monitorApp = intent.getStringExtra(VivoVLViewStuckMonitor.KEY_MONITOR_APP);
                    if (!TextUtils.isEmpty(monitorApp) && VivoVLViewStuckMonitor.this.mConcernVLAppNames.contains(monitorApp)) {
                        ViewStuckInfo info = new ViewStuckInfo();
                        info.mMonitorApp = monitorApp;
                        info.mOldControlTypeStr = intent.getStringExtra(VivoVLViewStuckMonitor.KEY_OLD_CONTROL_TYPE);
                        info.mNewControlTypeStr = intent.getStringExtra(VivoVLViewStuckMonitor.KEY_NEW_CONTROL_TYPE);
                        info.mVcdReason = intent.getStringExtra(VivoVLViewStuckMonitor.KEY_VCD_REASON);
                        VivoVLViewStuckMonitor.this.log("onWifiViewStuckChanged: mMonitorApp = " + info.mMonitorApp + ", mOldControlTypeStr = " + info.mOldControlTypeStr + ", mNewControlTypeStr = " + info.mNewControlTypeStr + ", mVcdReason = " + info.mVcdReason);
                        VivoVLViewStuckMonitor.this.sendMessage(VivoVLViewStuckMonitor.this.obtainMessage(0, info));
                    }
                }
            }
        };
        this.mMoniting = false;
        this.mConcernVLAppNames = new ArrayList();
        this.mVLStuckListeners = new ConcurrentHashMap();
        this.mContext = context;
        this.mVNE = vne;
        this.mWifiViewStuckFilter = new IntentFilter();
        this.mWifiViewStuckFilter.addAction(WIFI_VIEW_STUCK_ACTION);
        this.mConcernVLAppNames.addAll(monitorAppNames);
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) {
        switch (msg.what) {
            case 0:
                updateVLViewStuckInfo((ViewStuckInfo) msg.obj);
                break;
        }
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLStuckMonitor
    public void registerVLStuckListener(final VivoVLStuckMonitor.VivoVLStuckListener listener, final Handler handler) {
        if (listener != null && handler != null) {
            post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLViewStuckMonitor$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$registerVLStuckListener$0(listener, handler);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$registerVLStuckListener$0(VivoVLStuckMonitor.VivoVLStuckListener listener, Handler handler) {
        this.mVLStuckListeners.put(listener, handler);
        tryStartMonitorWifiStuck();
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLStuckMonitor
    public void unregisterVLStuckListener(final VivoVLStuckMonitor.VivoVLStuckListener listener) {
        if (listener == null) {
            return;
        }
        post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLViewStuckMonitor$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$unregisterVLStuckListener$1(listener);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$unregisterVLStuckListener$1(VivoVLStuckMonitor.VivoVLStuckListener listener) {
        if (this.mVLStuckListeners.containsKey(listener)) {
            this.mVLStuckListeners.remove(listener);
        }
        tryStopMonitorWifiStuck();
    }

    private void tryStartMonitorWifiStuck() {
        if (this.mMoniting || this.mVLStuckListeners.isEmpty()) {
            return;
        }
        log("tryStartMonitorWifiStuck");
        this.mContext.registerReceiver(this.mWifiViewStuckListener, this.mWifiViewStuckFilter, null, this, 2);
        this.mMoniting = true;
    }

    private void tryStopMonitorWifiStuck() {
        if (!this.mMoniting || !this.mVLStuckListeners.isEmpty()) {
            return;
        }
        log("tryStopMonitorWifiStuck");
        this.mContext.unregisterReceiver(this.mWifiViewStuckListener);
        this.mMoniting = false;
    }

    private void updateVLViewStuckInfo(ViewStuckInfo viewStuckInfo) {
        boolean isStuck = false;
        if (!viewStuckInfo.mNewControlTypeStr.equals("none")) {
            isStuck = true;
        }
        notifyVLStuckToAllListener(this.mVNE.parsePackageUid(viewStuckInfo.mMonitorApp), isStuck, null);
    }

    private void notifyVLStuckToAllListener(final int uid, final boolean isStuck, final String stuckInfo) {
        for (final VivoVLStuckMonitor.VivoVLStuckListener listener : this.mVLStuckListeners.keySet()) {
            Handler targetHandler = this.mVLStuckListeners.get(listener);
            if (targetHandler != null) {
                targetHandler.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLViewStuckMonitor$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        VivoVLViewStuckMonitor.lambda$notifyVLStuckToAllListener$2(isStuck, listener, uid, stuckInfo);
                    }
                });
            }
        }
    }

    static /* synthetic */ void lambda$notifyVLStuckToAllListener$2(boolean isStuck, VivoVLStuckMonitor.VivoVLStuckListener listener, int uid, String stuckInfo) {
        if (isStuck) {
            listener.onVLStuckStart(uid, 1, stuckInfo);
        } else {
            listener.onVLStuckEnd(uid, 1, stuckInfo);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void log(String msg) {
        VSlog.d(TAG, msg);
    }
}
