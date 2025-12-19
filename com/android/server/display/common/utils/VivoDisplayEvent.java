package com.android.server.display.common.utils;

import android.os.Handler;
import android.os.IBinder;
import android.util.SparseArray;
import android.view.SurfaceControl;
import com.android.server.display.DisplayControl;
import com.android.server.display.common.callback.IVivoDisplayEventCallback;
import java.util.ArrayList;
import org.json.JSONException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoDisplayEvent {
    static final String TAG = "VivoDisplayEvent";
    private IBinder mXdrAdjustDisplayToken;
    private static volatile VivoDisplayEvent mVivoDisplayEvent = null;
    private static final ArrayList<IVivoDisplayEventCallback> mDisplayEventListeners = new ArrayList<>();
    private static long mPrimaryPhysicalDisplayId = 0;
    private SparseArray<LcmConfig> mLcmConfigs = new SparseArray<>();
    private boolean mXdrAdjustEnable = false;
    private int mXdrAdjustStartLevel = 0;
    private int mXdrAdjustEndLevel = 0;
    private int mXdrAdjustLevel = 0;
    private int mXdrAdjustCount = 0;
    public final Object mLock = new Object();
    private Handler mHandler = VivoLcmThread.getLcmCommonHandler();

    private VivoDisplayEvent() {
        mPrimaryPhysicalDisplayId = SurfaceControl.getPrimaryPhysicalDisplayId();
    }

    public static VivoDisplayEvent getInstance() {
        VivoDisplayEvent vivoDisplayEvent;
        synchronized (VivoDisplayEvent.class) {
            if (mVivoDisplayEvent == null) {
                mVivoDisplayEvent = new VivoDisplayEvent();
            }
            vivoDisplayEvent = mVivoDisplayEvent;
        }
        return vivoDisplayEvent;
    }

    public void loadLcmConfig(final IBinder displayToken) {
        if (this.mHandler != null) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.display.common.utils.VivoDisplayEvent$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() throws JSONException {
                    this.f$0.lambda$loadLcmConfig$0(displayToken);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadLcmConfig$0(IBinder displayToken) throws JSONException {
        LcmConfig config = new LcmConfig();
        config.loadLcmBrightnessConfig(displayToken);
        if (config.mLcmConfigLoadOk) {
            onLcmConfigLoaded(displayToken, config);
        }
    }

    public LcmConfig getLcmConfig(IBinder displayToken) {
        int displayId = getDisplayIdByToken(displayToken);
        if (displayId < 0) {
            VSlog.d(TAG, "getLcmConfig fail: invalid displayId " + displayId);
            return null;
        }
        return this.mLcmConfigs.get(displayId);
    }

    public static int getDisplayIdByToken(IBinder displayToken) {
        long[] physicalDisplayIds = DisplayControl.getPhysicalDisplayIds();
        if (physicalDisplayIds == null || physicalDisplayIds.length == 0) {
            return -1;
        }
        for (int i = 0; i < physicalDisplayIds.length; i++) {
            if (displayToken == DisplayControl.getPhysicalDisplayToken(physicalDisplayIds[i])) {
                long physicalDisplayId = physicalDisplayIds[i];
                SurfaceControl.StaticDisplayInfo staticInfo = SurfaceControl.getStaticDisplayInfo(physicalDisplayId);
                if (staticInfo == null) {
                    VSlog.w(TAG, "No valid static info found for display device " + physicalDisplayId);
                    return -1;
                }
                if (!staticInfo.isInternal) {
                    VSlog.i(TAG, "external display " + physicalDisplayId);
                    return -1;
                }
                if (physicalDisplayId == mPrimaryPhysicalDisplayId) {
                    return 0;
                }
                return 1;
            }
        }
        return -1;
    }

    public final class LcmConfig {
        public boolean mLcmConfigLoadOk = false;
        public boolean mSyncBrightnessEnable = false;
        public boolean mSyncSwitchEnable = false;
        public boolean mSmoothVivoCallbackEnable = true;
        public boolean mXdrVivoCallbackEnable = true;
        public boolean mBrightnessSetByFilenode = false;
        public int mDimmingInterpolation = 60;
        public int mRiseInterpolation = 30;
        public int mDeclineInterpolation = 60;
        public int mXdrFixFrameRate = 0;
        public int mMaxNormalBacklightLevel = 2047;
        public int mMaxHbmBacklightLevel = 4094;
        public int mMaxHdrBacklightLevel = 4094;
        public int mSmoothThreshold = 0;
        public float mSmoothThresholdNit = 0.0f;
        public float mMaxNormalNit = 600.0f;
        public float mMaxHbmNit = 1000.0f;
        public float mMaxHdrNit = 1000.0f;
        public float[] mBacklightNits = null;
        public float mSdrVideoLowNitFuse = 5.0f;
        public int mLevelByLevelStart = 0;
        public int mLevelByLevelEnd = 0;
        public float mAdjustXdrBrightnessStart = 0.0f;
        public float mAdjustXdrBrightnessEnd = 0.0f;

        public LcmConfig() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        /* JADX WARN: Code restructure failed: missing block: B:100:0x029a, code lost:
        
            if (r9 == null) goto L152;
         */
        /* JADX WARN: Code restructure failed: missing block: B:102:0x02a1, code lost:
        
            if (r9.length() != 2) goto L153;
         */
        /* JADX WARN: Code restructure failed: missing block: B:103:0x02a3, code lost:
        
            r33.mBacklightNits[r7] = java.lang.Float.valueOf(r9.getString(1)).floatValue();
         */
        /* JADX WARN: Code restructure failed: missing block: B:104:0x02b3, code lost:
        
            r7 = r7 + 1;
         */
        /* JADX WARN: Code restructure failed: missing block: B:105:0x02b6, code lost:
        
            r33.mMaxNormalNit = r33.mBacklightNits[r33.mMaxNormalBacklightLevel];
            r33.mMaxHbmNit = r33.mBacklightNits[r33.mMaxHbmBacklightLevel];
            r33.mSmoothThresholdNit = r33.mBacklightNits[r33.mSmoothThreshold];
            r33.mMaxHdrNit = r33.mBacklightNits[r33.mMaxHdrBacklightLevel];
         */
        /* JADX WARN: Code restructure failed: missing block: B:106:0x02d8, code lost:
        
            if (r33.mLevelByLevelStart == 0) goto L110;
         */
        /* JADX WARN: Code restructure failed: missing block: B:108:0x02dc, code lost:
        
            if (r33.mLevelByLevelEnd == 0) goto L110;
         */
        /* JADX WARN: Code restructure failed: missing block: B:109:0x02de, code lost:
        
            r33.mAdjustXdrBrightnessStart = r33.mBacklightNits[r33.mLevelByLevelStart] / r33.mMaxHbmNit;
            r33.mAdjustXdrBrightnessEnd = r33.mBacklightNits[r33.mLevelByLevelEnd] / r33.mMaxHbmNit;
         */
        /* JADX WARN: Code restructure failed: missing block: B:110:0x02f4, code lost:
        
            r33.mLcmConfigLoadOk = true;
         */
        /* JADX WARN: Code restructure failed: missing block: B:111:0x02fc, code lost:
        
            r8 = r26;
         */
        /* JADX WARN: Code restructure failed: missing block: B:112:0x02fe, code lost:
        
            r33.this$0.mLcmConfigs.put(r8, r33);
            r8 = r8;
         */
        /* JADX WARN: Code restructure failed: missing block: B:113:0x0304, code lost:
        
            r8 = r26;
            vivo.util.VSlog.e(com.android.server.display.common.utils.VivoDisplayEvent.TAG, "load lcm brightness config fail, size=" + r5);
         */
        /* JADX WARN: Code restructure failed: missing block: B:114:0x0320, code lost:
        
            r8 = r26;
         */
        /* JADX WARN: Code restructure failed: missing block: B:115:0x0322, code lost:
        
            vivo.util.VSlog.e(com.android.server.display.common.utils.VivoDisplayEvent.TAG, "load lcm brightness config fail!");
         */
        /* JADX WARN: Code restructure failed: missing block: B:116:0x0325, code lost:
        
            r8 = r8;
         */
        /* JADX WARN: Code restructure failed: missing block: B:117:0x0327, code lost:
        
            r0 = e;
         */
        /* JADX WARN: Code restructure failed: missing block: B:126:0x0376, code lost:
        
            return;
         */
        /* JADX WARN: Code restructure failed: missing block: B:133:0x0382, code lost:
        
            vivo.util.VSlog.e(com.android.server.display.common.utils.VivoDisplayEvent.TAG, "Failed to parse lcm brightness config file, exception: " + r0);
         */
        /* JADX WARN: Code restructure failed: missing block: B:134:0x0398, code lost:
        
            return;
         */
        /* JADX WARN: Code restructure failed: missing block: B:155:?, code lost:
        
            return;
         */
        /* JADX WARN: Code restructure failed: missing block: B:26:0x00d7, code lost:
        
            r6 = r2.getJSONObject("brightness_config");
         */
        /* JADX WARN: Code restructure failed: missing block: B:28:0x00e2, code lost:
        
            if (r6 != null) goto L33;
         */
        /* JADX WARN: Code restructure failed: missing block: B:29:0x00e4, code lost:
        
            vivo.util.VSlog.e(com.android.server.display.common.utils.VivoDisplayEvent.TAG, "load lcm brightness config fail!");
         */
        /* JADX WARN: Code restructure failed: missing block: B:31:0x00eb, code lost:
        
            r0 = e;
         */
        /* JADX WARN: Code restructure failed: missing block: B:34:0x00f4, code lost:
        
            if (r6.has("normal_brightness_max") == false) goto L114;
         */
        /* JADX WARN: Code restructure failed: missing block: B:36:0x00fa, code lost:
        
            if (r6.has("hbm_brightness_max") != false) goto L38;
         */
        /* JADX WARN: Code restructure failed: missing block: B:37:0x00fc, code lost:
        
            r8 = r26;
         */
        /* JADX WARN: Code restructure failed: missing block: B:38:0x0100, code lost:
        
            r33.mMaxNormalBacklightLevel = r6.getInt("normal_brightness_max");
            r33.mMaxHbmBacklightLevel = r6.getInt("hbm_brightness_max");
            r33.mMaxHdrBacklightLevel = r33.mMaxHbmBacklightLevel;
         */
        /* JADX WARN: Code restructure failed: missing block: B:39:0x0114, code lost:
        
            if (r6.has("smooth_brightness_max") == false) goto L41;
         */
        /* JADX WARN: Code restructure failed: missing block: B:40:0x0116, code lost:
        
            r33.mSmoothThreshold = r6.getInt("smooth_brightness_max");
         */
        /* JADX WARN: Code restructure failed: missing block: B:42:0x0120, code lost:
        
            if (r6.has("vivo_frame_callback_enable") == false) goto L44;
         */
        /* JADX WARN: Code restructure failed: missing block: B:43:0x0122, code lost:
        
            r33.mSmoothVivoCallbackEnable = r6.getBoolean("vivo_frame_callback_enable");
         */
        /* JADX WARN: Code restructure failed: missing block: B:45:0x012c, code lost:
        
            if (r6.has("brightness_set_by_filenode") == false) goto L47;
         */
        /* JADX WARN: Code restructure failed: missing block: B:46:0x012e, code lost:
        
            r33.mBrightnessSetByFilenode = r6.getBoolean("brightness_set_by_filenode");
         */
        /* JADX WARN: Code restructure failed: missing block: B:48:0x0136, code lost:
        
            if (r33.mBrightnessSetByFilenode == false) goto L51;
         */
        /* JADX WARN: Code restructure failed: missing block: B:50:0x0139, code lost:
        
            r33.mSmoothVivoCallbackEnable = false;
            r33.mSmoothThreshold = 0;
         */
        /* JADX WARN: Code restructure failed: missing block: B:51:0x013d, code lost:
        
            vivo.util.VSlog.i(com.android.server.display.common.utils.VivoDisplayEvent.TAG, "load brightness config: max normal brightness " + r33.mMaxNormalBacklightLevel + ", hbm brightness " + r33.mMaxHbmBacklightLevel + ", smooth threshold " + r33.mSmoothThreshold + ", vivo callback " + r33.mSmoothVivoCallbackEnable);
            r3 = r2.getJSONObject("xdr_config");
         */
        /* JADX WARN: Code restructure failed: missing block: B:52:0x017f, code lost:
        
            if (r3 == null) goto L85;
         */
        /* JADX WARN: Code restructure failed: missing block: B:54:0x0185, code lost:
        
            if (r3.has("xdr_brightness_max") == false) goto L56;
         */
        /* JADX WARN: Code restructure failed: missing block: B:55:0x0187, code lost:
        
            r33.mMaxHdrBacklightLevel = r3.getInt("xdr_brightness_max");
         */
        /* JADX WARN: Code restructure failed: missing block: B:57:0x0191, code lost:
        
            if (r3.has("dimming_interpolation") == false) goto L59;
         */
        /* JADX WARN: Code restructure failed: missing block: B:58:0x0193, code lost:
        
            r33.mDimmingInterpolation = r3.getInt("dimming_interpolation");
         */
        /* JADX WARN: Code restructure failed: missing block: B:60:0x019d, code lost:
        
            if (r3.has("rise_interpolation") == false) goto L62;
         */
        /* JADX WARN: Code restructure failed: missing block: B:61:0x019f, code lost:
        
            r33.mRiseInterpolation = r3.getInt("rise_interpolation");
         */
        /* JADX WARN: Code restructure failed: missing block: B:62:0x01a6, code lost:
        
            r33.mRiseInterpolation = r33.mDimmingInterpolation;
         */
        /* JADX WARN: Code restructure failed: missing block: B:64:0x01ae, code lost:
        
            if (r3.has("decline_interpolation") == false) goto L66;
         */
        /* JADX WARN: Code restructure failed: missing block: B:65:0x01b0, code lost:
        
            r33.mDeclineInterpolation = r3.getInt("decline_interpolation");
         */
        /* JADX WARN: Code restructure failed: missing block: B:66:0x01b7, code lost:
        
            r33.mDeclineInterpolation = r33.mDimmingInterpolation;
         */
        /* JADX WARN: Code restructure failed: missing block: B:67:0x01bb, code lost:
        
            r7 = r21;
         */
        /* JADX WARN: Code restructure failed: missing block: B:68:0x01c1, code lost:
        
            if (r3.has(r7) == false) goto L70;
         */
        /* JADX WARN: Code restructure failed: missing block: B:69:0x01c3, code lost:
        
            r33.mXdrFixFrameRate = r3.getInt(r7);
         */
        /* JADX WARN: Code restructure failed: missing block: B:70:0x01c9, code lost:
        
            r7 = r20;
         */
        /* JADX WARN: Code restructure failed: missing block: B:71:0x01cf, code lost:
        
            if (r3.has(r7) == false) goto L73;
         */
        /* JADX WARN: Code restructure failed: missing block: B:72:0x01d1, code lost:
        
            r33.mSyncBrightnessEnable = r3.getBoolean(r7);
         */
        /* JADX WARN: Code restructure failed: missing block: B:73:0x01d7, code lost:
        
            r7 = r19;
         */
        /* JADX WARN: Code restructure failed: missing block: B:74:0x01dd, code lost:
        
            if (r3.has(r7) == false) goto L76;
         */
        /* JADX WARN: Code restructure failed: missing block: B:75:0x01df, code lost:
        
            r33.mSyncSwitchEnable = r3.getBoolean(r7);
         */
        /* JADX WARN: Code restructure failed: missing block: B:77:0x01e9, code lost:
        
            if (r3.has("vivo_frame_callback_enable") == false) goto L79;
         */
        /* JADX WARN: Code restructure failed: missing block: B:78:0x01eb, code lost:
        
            r33.mXdrVivoCallbackEnable = r3.getBoolean("vivo_frame_callback_enable");
         */
        /* JADX WARN: Code restructure failed: missing block: B:79:0x01f1, code lost:
        
            r5 = r18;
         */
        /* JADX WARN: Code restructure failed: missing block: B:80:0x01f7, code lost:
        
            if (r3.has(r5) == false) goto L82;
         */
        /* JADX WARN: Code restructure failed: missing block: B:81:0x01f9, code lost:
        
            r33.mLevelByLevelStart = r3.getInt(r5);
         */
        /* JADX WARN: Code restructure failed: missing block: B:83:0x0203, code lost:
        
            if (r3.has("level_by_level_end") == false) goto L85;
         */
        /* JADX WARN: Code restructure failed: missing block: B:84:0x0205, code lost:
        
            r33.mLevelByLevelEnd = r3.getInt("level_by_level_end");
         */
        /* JADX WARN: Code restructure failed: missing block: B:85:0x020b, code lost:
        
            vivo.util.VSlog.i(com.android.server.display.common.utils.VivoDisplayEvent.TAG, "load xdr config: dimming interpolation " + r33.mDimmingInterpolation + ", mXdrFixFrameRate " + r33.mXdrFixFrameRate + ", max xdr level " + r33.mMaxHdrBacklightLevel + ", vivo callback " + r33.mXdrVivoCallbackEnable);
         */
        /* JADX WARN: Code restructure failed: missing block: B:86:0x024c, code lost:
        
            if (r2.has("sdr_video_config") == false) goto L92;
         */
        /* JADX WARN: Code restructure failed: missing block: B:87:0x024e, code lost:
        
            r0 = r2.getJSONObject("sdr_video_config");
         */
        /* JADX WARN: Code restructure failed: missing block: B:88:0x0252, code lost:
        
            if (r0 == null) goto L92;
         */
        /* JADX WARN: Code restructure failed: missing block: B:89:0x0254, code lost:
        
            r5 = r16;
         */
        /* JADX WARN: Code restructure failed: missing block: B:90:0x025a, code lost:
        
            if (r0.has(r5) == false) goto L92;
         */
        /* JADX WARN: Code restructure failed: missing block: B:91:0x025c, code lost:
        
            r33.mSdrVideoLowNitFuse = (float) r0.getDouble(r5);
         */
        /* JADX WARN: Code restructure failed: missing block: B:92:0x0263, code lost:
        
            vivo.util.VSlog.i(com.android.server.display.common.utils.VivoDisplayEvent.TAG, "load sdr video config: low_nit_fuse " + r33.mSdrVideoLowNitFuse);
            r0 = r2.getJSONArray("lcm_level_nit_map");
            r5 = r0.length();
         */
        /* JADX WARN: Code restructure failed: missing block: B:93:0x0287, code lost:
        
            if (r0 == null) goto L113;
         */
        /* JADX WARN: Code restructure failed: missing block: B:95:0x028d, code lost:
        
            if (r5 != (r33.mMaxHbmBacklightLevel + 1)) goto L113;
         */
        /* JADX WARN: Code restructure failed: missing block: B:96:0x028f, code lost:
        
            r33.mBacklightNits = new float[r5];
         */
        /* JADX WARN: Code restructure failed: missing block: B:97:0x0293, code lost:
        
            r7 = 0;
         */
        /* JADX WARN: Code restructure failed: missing block: B:98:0x0294, code lost:
        
            if (r7 >= r5) goto L150;
         */
        /* JADX WARN: Code restructure failed: missing block: B:99:0x0296, code lost:
        
            r9 = r0.getJSONArray(r7);
         */
        /* JADX WARN: Multi-variable type inference failed */
        /* JADX WARN: Type inference failed for: r0v34, types: [java.lang.StringBuilder] */
        /* JADX WARN: Type inference failed for: r2v1, types: [int] */
        /* JADX WARN: Type inference failed for: r2v10 */
        /* JADX WARN: Type inference failed for: r2v6 */
        /* JADX WARN: Type inference failed for: r7v36, types: [android.util.SparseArray] */
        /* JADX WARN: Type inference failed for: r8v8, types: [int] */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void loadLcmBrightnessConfig(android.os.IBinder r34) throws org.json.JSONException {
            /*
                Method dump skipped, instructions count: 921
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.common.utils.VivoDisplayEvent.LcmConfig.loadLcmBrightnessConfig(android.os.IBinder):void");
        }
    }

    public void setXdrAdjustBrightnessState(IBinder displayToken, int start, int end, int count, boolean enable) {
        synchronized (this.mLock) {
            this.mXdrAdjustDisplayToken = displayToken;
            this.mXdrAdjustEnable = enable;
            this.mXdrAdjustStartLevel = start;
            this.mXdrAdjustEndLevel = end;
            this.mXdrAdjustCount = count;
            this.mXdrAdjustLevel = this.mXdrAdjustStartLevel;
        }
        VSlog.i(TAG, "setXdrAdjustBrightnessState : startLevel " + this.mXdrAdjustStartLevel + ", endLevel " + this.mXdrAdjustEndLevel + ", count " + count);
    }

    public float adjustXdrBrightness(IBinder displayToken, float backlight) {
        synchronized (this.mLock) {
            if (displayToken == this.mXdrAdjustDisplayToken) {
                if (getLcmConfig(displayToken).mLevelByLevelStart == 0 && getLcmConfig(displayToken).mLevelByLevelEnd == 0) {
                    return backlight;
                }
                if (this.mXdrAdjustEnable && this.mXdrAdjustCount > 0) {
                    float adjustBacklight = this.mXdrAdjustLevel / getLcmConfig(displayToken).mMaxHbmBacklightLevel;
                    if (this.mXdrAdjustEndLevel > this.mXdrAdjustStartLevel) {
                        this.mXdrAdjustLevel++;
                    } else {
                        this.mXdrAdjustLevel--;
                    }
                    this.mXdrAdjustCount--;
                    if (this.mXdrAdjustCount == 0) {
                        this.mXdrAdjustEnable = false;
                    }
                    return adjustBacklight;
                }
            }
            return backlight;
        }
    }

    public void onLcmConfigLoaded(IBinder displayToken, LcmConfig config) {
        synchronized (mDisplayEventListeners) {
            for (int i = mDisplayEventListeners.size() - 1; i >= 0; i--) {
                IVivoDisplayEventCallback listener = mDisplayEventListeners.get(i);
                listener.onLcmConfigLoaded(displayToken, config);
            }
        }
    }

    public void handleHdrSdrNitsChanged(IBinder displayToken, float displayNits, float sdrNits) {
        synchronized (mDisplayEventListeners) {
            for (int i = mDisplayEventListeners.size() - 1; i >= 0; i--) {
                IVivoDisplayEventCallback listener = mDisplayEventListeners.get(i);
                listener.handleHdrSdrNitsChanged(displayToken, displayNits, sdrNits);
            }
        }
    }

    public void onHotplug(long timestampNanos, IBinder displayToken, boolean connected) {
        synchronized (mDisplayEventListeners) {
            for (int i = mDisplayEventListeners.size() - 1; i >= 0; i--) {
                IVivoDisplayEventCallback listener = mDisplayEventListeners.get(i);
                listener.onHotplug(timestampNanos, displayToken, connected);
            }
        }
    }

    public void onModeChanged(long timestampNanos, IBinder displayToken, int modeId, int width, int height) {
        synchronized (mDisplayEventListeners) {
            for (int i = mDisplayEventListeners.size() - 1; i >= 0; i--) {
                IVivoDisplayEventCallback listener = mDisplayEventListeners.get(i);
                listener.onModeChanged(timestampNanos, displayToken, modeId, width, height);
            }
        }
    }

    public static void registerDisplayEventListener(IVivoDisplayEventCallback listener) {
        synchronized (mDisplayEventListeners) {
            if (!mDisplayEventListeners.contains(listener)) {
                mDisplayEventListeners.add(listener);
                VSlog.d(TAG, "registerDisplayEventListener:  " + listener);
            }
        }
    }

    public static void unregisterDisplayEventListener(IVivoDisplayEventCallback listener) {
        synchronized (mDisplayEventListeners) {
            if (mDisplayEventListeners.contains(listener)) {
                mDisplayEventListeners.remove(listener);
                VSlog.d(TAG, "unregisterDisplayEventListener:  " + listener);
            }
        }
    }
}
