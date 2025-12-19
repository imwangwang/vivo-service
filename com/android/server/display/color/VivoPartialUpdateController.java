package com.android.server.display.color;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.hardware.devicestate.DeviceState;
import android.hardware.devicestate.DeviceStateManager;
import android.os.HandlerExecutor;
import android.provider.Settings;
import com.android.server.display.color.VivoDispColor;
import com.android.server.display.common.callback.PackageActivityListener;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.VivoLcmUtils;
import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoPartialUpdateController {
    private static final int DEVICE_STATE_FOLDED = 0;
    private static final int DEVICE_STATE_UNFOLDED = 1;
    static final String TAG = "VivoPartialUpdateController";
    private static final String VIVO_SMART_MULTI_WINDOW_FREEFORM_SETTING = "smartmultiwindow_freeform";
    private static final String VIVO_SMART_MULTI_WINDOW_SPLIT_MODE_SETTING = "in_multi_window";
    public static final String VIVO_USER_SETTING_RESOLUTION = "vivo_screen_resolution";
    private Context mContext;
    private VivoDispColor mDispColor;
    private static boolean mIsFolded = false;
    private static boolean mMultiWindowFreeformState = false;
    private static boolean mSplitModeState = false;
    private static volatile VivoPartialUpdateController mPUctl = null;
    private String mPUAppListFilePath = "system/etc/LcmConfig/PartialUpdateAppList.json";
    private ArrayList<String> mPUEnableAppList = new ArrayList<>();
    private boolean mPUenable = false;
    private boolean mPUstateAPP = false;
    private boolean mPUstateScreenRS = false;
    private PUappListener mAppListener = null;
    private ApplicationPackageObserver mAPPObserver = null;
    private int mPUSRwidth = 0;
    private int mPUSRheight = 0;
    private int mCurrentDisplay = 0;
    private boolean mSupportAppPartialUpdateV2 = LcmFeature.mSupportAppPartialUpdateV2;
    private boolean mNovaIcState = false;
    private int mPuStateDisplay = 0;
    private ContentObserver mContentObserver = null;
    private int mPartialUpdateDisabledId = -1;
    private ArrayList<PartialUpdateListener> mPUlistener = new ArrayList<>();

    public interface PartialUpdateListener {
        void onPUEnableChange(boolean z);
    }

    public static VivoPartialUpdateController getInstance(Context context) {
        if (mPUctl == null) {
            synchronized (VivoPartialUpdateController.class) {
                if (mPUctl == null) {
                    mPUctl = new VivoPartialUpdateController(context);
                }
            }
        }
        return mPUctl;
    }

    private VivoPartialUpdateController(Context ctx) throws JSONException {
        this.mDispColor = null;
        this.mContext = ctx;
        this.mDispColor = VivoDispColor.getInstance(ctx);
        if (LcmFeature.mSupportAppPartialUpdate) {
            initPartialUpdate();
            this.mDispColor.setPUICstateListener(new PUICstateListener());
        }
    }

    private void initPartialUpdate() throws JSONException {
        initPartialUpdateEnableConfig();
        this.mAppListener = new PUappListener();
        this.mAPPObserver = ApplicationPackageObserver.getInstance(this.mContext);
        if (this.mAPPObserver != null) {
            this.mAPPObserver.registerListener(this.mAppListener);
        }
        if (this.mContentObserver == null) {
            this.mContentObserver = new ContentObserver(this.mDispColor.getDispColorThreadHandler()) { // from class: com.android.server.display.color.VivoPartialUpdateController.1
                /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
                /* JADX WARN: Removed duplicated region for block: B:19:0x0036  */
                @Override // android.database.ContentObserver
                /*
                    Code decompiled incorrectly, please refer to instructions dump.
                    To view partially-correct code enable 'Show inconsistent code' option in preferences
                */
                public void onChange(boolean r5, android.net.Uri r6) {
                    /*
                        r4 = this;
                        super.onChange(r5, r6)
                        if (r6 != 0) goto L7
                        r0 = 0
                        goto Lb
                    L7:
                        java.lang.String r0 = r6.getLastPathSegment()
                    Lb:
                        if (r0 == 0) goto L5c
                        int r1 = r0.hashCode()
                        java.lang.String r2 = "vivo_screen_resolution"
                        switch(r1) {
                            case -1277978225: goto L2b;
                            case -244275828: goto L23;
                            case 166265488: goto L18;
                            default: goto L17;
                        }
                    L17:
                        goto L36
                    L18:
                        java.lang.String r1 = "in_multi_window"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L17
                        r1 = 2
                        goto L37
                    L23:
                        boolean r1 = r0.equals(r2)
                        if (r1 == 0) goto L17
                        r1 = 0
                        goto L37
                    L2b:
                        java.lang.String r1 = "smartmultiwindow_freeform"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L17
                        r1 = 1
                        goto L37
                    L36:
                        r1 = -1
                    L37:
                        switch(r1) {
                            case 0: goto L47;
                            case 1: goto L41;
                            case 2: goto L3b;
                            default: goto L3a;
                        }
                    L3a:
                        goto L5c
                    L3b:
                        com.android.server.display.color.VivoPartialUpdateController r1 = com.android.server.display.color.VivoPartialUpdateController.this
                        com.android.server.display.color.VivoPartialUpdateController.m1116$$Nest$monSplitModeChanged(r1)
                        goto L5c
                    L41:
                        com.android.server.display.color.VivoPartialUpdateController r1 = com.android.server.display.color.VivoPartialUpdateController.this
                        com.android.server.display.color.VivoPartialUpdateController.m1115$$Nest$monSmartMultiWindowFreeformChanged(r1)
                        goto L5c
                    L47:
                        com.android.server.display.color.VivoPartialUpdateController r1 = com.android.server.display.color.VivoPartialUpdateController.this
                        android.content.Context r1 = com.android.server.display.color.VivoPartialUpdateController.m1107$$Nest$fgetmContext(r1)
                        android.content.ContentResolver r1 = r1.getContentResolver()
                        r3 = -2
                        java.lang.String r1 = android.provider.Settings.System.getStringForUser(r1, r2, r3)
                        com.android.server.display.color.VivoPartialUpdateController r2 = com.android.server.display.color.VivoPartialUpdateController.this
                        r2.updateScreenResolutionForPU(r1)
                    L5c:
                        return
                    */
                    throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.VivoPartialUpdateController.AnonymousClass1.onChange(boolean, android.net.Uri):void");
                }
            };
            ContentResolver cr = this.mContext.getContentResolver();
            cr.registerContentObserver(Settings.System.getUriFor(VIVO_USER_SETTING_RESOLUTION), false, this.mContentObserver, -2);
            String resolution = Settings.System.getStringForUser(this.mContext.getContentResolver(), VIVO_USER_SETTING_RESOLUTION, -2);
            updateScreenResolutionForPU(resolution);
            mSplitModeState = 1 == Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_SMART_MULTI_WINDOW_SPLIT_MODE_SETTING, 0, -2);
            mMultiWindowFreeformState = 1 == Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_SMART_MULTI_WINDOW_FREEFORM_SETTING, 0, -2);
            cr.registerContentObserver(Settings.System.getUriFor(VIVO_SMART_MULTI_WINDOW_FREEFORM_SETTING), false, this.mContentObserver, -2);
            cr.registerContentObserver(Settings.System.getUriFor(VIVO_SMART_MULTI_WINDOW_SPLIT_MODE_SETTING), false, this.mContentObserver, -2);
        }
        if (this.mSupportAppPartialUpdateV2) {
            initExpandState();
        }
    }

    private void initPartialUpdateEnableConfig() throws JSONException {
        String fileContent;
        if (VivoLcmUtils.isFileExist(this.mPUAppListFilePath) && (fileContent = VivoLcmUtils.readJson(this.mPUAppListFilePath)) != null) {
            try {
                JSONObject obj = new JSONObject(fileContent);
                if (obj.has("enableScreenResolution")) {
                    JSONArray screenResolution = obj.getJSONArray("enableScreenResolution");
                    if (screenResolution.length() == 2) {
                        this.mPUSRwidth = screenResolution.getInt(0);
                        this.mPUSRheight = screenResolution.getInt(1);
                    }
                }
                if (obj.has("appList")) {
                    JSONArray appList = obj.getJSONArray("appList");
                    for (int i = 0; i < appList.length(); i++) {
                        this.mPUEnableAppList.add(appList.getString(i));
                    }
                }
                if (obj.has("disabledPanelId")) {
                    this.mPartialUpdateDisabledId = obj.getInt("disabledPanelId");
                    VSlog.d(TAG, "Get disabled panel id " + this.mPartialUpdateDisabledId);
                }
            } catch (JSONException e) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePartialUpdateState() {
        boolean puEnable;
        VSlog.d(TAG, "Ready to update PU state, current state:" + this.mPUenable + " ic state:" + this.mNovaIcState + ", app:" + this.mPUstateAPP + ", rs:" + this.mPUstateScreenRS);
        boolean z = this.mPUenable;
        boolean updateNeeded = false;
        int display = this.mCurrentDisplay;
        if (this.mNovaIcState) {
            puEnable = false;
        } else if (this.mPUstateAPP || this.mPUstateScreenRS) {
            puEnable = true;
        } else {
            puEnable = false;
        }
        if (this.mSupportAppPartialUpdateV2) {
            boolean finalState = getPartialUpdateEnabledCondition() ? puEnable : false;
            VSlog.d(TAG, "Set PU state, allowed state: " + getPartialUpdateEnabledCondition() + ", final state " + finalState);
            if (finalState == this.mPUenable && display == this.mPuStateDisplay) {
                return;
            }
            this.mPUenable = finalState;
            this.mPuStateDisplay = display;
            puEnable = finalState;
            updateNeeded = true;
        }
        if (puEnable != this.mPUenable || updateNeeded) {
            this.mPUenable = puEnable;
            if (this.mDispColor != null) {
                this.mDispColor.setPartialUpdateEnable(this.mPUenable, display);
            }
            int listenerCount = this.mPUlistener.size();
            for (int i = 0; i < listenerCount; i++) {
                this.mPUlistener.get(i).onPUEnableChange(this.mPUenable);
            }
        }
    }

    public void updateScreenResolutionForPU(String screenResolution) {
        boolean state;
        if (screenResolution == null) {
            VSlog.d(TAG, "updateScreenResolutionForPU screenResolution == null");
            return;
        }
        int index = screenResolution.indexOf("x");
        int width = 0;
        int height = 0;
        if (index != -1) {
            try {
                width = Integer.valueOf(screenResolution.substring(0, index)).intValue();
                height = Integer.valueOf(screenResolution.substring(index + 1)).intValue();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (width == 0 || height == 0 || this.mPUSRwidth == 0 || this.mPUSRheight == 0) {
            VSlog.d(TAG, "failed to get screenResolution");
            return;
        }
        boolean z = this.mPUstateScreenRS;
        if (width >= this.mPUSRwidth && height >= this.mPUSRheight) {
            if (this.mAPPObserver != null && this.mAppListener != null) {
                this.mAPPObserver.unregisterListener(this.mAppListener);
            }
            state = true;
        } else {
            if (this.mAPPObserver != null && this.mAppListener != null) {
                this.mAPPObserver.registerListener(this.mAppListener);
            }
            state = false;
        }
        if (state != this.mPUstateScreenRS) {
            this.mPUstateScreenRS = state;
            updatePartialUpdateState();
        }
    }

    class PUappListener implements PackageActivityListener {
        PUappListener() {
        }

        @Override // com.android.server.display.common.callback.PackageActivityListener
        public void onForegroundPackageChanged(String name) {
            boolean state;
            boolean unused = VivoPartialUpdateController.this.mPUstateAPP;
            if (VivoPartialUpdateController.this.mPUEnableAppList.contains(name)) {
                state = true;
            } else {
                state = false;
            }
            if (state != VivoPartialUpdateController.this.mPUstateAPP) {
                VivoPartialUpdateController.this.mPUstateAPP = state;
                VivoPartialUpdateController.this.updatePartialUpdateState();
            }
        }

        @Override // com.android.server.display.common.callback.PackageActivityListener
        public void onForegroundActivityChanged(String name, int state) {
        }

        @Override // com.android.server.display.common.callback.PackageActivityListener
        public void onSplitModeChanged(boolean isSplitMode) {
        }
    }

    private class PUICstateListener implements VivoDispColor.PartialUpdateICstateListener {
        private PUICstateListener() {
        }

        @Override // com.android.server.display.color.VivoDispColor.PartialUpdateICstateListener
        public void onPUICstateChange(int state) {
            boolean icState;
            VSlog.d(VivoPartialUpdateController.TAG, "onPUICstateChange:" + state);
            if (state == 1) {
                icState = true;
            } else if (state == 2) {
                icState = false;
            } else {
                return;
            }
            if (icState != VivoPartialUpdateController.this.mNovaIcState) {
                VivoPartialUpdateController.this.mNovaIcState = icState;
                VivoPartialUpdateController.this.updatePartialUpdateState();
            }
        }
    }

    public void setPartialUpdateListener(PartialUpdateListener listener) {
        this.mPUlistener.add(listener);
    }

    private void initExpandState() {
        DeviceStateManager dm;
        if (LcmContext.mIsFlip || LcmContext.mIsFoldable) {
            VSlog.d(TAG, "mIsFlip " + LcmContext.mIsFlip);
            if (this.mContext != null && (dm = (DeviceStateManager) this.mContext.getSystemService(DeviceStateManager.class)) != null && this.mDispColor != null) {
                dm.registerCallback(new HandlerExecutor(this.mDispColor.getDispColorThreadHandler()), new ExpandStateCallback());
            }
        }
    }

    private final class ExpandStateCallback implements DeviceStateManager.DeviceStateCallback {
        private ExpandStateCallback() {
        }

        public void onDeviceStateChanged(DeviceState state) {
        }

        public void onFoldStatusChanged(int state) {
            if (1 == state) {
                VivoPartialUpdateController.mIsFolded = false;
                VivoPartialUpdateController.this.mCurrentDisplay = 0;
            } else if (state == 0) {
                VivoPartialUpdateController.mIsFolded = true;
                VivoPartialUpdateController.this.mCurrentDisplay = 1;
            }
            VSlog.d(VivoPartialUpdateController.TAG, "onFoldStatusChanged " + state + ", active display " + VivoPartialUpdateController.this.mCurrentDisplay);
            VivoPartialUpdateController.this.updatePartialUpdateState();
        }
    }

    private boolean getPartialUpdateEnabledCondition() {
        return (mMultiWindowFreeformState || mSplitModeState || this.mNovaIcState || this.mPartialUpdateDisabledId == this.mCurrentDisplay) ? false : true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSplitModeChanged() {
        mSplitModeState = 1 == Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_SMART_MULTI_WINDOW_SPLIT_MODE_SETTING, 0, -2);
        VSlog.d(TAG, "Split mode state " + mSplitModeState);
        updatePartialUpdateState();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSmartMultiWindowFreeformChanged() {
        mMultiWindowFreeformState = 1 == Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_SMART_MULTI_WINDOW_FREEFORM_SETTING, 0, -2);
        VSlog.d(TAG, "Smart multi window free form state " + mMultiWindowFreeformState);
        updatePartialUpdateState();
    }
}
