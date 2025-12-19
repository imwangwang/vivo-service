package com.vivo.services.proxcali;

import android.content.Context;
import com.android.server.display.color.graytracker.VivoGrayTrackerManager;
import com.android.server.display.common.VivoLtmController;
import com.android.server.display.common.callback.IGrayTrackerCallBack;
import com.android.server.display.common.utils.VivoWindowGrayState;
import com.vivo.sensor.brightness.modules.AbsDreBrightness;
import com.vivo.sensor.common.SElog;

/* loaded from: classes.dex */
public class DreGrayStateMonitor {
    private static DreGrayStateMonitor mDreGrayStateMonitor = null;
    private AbsDreBrightness mAbsDreBrightness;
    private IGrayTrackerCallBack mGrayTrackerCallBack;
    private VivoGrayTrackerManager mGrayTrackerManager;
    private VivoWindowGrayState mWindowGrayState;
    private int retryTime = 0;
    private final String TAG = "DreBrightness";

    private DreGrayStateMonitor() {
        this.mWindowGrayState = null;
        this.mGrayTrackerCallBack = null;
        this.mAbsDreBrightness = null;
        this.mGrayTrackerManager = null;
        try {
            this.mWindowGrayState = VivoWindowGrayState.getInstance();
            this.mGrayTrackerCallBack = new DreGrayTrackerCallBack();
            this.mAbsDreBrightness = AbsDreBrightness.getInstance();
            this.mAbsDreBrightness.registerDreBrightnessCallBack(new DreBrightnessCallBack());
            this.mGrayTrackerManager = VivoGrayTrackerManager.getInstance();
        } catch (Exception e) {
            SElog.e("DreBrightness", "DreGrayStateMonitor init failed ", e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerCallBack(IGrayTrackerCallBack callBack) {
        this.mWindowGrayState.registerWindowGrayStateListener(callBack);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unRegisterCallBack(IGrayTrackerCallBack callBack) {
        this.mWindowGrayState.unregisterWindowGrayStateListener(callBack);
    }

    public static DreGrayStateMonitor getInstance() {
        if (mDreGrayStateMonitor == null) {
            mDreGrayStateMonitor = new DreGrayStateMonitor();
        }
        return mDreGrayStateMonitor;
    }

    public class DreGrayTrackerCallBack implements IGrayTrackerCallBack {
        public DreGrayTrackerCallBack() {
        }

        @Override // com.android.server.display.common.callback.IGrayTrackerCallBack
        public void onSampleComponentChange(int displayId, long[] sampleComponent) {
            if (displayId == 0) {
                if (DreGrayStateMonitor.this.mAbsDreBrightness != null) {
                    DreGrayStateMonitor.this.mAbsDreBrightness.notifyDreGrayState(sampleComponent);
                    return;
                }
                if (DreGrayStateMonitor.this.retryTime == 10) {
                    SElog.d("DreBrightness", "mDreBrightness is null, retrying");
                    DreGrayStateMonitor.this.mAbsDreBrightness = AbsDreBrightness.getInstance();
                }
                DreGrayStateMonitor.this.retryTime = (DreGrayStateMonitor.this.retryTime % 10) + 1;
            }
        }
    }

    class DreBrightnessCallBack implements AbsDreBrightness.DreGrayStateMonitorCallBack {
        private static boolean mRegisted = false;
        private long mDefaultDelayTime = 1500;

        DreBrightnessCallBack() {
        }

        public void registerGrayStateCallBack() {
            DreGrayStateMonitor.this.registerCallBack(DreGrayStateMonitor.this.mGrayTrackerCallBack);
            if (DreGrayStateMonitor.this.mGrayTrackerManager != null) {
                long defaultDelayTime = DreGrayStateMonitor.this.mGrayTrackerManager.getGrayTrackerDeleayTime();
                this.mDefaultDelayTime = defaultDelayTime > 0 ? defaultDelayTime : 1500L;
            } else {
                DreGrayStateMonitor.this.mGrayTrackerManager = VivoGrayTrackerManager.getInstance();
            }
        }

        public void unregisterGrayStateCallBack() {
            DreGrayStateMonitor.this.unRegisterCallBack(DreGrayStateMonitor.this.mGrayTrackerCallBack);
            setGrayTrackerDelayTime(this.mDefaultDelayTime);
        }

        public void setGrayTrackerDelayTime(long time) {
            if (DreGrayStateMonitor.this.mGrayTrackerManager != null) {
                DreGrayStateMonitor.this.mGrayTrackerManager.setGrayTrackerDelayTime(time);
                SElog.d("DreBrightness", "setGrayTrackerDelayTime = " + time);
            } else {
                DreGrayStateMonitor.this.mGrayTrackerManager = VivoGrayTrackerManager.getInstance();
            }
        }

        public void setLtmOn(Context context, boolean isOn, int userId) {
            if (!mRegisted) {
                VivoLtmController.getInstance(context).registUserInfo(4, "Sleep Comport");
                mRegisted = true;
            }
            VivoLtmController.getInstance(context).setLtmStatus(4, isOn);
        }
    }
}
