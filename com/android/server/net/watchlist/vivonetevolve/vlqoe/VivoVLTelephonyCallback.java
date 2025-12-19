package com.android.server.net.watchlist.vivonetevolve.vlqoe;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.telephony.IVivoVideoStallCallback;
import android.telephony.VivoTelephonyManager;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoVLTelephonyCallback extends Handler {
    public static final int AUDIO_STUCK_END = 1;
    public static final int AUDIO_STUCK_START = 0;
    private static String TAG = "VVL-VVLTCB";
    private Context mContext;
    private boolean mMoniting;
    private Map<VLTelephonyAudioStuckListener, Handler> mVLAudioStuckListeners;
    private Map<VLTelephonyScenarioListener, Handler> mVLScenarioListeners;
    private VivoTelephonyManager mVivoTelephonyManager;
    private VivoVideoStallCallback mVivoVideoStallCallback;

    public interface VLTelephonyAudioStuckListener {
        void onTelephonyAudioStuckChanged(int i, String str);
    }

    public interface VLTelephonyScenarioListener {
        void onTelephonyVLScenarioChanged(int i);
    }

    public class VivoVideoStallCallback extends IVivoVideoStallCallback.Stub implements IVivoVideoStallCallback {
        public VivoVideoStallCallback() {
        }

        public void onVideoScenarioChanged(final int scenarios) {
            VivoVLTelephonyCallback.this.log("onVideoScenarioChanged: " + scenarios);
            VivoVLTelephonyCallback.this.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLTelephonyCallback$VivoVideoStallCallback$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onVideoScenarioChanged$0(scenarios);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onVideoScenarioChanged$0(int scenarios) {
            VivoVLTelephonyCallback.this.notifyVLScenarioToAllListener(scenarios);
        }

        public void onVideoStall(final String videoStallInfo) {
            VivoVLTelephonyCallback.this.log("onVideoStall: " + videoStallInfo);
            VivoVLTelephonyCallback.this.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLTelephonyCallback$VivoVideoStallCallback$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onVideoStall$1(videoStallInfo);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onVideoStall$1(String videoStallInfo) {
            VivoVLTelephonyCallback.this.notifyVLAudioStuckToAllListener(0, videoStallInfo);
        }

        public void onVideoRecover(final String videoRecoverInfo) {
            VivoVLTelephonyCallback.this.log("onVideoRecover: " + videoRecoverInfo);
            VivoVLTelephonyCallback.this.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLTelephonyCallback$VivoVideoStallCallback$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onVideoRecover$2(videoRecoverInfo);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onVideoRecover$2(String videoRecoverInfo) {
            VivoVLTelephonyCallback.this.notifyVLAudioStuckToAllListener(1, videoRecoverInfo);
        }
    }

    public VivoVLTelephonyCallback(Context context, Looper looper, VivoTelephonyManager vivoTelephonyManager) {
        super(looper);
        this.mMoniting = false;
        this.mVLScenarioListeners = new ConcurrentHashMap();
        this.mVLAudioStuckListeners = new ConcurrentHashMap();
        this.mContext = context;
        this.mVivoTelephonyManager = vivoTelephonyManager;
        this.mVivoVideoStallCallback = new VivoVideoStallCallback();
    }

    public void registerVLScenarioListener(final VLTelephonyScenarioListener listener, final Handler handler) {
        if (listener != null && handler != null) {
            post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLTelephonyCallback$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$registerVLScenarioListener$0(listener, handler);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$registerVLScenarioListener$0(VLTelephonyScenarioListener listener, Handler handler) {
        this.mVLScenarioListeners.put(listener, handler);
        if (!this.mMoniting) {
            tryStartMonitorTelephonyInfo();
        }
    }

    public void unregisterVLScenarioListener(final VLTelephonyScenarioListener listener) {
        if (listener == null) {
            return;
        }
        post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLTelephonyCallback$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$unregisterVLScenarioListener$1(listener);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$unregisterVLScenarioListener$1(VLTelephonyScenarioListener listener) {
        if (this.mVLScenarioListeners.containsKey(listener)) {
            this.mVLScenarioListeners.remove(listener);
        }
        tryStopMonitorTeleophonyInfo();
    }

    public void registerVLAudioStuckListener(final VLTelephonyAudioStuckListener listener, final Handler handler) {
        if (listener != null && handler != null) {
            post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLTelephonyCallback$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$registerVLAudioStuckListener$2(listener, handler);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$registerVLAudioStuckListener$2(VLTelephonyAudioStuckListener listener, Handler handler) {
        this.mVLAudioStuckListeners.put(listener, handler);
        if (!this.mMoniting) {
            tryStartMonitorTelephonyInfo();
        }
    }

    public void unregisterVLAudioStuckListener(final VLTelephonyAudioStuckListener listener) {
        if (listener == null) {
            return;
        }
        post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLTelephonyCallback$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$unregisterVLAudioStuckListener$3(listener);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$unregisterVLAudioStuckListener$3(VLTelephonyAudioStuckListener listener) {
        if (this.mVLAudioStuckListeners.containsKey(listener)) {
            this.mVLAudioStuckListeners.remove(listener);
        }
        tryStopMonitorTeleophonyInfo();
    }

    private void tryStartMonitorTelephonyInfo() {
        if (this.mMoniting) {
            return;
        }
        if (this.mVLScenarioListeners.isEmpty() && this.mVLAudioStuckListeners.isEmpty()) {
            return;
        }
        try {
            log("tryStartMonitorTelephonyInfo");
            this.mVivoTelephonyManager.registerVivoVideoStallCallback(this.mVivoVideoStallCallback);
            this.mMoniting = true;
        } catch (Exception e) {
        }
    }

    private void tryStopMonitorTeleophonyInfo() {
        if (!this.mMoniting || !this.mVLScenarioListeners.isEmpty() || !this.mVLAudioStuckListeners.isEmpty()) {
            return;
        }
        try {
            log("tryStopMonitorTeleophonyInfo");
            this.mVivoTelephonyManager.unregisterVivoVideoStallCallback(this.mVivoVideoStallCallback);
            this.mMoniting = false;
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyVLScenarioToAllListener(final int vlScenarios) {
        for (final VLTelephonyScenarioListener listener : this.mVLScenarioListeners.keySet()) {
            Handler targetHandler = this.mVLScenarioListeners.get(listener);
            if (targetHandler != null) {
                targetHandler.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLTelephonyCallback$$ExternalSyntheticLambda3
                    @Override // java.lang.Runnable
                    public final void run() {
                        listener.onTelephonyVLScenarioChanged(vlScenarios);
                    }
                });
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyVLAudioStuckToAllListener(final int changeType, final String stuckInfo) {
        for (final VLTelephonyAudioStuckListener listener : this.mVLAudioStuckListeners.keySet()) {
            Handler targetHandler = this.mVLAudioStuckListeners.get(listener);
            if (targetHandler != null) {
                targetHandler.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLTelephonyCallback$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        listener.onTelephonyAudioStuckChanged(changeType, stuckInfo);
                    }
                });
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void log(String msg) {
        VSlog.d(TAG, msg);
    }
}
