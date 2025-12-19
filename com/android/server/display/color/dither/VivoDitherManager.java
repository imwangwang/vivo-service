package com.android.server.display.color.dither;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.provider.Settings;
import com.android.server.FgThread;
import com.android.server.display.brightness.dc.VivoLcmDcManager;
import com.android.server.display.color.VivoDispColor;
import com.android.server.display.color.graytracker.VivoGrayTrackerManager;
import com.android.server.display.common.callback.IBrightnessCallback;
import com.android.server.display.common.callback.IGrayTrackerCallBack;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.utils.VivoBrightness;
import com.android.server.display.common.utils.VivoWindowGrayState;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.services.rms.ProcessList;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoDitherManager implements IBrightnessCallback, IGrayTrackerCallBack {
    private static final int CONFIG_TARGET_DITHER_LEVEL_NONE = -1;
    private static final int DC_CLOSE = 0;
    private static final int DC_CLOSE_DITHER_LIMIT_NIT = 5;
    private static final int DC_OPEN = 1;
    private static final int DITHER_CLOSE = 0;
    private static final int DITHER_LOG_CLOSE = 0;
    private static final int DITHER_LOG_OPEN = 1;
    private static final int DITHER_OPEN = 1;
    private static final int MSG_UPDATE_DISPLAY_BRIGHTNESS_CHANGE = 2;
    private static final int MSG_UPDATE_DITHER_DATABASES = 0;
    private static final int MSG_UPDATE_DITHER_LEVEL = 1;
    private static final int SET_TARGET_DITHER_LEVEL_NONE = -1;
    private static final int STC_PRIMARY_DISPLAY_ID = 1;
    private static final int STC_SECONDARY_DISPLAY_ID = 4;
    private static final String TAG = "VivoDitherManager";
    private static final String VIVO_COLOR_DITHER_ENABLE = "vivo_color_dither_enable";
    private static final String VIVO_COLOR_DITHER_LOG_ENABLE = "vivo_color_dither_log_enable";
    private static final String VIVO_COLOR_SET_TARGET_DITHER_LEVEL = "vivo_color_set_target_dither_level";
    private static boolean mLogEnable = false;
    private static volatile VivoDitherManager mVivoDitherManager;
    private Context mContext;
    private DiTherTrackerHandler mHandler;
    private VivoDispColor mVivoDispColor;
    private int mConfigTargetDitherLevel = LcmFeature.mConfigTargetDitherLevel;
    private int mDbTargetDitherLevel = -1;
    private int mCurrentUser = ProcessList.INVALID_ADJ;
    private int mPrimaryDisplayGray = 0;
    private int mSecondaryDisplayGray = 0;
    private int mPrimaryDisplayBrightness = 0;
    private int mSecondaryDisplayBrightness = 0;
    private int mPrimaryDisplayDitherLevel = -1;
    private int mSecondaryDisplayDitherLevel = -1;
    private boolean mGlobalDitherEnable = false;
    private boolean mListenerRegisted = false;
    private boolean mDcEnable = false;
    private ContentObserver mContentObserver = null;

    private VivoDitherManager(Context c) {
        initialize(c);
    }

    public static VivoDitherManager getInstance(Context c) {
        if (mVivoDitherManager == null) {
            synchronized (VivoDitherManager.class) {
                if (mVivoDitherManager == null) {
                    mVivoDitherManager = new VivoDitherManager(c);
                }
            }
        }
        return mVivoDitherManager;
    }

    private void initialize(Context c) {
        this.mContext = c;
        this.mVivoDispColor = VivoDispColor.getInstance(this.mContext);
        initDbData();
        initThread();
        setUp(-2);
        if (this.mGlobalDitherEnable && LcmFeature.mNeedSetDitherLevel) {
            VivoBrightness.getInstance();
            VivoBrightness.registerBrightnessListener(this);
            VivoWindowGrayState.getInstance().registerWindowGrayStateListener(this);
            this.mListenerRegisted = true;
        }
        VSlog.d(TAG, "VivoDitherManager initialized");
    }

    private void initThread() {
        if (this.mHandler == null) {
            this.mHandler = new DiTherTrackerHandler(FgThread.get().getLooper());
        }
    }

    private void initDbData() {
        this.mGlobalDitherEnable = isAccessiblityDitherDataEnabled();
        mLogEnable = isAccessiblityDitherLogEnabled();
        this.mDbTargetDitherLevel = accessiblityTargetDitherLevel();
        this.mDcEnable = isAccessiblityDcEnabled();
        VSlog.d(TAG, "VivoDitherManager initDbData mGlobalDitherEnable = " + this.mGlobalDitherEnable + " mLogEnable = " + mLogEnable + " mDbTargetDitherLevel = " + this.mDbTargetDitherLevel + " mDcEnable = " + this.mDcEnable);
    }

    private void setUp(int userHandle) {
        this.mCurrentUser = userHandle;
        VSlog.d(TAG, "setUp userHandle=" + userHandle);
        if (this.mContentObserver == null) {
            this.mContentObserver = new ContentObserver(null) { // from class: com.android.server.display.color.dither.VivoDitherManager.1
                @Override // android.database.ContentObserver
                public void onChange(boolean selfChange, Uri uri) {
                    super.onChange(selfChange, uri);
                    String setting = uri == null ? null : uri.getLastPathSegment();
                    VSlog.d(VivoDitherManager.TAG, "onChange: setting=" + setting);
                    if (setting != null && VivoDitherManager.this.mHandler != null) {
                        Message msg = VivoDitherManager.this.mHandler.obtainMessage(0);
                        msg.obj = setting;
                        VivoDitherManager.this.mHandler.sendMessage(msg);
                    }
                }
            };
        }
        ContentResolver cr = this.mContext.getContentResolver();
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_COLOR_DITHER_ENABLE), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_COLOR_DITHER_LOG_ENABLE), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_COLOR_SET_TARGET_DITHER_LEVEL), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VivoLcmDcManager.VIVO_DC_DIMMING_SET), false, this.mContentObserver, this.mCurrentUser);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int caculateDitherLevel(int brightness, int grayScal) {
        int level = -1;
        int brightnessNit = (int) SensorConfig.lcm2nit(brightness);
        if (this.mDcEnable && brightnessNit <= 5) {
            VSlog.d(TAG, "DC open limit nit: " + brightnessNit + " close dither!");
            return 0;
        }
        if (brightnessNit > -1 && brightnessNit < 126) {
            if (grayScal > -1 && grayScal < 33) {
                level = 0;
            } else if (grayScal > 32 && grayScal < 65) {
                level = 1;
            } else if (grayScal > 64 && grayScal < 97) {
                level = 2;
            } else if (grayScal > 96 && grayScal < 129) {
                level = 3;
            } else if (grayScal > 128 && grayScal < 256) {
                level = 4;
            }
        } else if (brightnessNit > 125 && brightnessNit < 2048) {
            if (grayScal > -1 && grayScal < 33) {
                level = 0;
            } else if (grayScal > 32 && grayScal < 65) {
                level = 1;
            } else if (grayScal > 64 && grayScal < 97) {
                level = 2;
            } else if (grayScal > 96 && grayScal < 256) {
                level = 4;
            }
        }
        if (mLogEnable) {
            VSlog.d(TAG, " brightness " + brightness + " brightnessNit " + brightnessNit + " grayScal = " + grayScal + " level = " + level);
        }
        return level;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setDitherLevel(int displayid, int level) {
        if (displayid == 1) {
            if (LcmFeature.mDisablePrimaryDitherLevel) {
                return;
            }
        } else if (displayid == 4 && LcmFeature.mDisableSecondaryDitherLevel) {
            return;
        }
        if (this.mVivoDispColor != null) {
            if (this.mDbTargetDitherLevel != -1) {
                level = this.mDbTargetDitherLevel;
                VSlog.d(TAG, "Use db target dither level = " + level);
            }
            if (level != getCurDisplayDitherLevel(displayid) && level != -1) {
                this.mVivoDispColor.setDitherLevel(displayid, level);
                updateCurDisplayDitherLevel(displayid, level);
                VSlog.d(TAG, "setDitherLevel displayid: " + displayid + " level = " + level);
                return;
            }
            return;
        }
        VSlog.e(TAG, "mVivoDispColor == null");
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:18:0x0036  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void onDitherDatabasesChanged(java.lang.String r2) {
        /*
            r1 = this;
            if (r2 == 0) goto L4b
            int r0 = r2.hashCode()
            switch(r0) {
                case -1875518067: goto L2b;
                case -1863135283: goto L20;
                case 252330130: goto L15;
                case 1070694440: goto La;
                default: goto L9;
            }
        L9:
            goto L36
        La:
            java.lang.String r0 = "vivo_color_dither_log_enable"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L9
            r0 = 1
            goto L37
        L15:
            java.lang.String r0 = "vivo_dc_dimming_enabled"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L9
            r0 = 3
            goto L37
        L20:
            java.lang.String r0 = "vivo_color_dither_enable"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L9
            r0 = 0
            goto L37
        L2b:
            java.lang.String r0 = "vivo_color_set_target_dither_level"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L9
            r0 = 2
            goto L37
        L36:
            r0 = -1
        L37:
            switch(r0) {
                case 0: goto L47;
                case 1: goto L43;
                case 2: goto L3f;
                case 3: goto L3b;
                default: goto L3a;
            }
        L3a:
            goto L4b
        L3b:
            r1.onDcEnableChanged()
            goto L4b
        L3f:
            r1.onDbTargetDitherLevelChanged()
            goto L4b
        L43:
            r1.onDitherLogEnableChanged()
            goto L4b
        L47:
            r1.onDitherDataEnableChanged()
        L4b:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.dither.VivoDitherManager.onDitherDatabasesChanged(java.lang.String):void");
    }

    private void onDitherLogEnableChanged() {
        boolean enabled = isAccessiblityDitherLogEnabled();
        VSlog.d(TAG, "onDitherLogEnableChanged enabled = " + enabled);
        mLogEnable = enabled;
    }

    private void onDitherDataEnableChanged() {
        this.mGlobalDitherEnable = isAccessiblityDitherDataEnabled();
        if (this.mGlobalDitherEnable) {
            if (!this.mListenerRegisted && LcmFeature.mNeedSetDitherLevel) {
                VivoBrightness.getInstance();
                VivoBrightness.registerBrightnessListener(this);
                VivoWindowGrayState.getInstance().registerWindowGrayStateListener(this);
                this.mListenerRegisted = true;
                return;
            }
            return;
        }
        if (this.mListenerRegisted) {
            VivoBrightness.getInstance();
            VivoBrightness.unregisterBrightnessListener(this);
            VivoWindowGrayState.getInstance().unregisterWindowGrayStateListener(this);
            this.mListenerRegisted = false;
        }
    }

    private void onDbTargetDitherLevelChanged() {
        this.mDbTargetDitherLevel = accessiblityTargetDitherLevel();
        if (mLogEnable) {
            VSlog.d(TAG, "onDbTargetDitherLevelChanged mDbTargetDitherLevel=" + this.mDbTargetDitherLevel);
        }
    }

    private void onDcEnableChanged() {
        this.mDcEnable = isAccessiblityDcEnabled();
        if (mLogEnable) {
            VSlog.d(TAG, "onDcEnableChanged mDcEnable=" + this.mDcEnable);
        }
    }

    private boolean isAccessiblityDitherDataEnabled() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_COLOR_DITHER_ENABLE, 1, this.mCurrentUser) != 0;
    }

    private boolean isAccessiblityDitherLogEnabled() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_COLOR_DITHER_LOG_ENABLE, 0, this.mCurrentUser) == 1;
    }

    private boolean isAccessiblityDcEnabled() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VivoLcmDcManager.VIVO_DC_DIMMING_SET, 0, this.mCurrentUser) == 1;
    }

    private int accessiblityTargetDitherLevel() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_COLOR_SET_TARGET_DITHER_LEVEL, -1, this.mCurrentUser);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateCurDisplayGray(int displayId, int gray) {
        if (displayId == 0) {
            this.mPrimaryDisplayGray = gray;
        } else {
            this.mSecondaryDisplayGray = gray;
        }
    }

    public int getCurDisplayGray(int displayId) {
        if (displayId == 0) {
            return this.mPrimaryDisplayGray;
        }
        return this.mSecondaryDisplayGray;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateCurDisplayBrightness(int displayId, int brightness) {
        if (displayId == 0) {
            this.mPrimaryDisplayBrightness = brightness;
        } else {
            this.mSecondaryDisplayBrightness = brightness;
        }
    }

    public int getCurDisplayBrightness(int displayId) {
        if (displayId == 0) {
            return this.mPrimaryDisplayBrightness;
        }
        return this.mSecondaryDisplayBrightness;
    }

    private void updateCurDisplayDitherLevel(int displayId, int level) {
        if (displayId == 1) {
            this.mPrimaryDisplayDitherLevel = level;
        } else {
            this.mSecondaryDisplayDitherLevel = level;
        }
    }

    public int getCurDisplayDitherLevel(int displayId) {
        if (displayId == 1) {
            return this.mPrimaryDisplayDitherLevel;
        }
        return this.mSecondaryDisplayDitherLevel;
    }

    public boolean setEnableDither(boolean z) {
        VSlog.d(TAG, "set EnableDither enable = " + z);
        return Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_COLOR_DITHER_ENABLE, z ? 1 : 0, -2);
    }

    public boolean isDitherEnable() {
        return this.mGlobalDitherEnable;
    }

    public boolean setDitherDbTargetLevel(int level) {
        if (level < -1 || level > 4) {
            VSlog.e(TAG, "set illegally level = " + level);
            return false;
        }
        VSlog.d(TAG, "set Dither db level = " + level);
        return Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_COLOR_SET_TARGET_DITHER_LEVEL, level, -2);
    }

    public int getTargetDbDitherLevel() {
        return this.mDbTargetDitherLevel;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int caculteCurrentGray(int displayId, long[] sampleComponent) {
        if (sampleComponent == null) {
            VSlog.e(TAG, "display: " + displayId + " sampleComponent = " + sampleComponent);
            return -1;
        }
        long sum = 0;
        int targetGrayIndex = 0;
        float percentage = 0.0f;
        if (mLogEnable) {
            VSlog.d(TAG, "sampleComponent.length = " + sampleComponent.length);
        }
        for (int i = 0; i < sampleComponent.length; i++) {
            sum += sampleComponent[i];
            if (mLogEnable) {
                VSlog.d(TAG, "sampleComponent[" + i + "] = " + sampleComponent[i] + " sum = " + sum);
            }
        }
        if (sum <= 0) {
            VSlog.e(TAG, "display: " + displayId + " onSampleColor sum =" + sum);
            return -1;
        }
        int i2 = 0;
        while (true) {
            if (i2 >= sampleComponent.length) {
                break;
            }
            float p = (sampleComponent[i2] / sum) * 100.0f;
            percentage += p;
            if (percentage > 80.0d) {
                targetGrayIndex = i2;
                break;
            }
            if (mLogEnable) {
                VSlog.d(TAG, "display:" + displayId + " from " + ((i2 / sampleComponent.length) * 255.0f) + " to " + (((i2 + 1) / sampleComponent.length) * 255.0f) + " : " + sampleComponent[i2] + "/" + String.format("%.2f", Float.valueOf((sampleComponent[i2] / sum) * 100.0f)) + "%");
            }
            i2++;
        }
        int gray = (((int) ((targetGrayIndex / sampleComponent.length) * 255.0f)) + ((int) (((targetGrayIndex + 1) / sampleComponent.length) * 255.0f))) / 2;
        if (mLogEnable) {
            String ragne = ((targetGrayIndex / sampleComponent.length) * 255.0f) + "~" + (((targetGrayIndex + 1) / sampleComponent.length) * 255.0f);
            VSlog.d(TAG, " targetGrayIndex = " + targetGrayIndex + " gray = " + gray + " the max gray ragne is (" + ragne + ") " + percentage + "%");
        }
        return gray;
    }

    private class DiTherTrackerHandler extends Handler {
        private DiTherTrackerHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            int stcDisplayId;
            int targetLevel;
            switch (msg.what) {
                case 0:
                    String url = (String) msg.obj;
                    VivoDitherManager.this.onDitherDatabasesChanged(url);
                    break;
                case 1:
                    if (VivoDitherManager.this.mGlobalDitherEnable) {
                        int display = msg.arg1;
                        long[] sampleComponent = (long[]) msg.obj;
                        int gray = VivoDitherManager.this.caculteCurrentGray(display, sampleComponent);
                        int brightness = VivoDitherManager.this.getCurDisplayBrightness(display);
                        VivoDitherManager.this.updateCurDisplayGray(display, gray);
                        if (VivoDitherManager.mLogEnable) {
                            VSlog.d(VivoDitherManager.TAG, "display : " + display + " brightness = " + brightness + " gray = " + gray);
                        }
                        stcDisplayId = display != 0 ? 4 : 1;
                        if (brightness > 0) {
                            int level = VivoDitherManager.this.caculateDitherLevel(brightness, gray);
                            VivoDitherManager.this.setDitherLevel(stcDisplayId, level);
                            break;
                        } else {
                            targetLevel = VivoDitherManager.this.mConfigTargetDitherLevel != -1 ? VivoDitherManager.this.mConfigTargetDitherLevel : 0;
                            VivoDitherManager.this.setDitherLevel(stcDisplayId, targetLevel);
                            break;
                        }
                    }
                    break;
                case 2:
                    if (VivoDitherManager.this.mGlobalDitherEnable) {
                        int display2 = msg.arg1;
                        int brightness2 = msg.arg2;
                        VivoDitherManager.this.updateCurDisplayBrightness(display2, brightness2);
                        if (brightness2 <= 0) {
                            targetLevel = VivoDitherManager.this.mConfigTargetDitherLevel != -1 ? VivoDitherManager.this.mConfigTargetDitherLevel : 0;
                            stcDisplayId = display2 != 0 ? 4 : 1;
                            VSlog.d(VivoDitherManager.TAG, " MSG_UPDATE_DISPLAY_BRIGHTNESS_CHANGE stcDisplayId " + stcDisplayId + " targetLevel = " + targetLevel + " brightness = " + brightness2);
                            VivoDitherManager.this.setDitherLevel(stcDisplayId, targetLevel);
                            break;
                        }
                    }
                    break;
            }
        }
    }

    public void updateTargetDitherLevelRealtime(int display, long[] sampleComponent) {
        if (this.mHandler != null && sampleComponent != null) {
            if (this.mHandler.hasMessages(1)) {
                this.mHandler.removeMessages(1);
            }
            Message msg = this.mHandler.obtainMessage(1);
            msg.arg1 = display;
            msg.obj = sampleComponent;
            this.mHandler.sendMessage(msg);
        }
    }

    @Override // com.android.server.display.common.callback.IGrayTrackerCallBack
    public void onSampleComponentChange(int displayId, long[] sampleComponent) {
        if (sampleComponent != null) {
            updateTargetDitherLevelRealtime(displayId, sampleComponent);
        } else {
            VSlog.e(TAG, "display: " + displayId + " sampleComponent =" + sampleComponent);
        }
    }

    @Override // com.android.server.display.common.callback.IBrightnessCallback
    public void onBrightnessChanged(int display, int brightness) {
        if (mLogEnable) {
            VSlog.d(TAG, "onBrightnessChanged display = " + display + " brightness = " + brightness);
        }
        if (this.mHandler != null) {
            if (this.mHandler.hasMessages(2)) {
                this.mHandler.removeMessages(2);
            }
            Message msg = this.mHandler.obtainMessage(2);
            msg.arg1 = display;
            msg.arg2 = brightness;
            this.mHandler.sendMessage(msg);
        }
    }

    @Override // com.android.server.display.common.callback.IBrightnessCallback
    public void onBrightnessNitChanged(int display, double brightnessNit) {
    }

    public void dump(PrintWriter pw) {
        pw.println("");
        pw.println("################### VIVO DITHER MANAGER DUMPSYS ##################");
        pw.println("");
        pw.println(" --------- VivoDitherManager -------- ");
        pw.println("");
        pw.println(" ---- VivoDitherManager Global Dither Enable : " + this.mGlobalDitherEnable);
        pw.println("");
        pw.println(" ---- VivoDitherManager Log Enable : " + mLogEnable);
        pw.println("");
        pw.println(" ---- VivoDitherManager Listener Registed : " + this.mListenerRegisted);
        pw.println("");
        pw.println(" ---- VivoDitherManager Config Target Dither Level : " + this.mConfigTargetDitherLevel);
        pw.println("");
        pw.println(" ---- VivoDitherManager Db Target Dither Level : " + this.mDbTargetDitherLevel);
        pw.println("");
        pw.println(" ---- VivoDitherManager Dc Enable : " + this.mDcEnable);
        pw.println("");
        pw.println(" ---- VivoDitherManager Primary display dither Info ----- gray : " + this.mPrimaryDisplayGray + " brightness/brightnessNit : " + this.mPrimaryDisplayBrightness + "/" + SensorConfig.lcm2nit(this.mPrimaryDisplayBrightness) + " dither level : " + this.mPrimaryDisplayDitherLevel);
        pw.println("");
        if (VivoGrayTrackerManager.getInstance() != null && VivoGrayTrackerManager.getInstance().getDisplayCount() > 1) {
            pw.println(" ---- VivoDitherManager Secondary display dither Info ----- gray : " + this.mSecondaryDisplayGray + " brightness/brightnessNit : " + this.mSecondaryDisplayBrightness + "/" + SensorConfig.lcm2nit(this.mSecondaryDisplayBrightness) + " dither level : " + this.mSecondaryDisplayDitherLevel);
            pw.println("");
        }
    }
}
