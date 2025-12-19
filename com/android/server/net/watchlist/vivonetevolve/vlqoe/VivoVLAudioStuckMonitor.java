package com.android.server.net.watchlist.vivonetevolve.vlqoe;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.TextUtils;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLStuckMonitor;
import com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLTelephonyCallback;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoVLAudioStuckMonitor extends Handler implements VivoVLStuckMonitor {
    private static final int MSG_EVENT_TELEPHONY_AUDIO_STUCK_CHANGED = 0;
    private static final String TAG = "VNE-VVLASM";
    private List<String> mConcernVLAppNames;
    private Context mContext;
    private boolean mMoniting;
    private VivoVLTelephonyCallback.VLTelephonyAudioStuckListener mTelephonyAudioStuckListener;
    private VivoVLTelephonyCallback mTelephonyCB;
    private Map<VivoVLStuckMonitor.VivoVLStuckListener, Handler> mVLStuckListeners;
    private VivoNetEvolve mVNE;

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0(int changeType, String stuckInfo) {
        sendMessage(obtainMessage(0, changeType, 0, stuckInfo));
    }

    public VivoVLAudioStuckMonitor(Context context, Looper looper, VivoNetEvolve vne, VivoVLTelephonyCallback telephonyCB, List<String> monitorAppNames) {
        super(looper);
        this.mTelephonyAudioStuckListener = new VivoVLTelephonyCallback.VLTelephonyAudioStuckListener() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLAudioStuckMonitor$$ExternalSyntheticLambda2
            @Override // com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLTelephonyCallback.VLTelephonyAudioStuckListener
            public final void onTelephonyAudioStuckChanged(int i, String str) {
                this.f$0.lambda$new$0(i, str);
            }
        };
        this.mMoniting = false;
        this.mConcernVLAppNames = new ArrayList();
        this.mVLStuckListeners = new ConcurrentHashMap();
        this.mContext = context;
        this.mVNE = vne;
        this.mTelephonyCB = telephonyCB;
        this.mConcernVLAppNames.addAll(monitorAppNames);
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) {
        switch (msg.what) {
            case 0:
                updateVLAudioStuckInfo(msg.arg1, (String) msg.obj);
                break;
        }
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLStuckMonitor
    public void registerVLStuckListener(final VivoVLStuckMonitor.VivoVLStuckListener listener, final Handler handler) {
        if (listener != null && handler != null) {
            post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLAudioStuckMonitor$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$registerVLStuckListener$1(listener, handler);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$registerVLStuckListener$1(VivoVLStuckMonitor.VivoVLStuckListener listener, Handler handler) {
        this.mVLStuckListeners.put(listener, handler);
        tryStartMonitorAudioStuck();
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLStuckMonitor
    public void unregisterVLStuckListener(final VivoVLStuckMonitor.VivoVLStuckListener listener) {
        if (listener == null) {
            return;
        }
        post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLAudioStuckMonitor$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$unregisterVLStuckListener$2(listener);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$unregisterVLStuckListener$2(VivoVLStuckMonitor.VivoVLStuckListener listener) {
        if (this.mVLStuckListeners.containsKey(listener)) {
            this.mVLStuckListeners.remove(listener);
        }
        tryStopMonitorAudioStuck();
    }

    private void tryStartMonitorAudioStuck() {
        if (this.mMoniting || this.mVLStuckListeners.isEmpty()) {
            return;
        }
        log("tryStartMonitorAudioStuck");
        this.mTelephonyCB.registerVLAudioStuckListener(this.mTelephonyAudioStuckListener, this);
        this.mMoniting = true;
    }

    private void tryStopMonitorAudioStuck() {
        if (!this.mMoniting || !this.mVLStuckListeners.isEmpty()) {
            return;
        }
        log("tryStopMonitorAudioStuck");
        this.mTelephonyCB.unregisterVLAudioStuckListener(this.mTelephonyAudioStuckListener);
        this.mMoniting = false;
    }

    private void updateVLAudioStuckInfo(int stuckType, String stuckInfo) {
        if (stuckType != 0 && 1 != stuckType) {
            return;
        }
        String stuckAppName = "";
        try {
            if (!TextUtils.isEmpty(stuckInfo)) {
                JSONObject stuckQoeInfo = new JSONObject(stuckInfo);
                stuckAppName = (String) stuckQoeInfo.opt("appname");
            }
        } catch (Exception e) {
        }
        if ((!TextUtils.isEmpty(stuckAppName) && this.mConcernVLAppNames.contains(stuckAppName)) || 1 == stuckType) {
            notifyVLStuckToAllListener(this.mVNE.parsePackageUid(stuckAppName), stuckType == 0, stuckInfo);
        }
    }

    private void notifyVLStuckToAllListener(final int uid, final boolean isStuck, final String stuckInfo) {
        for (final VivoVLStuckMonitor.VivoVLStuckListener listener : this.mVLStuckListeners.keySet()) {
            Handler targetHandler = this.mVLStuckListeners.get(listener);
            if (targetHandler != null) {
                targetHandler.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLAudioStuckMonitor$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        VivoVLAudioStuckMonitor.lambda$notifyVLStuckToAllListener$3(isStuck, listener, uid, stuckInfo);
                    }
                });
            }
        }
    }

    static /* synthetic */ void lambda$notifyVLStuckToAllListener$3(boolean isStuck, VivoVLStuckMonitor.VivoVLStuckListener listener, int uid, String stuckInfo) {
        if (isStuck) {
            listener.onVLStuckStart(uid, 0, stuckInfo);
        } else {
            listener.onVLStuckEnd(uid, 0, stuckInfo);
        }
    }

    private void log(String msg) {
        VSlog.d(TAG, msg);
    }
}
