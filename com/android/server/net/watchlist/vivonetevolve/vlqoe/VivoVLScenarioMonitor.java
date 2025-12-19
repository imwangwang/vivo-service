package com.android.server.net.watchlist.vivonetevolve.vlqoe;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLTelephonyCallback;
import com.vivo.services.qos.scene.SceneConstants;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoVLScenarioMonitor extends Handler {
    private static final int MSG_EVENT_UPDATE_VL_SCENARIO = 1;
    private static final int SCENARIO_EXIT = 4;
    private static final int SCENARIO_LIVE = 0;
    private static final int SCENARIO_LIVE_TO_NONVIDEO = 3;
    private static final int SCENARIO_SV = 2;
    private static final int SCENARIO_SV_TO_NONVIDEO = 1;
    public static final int SCEN_TYPE_LIVE = 2;
    public static final int SCEN_TYPE_NONE = 0;
    public static final int SCEN_TYPE_VIDEO = 1;
    private static final String TAG = "VNE-VVLSM";
    private Context mContext;
    private int mCurVLScenario;
    private boolean mMoniting;
    private VivoVLTelephonyCallback mTelephonyCB;
    private VivoVLTelephonyCallback.VLTelephonyScenarioListener mTelephonyScenarioListener;
    private Map<VLScenarioListener, Handler> mVLScenarioListeners;

    public interface VLScenarioListener {
        void onVLScenarioChanged(int i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0(int newScenario) {
        sendMessage(obtainMessage(1, newScenario, 0));
    }

    public VivoVLScenarioMonitor(Context context, Looper looper, VivoVLTelephonyCallback telephonyCB) {
        super(looper);
        this.mTelephonyScenarioListener = new VivoVLTelephonyCallback.VLTelephonyScenarioListener() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLScenarioMonitor$$ExternalSyntheticLambda3
            @Override // com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLTelephonyCallback.VLTelephonyScenarioListener
            public final void onTelephonyVLScenarioChanged(int i) {
                this.f$0.lambda$new$0(i);
            }
        };
        this.mMoniting = false;
        this.mCurVLScenario = 0;
        this.mVLScenarioListeners = new ConcurrentHashMap();
        this.mContext = context;
        this.mTelephonyCB = telephonyCB;
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) {
        switch (msg.what) {
            case 1:
                updateCurrentVLScenario(msg.arg1);
                break;
        }
    }

    public void registerVLScenarioListener(final VLScenarioListener listener, final Handler handler) {
        if (listener != null && handler != null) {
            post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLScenarioMonitor$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$registerVLScenarioListener$1(listener, handler);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$registerVLScenarioListener$1(VLScenarioListener listener, Handler handler) {
        this.mVLScenarioListeners.put(listener, handler);
        if (this.mMoniting) {
            notifyVLScenarioToListener(listener);
        } else {
            tryStartMonitorScenario();
        }
    }

    public void unregisterVLScenarioListener(final VLScenarioListener listener) {
        if (listener == null) {
            return;
        }
        post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLScenarioMonitor$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$unregisterVLScenarioListener$2(listener);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$unregisterVLScenarioListener$2(VLScenarioListener listener) {
        if (this.mVLScenarioListeners.containsKey(listener)) {
            this.mVLScenarioListeners.remove(listener);
        }
        tryStopMonitorScenario();
    }

    private void tryStartMonitorScenario() {
        if (this.mMoniting || this.mVLScenarioListeners.isEmpty()) {
            return;
        }
        log("tryStartMonitorScenario");
        this.mTelephonyCB.registerVLScenarioListener(this.mTelephonyScenarioListener, this);
        this.mCurVLScenario = 0;
        this.mMoniting = true;
    }

    private void tryStopMonitorScenario() {
        if (!this.mMoniting || !this.mVLScenarioListeners.isEmpty()) {
            return;
        }
        log("tryStopMonitorScenario");
        this.mTelephonyCB.unregisterVLScenarioListener(this.mTelephonyScenarioListener);
        this.mCurVLScenario = 0;
        this.mMoniting = false;
    }

    private void updateCurrentVLScenario(int newTelephonyScenarios) {
        int newVLScenario;
        if (2 == newTelephonyScenarios) {
            newVLScenario = 1;
        } else if (newTelephonyScenarios == 0) {
            newVLScenario = 2;
        } else {
            newVLScenario = 0;
        }
        if (newVLScenario != this.mCurVLScenario) {
            this.mCurVLScenario = newVLScenario;
            notifyVLScenarioToAllListener();
        }
    }

    private void notifyVLScenarioToListener(final VLScenarioListener listener) {
        Handler targetHandler;
        if (this.mVLScenarioListeners.containsKey(listener) && (targetHandler = this.mVLScenarioListeners.get(listener)) != null) {
            targetHandler.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLScenarioMonitor$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$notifyVLScenarioToListener$3(listener);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyVLScenarioToListener$3(VLScenarioListener listener) {
        listener.onVLScenarioChanged(this.mCurVLScenario);
    }

    private void notifyVLScenarioToAllListener() {
        for (final VLScenarioListener listener : this.mVLScenarioListeners.keySet()) {
            Handler targetHandler = this.mVLScenarioListeners.get(listener);
            if (targetHandler != null) {
                targetHandler.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLScenarioMonitor$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$notifyVLScenarioToAllListener$4(listener);
                    }
                });
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyVLScenarioToAllListener$4(VLScenarioListener listener) {
        listener.onVLScenarioChanged(this.mCurVLScenario);
    }

    public static String getTelephonyVLScenarioString(int scenario) {
        switch (scenario) {
            case 0:
                return "live";
            case 1:
                return "video->none";
            case 2:
                return SceneConstants.CameraModuleId.VIDEO_ID;
            case 3:
                return "live->none";
            case 4:
                return "exit";
            default:
                return "unknown";
        }
    }

    public static String getVNEVLScenarioString(int scenario) {
        switch (scenario) {
            case 0:
                return "none";
            case 1:
                return SceneConstants.CameraModuleId.VIDEO_ID;
            case 2:
                return "live";
            default:
                return "unknown";
        }
    }

    private void sendUniqueMessage(Message message, long delay) {
        if (hasMessages(message.what)) {
            removeMessages(message.what);
        }
        if (delay > 0) {
            sendMessageDelayed(message, delay);
        } else {
            sendMessage(message);
        }
    }

    private void log(String msg) {
        VSlog.d(TAG, msg);
    }
}
