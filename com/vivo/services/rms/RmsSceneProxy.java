package com.vivo.services.rms;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.ArraySet;
import com.android.server.am.frozen.state.WorkingStateManager;
import com.vivo.services.qos.scene.SceneConstants;
import com.vivo.services.rms.sdk.RmsSceneType;
import java.util.Iterator;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class RmsSceneProxy implements WorkingStateManager.StateChangeListener {
    public static final String TAG = "rms_scene";
    private static final ArraySet<Long> mRmsTypeNeedReg = new ArraySet<>();
    private Handler mH;
    private final Object mLock;

    public static class QosSceneType {
        public static final int QOS_ANIMATION_SCENE = 3;
        public static final int QOS_APP_START_SCENE = 1;
        public static final int QOS_AUDIO_SCENE = 6;
        public static final int QOS_CAMERA_SCENE = 8;
        public static final int QOS_CONTINOUS_START_STATUS = 23;
        public static final int QOS_DOWNLOAD = 20;
        public static final int QOS_EASY_SHARE = 21;
        public static final int QOS_FLOAT_WINDOW = 22;
        public static final int QOS_GPS_SCENE = 11;
        public static final int QOS_RECORD_SCENE = 16;
        public static final int QOS_SCAN_SCENE = 9;
        public static final int QOS_SCROLL_SCENE = 2;
        public static final int QOS_SMART_WINDOW = 5;
    }

    private RmsSceneProxy() {
        this.mLock = new Object();
    }

    public static RmsSceneProxy getInstance() {
        return Instance.INSTANCE;
    }

    @Override // com.android.server.am.frozen.state.WorkingStateManager.StateChangeListener
    public void onStateChanged(int model, int state, int uid) {
    }

    @Override // com.android.server.am.frozen.state.WorkingStateManager.StateChangeListener
    public void onStateChanged(int model, int state, int uid, int pid) {
    }

    @Override // com.android.server.am.frozen.state.WorkingStateManager.StateChangeListener
    public void onStateChanged(int model, final int state, final int uid, String pkgName) {
        if (model == 8 && this.mH != null) {
            this.mH.post(new Runnable() { // from class: com.vivo.services.rms.RmsSceneProxy$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onStateChanged$0(uid, state);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onStateChanged$0(int uid, int state) {
        Bundle data = new Bundle();
        data.putInt("uid", uid);
        notifySceneStateChanged(32L, state == 1, data);
    }

    private static class Instance {
        private static final RmsSceneProxy INSTANCE = new RmsSceneProxy();

        private Instance() {
        }
    }

    public void initialize(Looper looper) {
        if (this.mH == null) {
            this.mH = new Handler(looper);
        }
        WorkingStateManager.getInstance().registerListener(this);
    }

    public void scheduleNotifySceneState(final int sceneId, final boolean active, final Bundle data) {
        if (this.mH != null) {
            this.mH.post(new Runnable() { // from class: com.vivo.services.rms.RmsSceneProxy$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$scheduleNotifySceneState$1(sceneId, active, data);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$scheduleNotifySceneState$1(int sceneId, boolean active, Bundle data) {
        long stateType = convertQosTypeToRms(sceneId);
        notifySceneStateChanged(stateType, active, data);
    }

    public void registerRmsSceneType(final long typeMix) {
        if (this.mH != null) {
            this.mH.post(new Runnable() { // from class: com.vivo.services.rms.RmsSceneProxy$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$registerRmsSceneType$2(typeMix);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: doRegisterRmsScene, reason: merged with bridge method [inline-methods] */
    public void lambda$registerRmsSceneType$2(long typeMix) {
        synchronized (this.mLock) {
            mRmsTypeNeedReg.addAll(RmsSceneType.getMixTypes(typeMix));
            Iterator<Long> it = mRmsTypeNeedReg.iterator();
            while (it.hasNext()) {
                Long type = it.next();
                VSlog.i(TAG, "rmsSceneType : " + RmsSceneType.getName(type.longValue()) + " has registered");
            }
        }
    }

    private boolean isSceneTypeRegistered(long type) {
        boolean zContains;
        synchronized (this.mLock) {
            zContains = mRmsTypeNeedReg.contains(Long.valueOf(type));
        }
        return zContains;
    }

    private void notifySceneStateChanged(long stateType, boolean active, Bundle data) {
        if (isSceneTypeRegistered(stateType)) {
            if (stateType == 256 && data != null) {
                String reason = data.getString("reason");
                if (!SceneConstants.ANIMATION_TYPE_RECENT.equals(reason) && !SceneConstants.ANIMATION_TYPE_REMOTE.equals(reason)) {
                    return;
                }
            } else if (stateType == 64 && data != null) {
                int actionId = data.getInt("actionId");
                String pkg = data.getString("pkg");
                if ("com.bbk.launcher2".equals(pkg) || actionId == 2 || actionId == 3) {
                    return;
                }
            } else if (stateType == 2048 && data != null) {
                String pkg2 = data.getString("pkg");
                if ("com.vivo.smartmultiwindow".equals(pkg2)) {
                    return;
                }
            }
            EventDispatcher.getInstance().onRmsSceneChanged(stateType, active, data != null ? data : new Bundle());
        }
    }

    public static long convertQosTypeToRms(int state) {
        switch (state) {
            case 1:
                return 128L;
            case 2:
                return 64L;
            case 3:
                return 256L;
            case 4:
            case 7:
            case 10:
            case 12:
            case 13:
            case 14:
            case 15:
            case 17:
            case 18:
            case 19:
            default:
                return 0L;
            case 5:
                return 2048L;
            case 6:
                return 2L;
            case 8:
                return 16384L;
            case 9:
                return 512L;
            case 11:
                return 4L;
            case 16:
                return 8L;
            case 20:
                return 32L;
            case 21:
                return 16L;
            case 22:
                return RmsSceneType.TYPE_RMS_FLOAT_WINDOW;
            case 23:
                return 4096L;
        }
    }
}
