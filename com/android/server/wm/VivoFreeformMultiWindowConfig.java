package com.android.server.wm;

import android.text.TextUtils;
import android.util.FtFeature;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/* loaded from: classes.dex */
public class VivoFreeformMultiWindowConfig {
    public static final String AlWAYS_DARK_ACTIVITY = "AlwaysDarkActivity";
    public static final String AlWAYS_LIGHT_ACTIVITY = "AlwaysLightActivity";
    public static final String AlWAYS_NEED_APPLY_INSETS_ACTIVITY = "AlwaysNeedApplyInsetsActivity";
    public static final String DARK_SHADE_ACTIVITY = "DarkShadeActivity";
    public static final String FORCE_FULLSCREEN_ACTIVITY = "ForceFullScreenActivity";
    private static final String FORCE_FULL_SCREEN_ACTIVITIES_LIST_FREEFORM = "ForceFullScreenActivitieslistFreeform";
    public static final String FORCE_RELAUNCH_ACTIVITY = "ForceRelaunchActivity";
    public static final String FORCE_RELAUNCH_APP = "ForceRelaunchApp";
    public static final String FREEFORM_COMPATIBILITY_TOAST_APP = "FreeFormCompatibilityToastApp";
    public static final String FREEFORM_COMPATIBILITY_TOAST_GAME = "FreeFormCompatibilityToastGame";
    public static final String FREEFORM_EMERGENT_ACTIVITY = "FreeFormEmergentActivity";
    public static final String FREEFORM_ENABLED_APP = "FreeFormEnabledApp";
    public static final String FREEFORM_FULLSCREEN_APP = "FreeFormFullScreenApp";
    public static final String FREEFORM_GAME_CHANEL = "FreeFormGameChanel";
    public static final String FREEFORM_TYPE_GAME_APP = "FreeformGameTypeApp";
    public static final String FREEFORM_TYPE_GIHG_LOAD_GAME_APP = "FreeformHighLoadGameTypeApp";
    public static final String FREEFORM_UNENABLED_APP = "FreeFormUnEnabledApp";
    public static final String IGNORE_RELAUNCH_ACTIVITY = "IgnoreRelaunchActivity";
    private static final String IME_LIST_FREEFORM = "IMEListFreeform";
    public static final boolean IS_VIVO_FREEFORM_SUPPORT = FtFeature.isFeatureSupport("vivo.software.freeform");
    public static final String NEED_RELAUNCH_APP = "NeedRelaunchApp";
    public static final String NOT_APPLY_CAPTION_INSETS_ACTIVITY = "NotApplyCaptionInsetsActivity";
    public static final String NOT_APPLY_CAPTION_INSETS_PACKAGE = "NotApplyCaptionInsetsPackage";
    public static final String NOT_OVERLAY_APP_CONTENT_ACTIVITY = "NotOverlayAppContentActivity";
    public static final String NOT_SUPPORT_VIDEO_LANDSCAPE_FREEFORM_MODE_APP = "NotSupportVideoLandscapeApp";
    public static final String OVERLAY_LANDSCAPE_APP = "OverlayLandscapeAppPackageName";
    private static final String TAG = "VivoFreeformMultiWindowConfig";
    public static final int TYPE_ALWAYS_DARK_ACTIVITY = 29;
    public static final int TYPE_ALWAYS_LIGHT_ACTIVITY = 28;
    public static final int TYPE_ALWAYS_NEED_APPLY_INSETS_ACTIVITY = 30;
    public static final int TYPE_DARK_SHADE_ACTIVITY = 25;
    public static final int TYPE_FORCED_LANDSCAPE_FREEFORM_MODE_APP = 37;
    public static final int TYPE_FORCED_PORTRAIT_FREEFORM_MODE_APP = 36;
    public static final int TYPE_FORCE_FULLSCREEN_ACTIVITY = 21;
    public static final int TYPE_FORCE_FULL_SCREEN_ACTIVITIES_LIST_FREEFORM = 14;
    public static final int TYPE_FORCE_RELAUNCH_ACTIVITY = 20;
    public static final int TYPE_FORCE_RELAUNCH_APP = 18;
    public static final int TYPE_FREEFORM_COMPATIBILITY_TOAST_APP = 31;
    public static final int TYPE_FREEFORM_COMPATIBILITY_TOAST_GAME = 33;
    public static final int TYPE_FREEFORM_EMERGENT_ACTIVITY = 12;
    public static final int TYPE_FREEFORM_ENABLED_APP = 11;
    public static final int TYPE_FREEFORM_FULLSCREEN_APP = 10;
    public static final int TYPE_FREEFORM_GAME_APP = 27;
    public static final int TYPE_FREEFORM_GAME_CHANEL = 34;
    public static final int TYPE_FREEFORM_HIGH_LOAD_GAME_APP = 32;
    public static final int TYPE_FREEFORM_UNENABLED_APP = 16;
    public static final int TYPE_IGNORE_RELAUNCH_ACTIVITY = 19;
    public static final int TYPE_IME_LIST_FREEFORM = 15;
    public static final int TYPE_NEED_RELAUNCH_APP = 17;
    public static final int TYPE_NOT_APPLY_CAPTION_INSETS_ACTIVITY = 23;
    public static final int TYPE_NOT_APPLY_CAPTION_INSETS_PACKAGE = 22;
    public static final int TYPE_NOT_OVERLAY_APP_CONTENT_ACTIVITY = 24;
    public static final int TYPE_NOT_SUPPORT_VIDEO_LANDSCAPE_FREEFORM_MODE_APP = 26;
    public static final int TYPE_OVERLAY_LANDSCAPE_APP = 35;
    private static VivoFreeformMultiWindowConfig sVivoFreeformMultiWindowConfig;
    private ArrayList<String> mAlwaysDarkActivity;
    private ArrayList<String> mAlwaysLightActivity;
    private ArrayList<String> mAlwaysNeedApplyInsetsActivity;
    private ArrayList<String> mFreeformGameApp;
    private ArrayList<String> mFreeformHighLoadGameApp;
    private Map<String, ArrayList<String>> mForcedOrientationApp = new HashMap();
    private final String mPortPrefix = "port";
    private final String mLandPrefix = "land";
    private ArrayList<String> mForceFullScreenActivitylistFreeform = new ArrayList<>();
    private ArrayList<String> mImeListFreeform = new ArrayList<>();
    private ArrayList<String> mFreeformEnabledApp = new ArrayList<>();
    private ArrayList<String> mFreeFormUnEnabledApp = new ArrayList<>();
    private ArrayList<String> mFreeformFullScreenApp = new ArrayList<>();
    private ArrayList<String> mFreeformEmergentActivity = new ArrayList<>();
    private ArrayList<String> mFreeformCompatibilityToastApp = new ArrayList<>();
    private ArrayList<String> mFreeformCompatibilityToastGame = new ArrayList<>();
    private ArrayList<String> mFreeFormGameChanelList = new ArrayList<>();
    private ArrayList<String> mOverlayLandscapeAppPackage = new ArrayList<>();
    private ArrayList<String> mNeedRelaunchApp = new ArrayList<>();
    private ArrayList<String> mForceRelaunchApp = new ArrayList<>();
    private ArrayList<String> mIgnoreRelaunchActivity = new ArrayList<>();
    private ArrayList<String> mForceRelaunchActivity = new ArrayList<>();
    private ArrayList<String> mForceFullscreenActivity = new ArrayList<>();
    private ArrayList<String> mNotApplyCaptionInsetsPackage = new ArrayList<>();
    private ArrayList<String> mNotApplyCaptionInsetsActivity = new ArrayList<>();
    private ArrayList<String> mNotOverlayAppContentActivity = new ArrayList<>();
    private ArrayList<String> mDarkShadeActivity = new ArrayList<>();
    private ArrayList<String> mNotSupportVideoLandscapeFreeformModeApp = new ArrayList<>();

    public static VivoFreeformMultiWindowConfig getInstance() {
        if (sVivoFreeformMultiWindowConfig == null) {
            sVivoFreeformMultiWindowConfig = new VivoFreeformMultiWindowConfig();
        }
        return sVivoFreeformMultiWindowConfig;
    }

    private VivoFreeformMultiWindowConfig() {
        this.mForcedOrientationApp.put("port", new ArrayList<>());
        this.mForcedOrientationApp.put("land", new ArrayList<>());
        this.mFreeformGameApp = new ArrayList<>();
        this.mFreeformHighLoadGameApp = new ArrayList<>();
        this.mAlwaysDarkActivity = new ArrayList<>();
        this.mAlwaysLightActivity = new ArrayList<>();
        this.mAlwaysNeedApplyInsetsActivity = new ArrayList<>();
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:83:0x013e  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void setMultiWindowConfig(java.util.Map<java.lang.String, java.util.ArrayList<java.lang.String>> r5) {
        /*
            Method dump skipped, instructions count: 932
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoFreeformMultiWindowConfig.setMultiWindowConfig(java.util.Map):void");
    }

    private void parseOriginForcedOrientationSet(ArrayList<String> originSet) {
        ArrayList<String> set;
        if (originSet == null || originSet.isEmpty()) {
            return;
        }
        Iterator<String> it = originSet.iterator();
        while (it.hasNext()) {
            String item = it.next();
            if (!TextUtils.isEmpty(item)) {
                String[] splits = item.split("-");
                if (splits.length == 2 && (set = this.mForcedOrientationApp.get(splits[0])) != null) {
                    set.add(splits[1]);
                }
            }
        }
    }

    public ArrayList<String> getMultiWindowConfig(int type) {
        switch (type) {
            case 10:
                return this.mFreeformFullScreenApp;
            case 11:
                return this.mFreeformEnabledApp;
            case 12:
                return this.mFreeformEmergentActivity;
            case 13:
            case 14:
            default:
                return null;
            case 15:
                return this.mImeListFreeform;
            case 16:
                return this.mFreeFormUnEnabledApp;
            case 17:
                return this.mNeedRelaunchApp;
            case 18:
                return this.mForceRelaunchApp;
            case 19:
                return this.mIgnoreRelaunchActivity;
            case 20:
                return this.mForceRelaunchActivity;
            case 21:
                return this.mForceFullscreenActivity;
            case 22:
                return this.mNotApplyCaptionInsetsPackage;
            case 23:
                return this.mNotApplyCaptionInsetsActivity;
            case 24:
                return this.mNotOverlayAppContentActivity;
            case 25:
                return this.mDarkShadeActivity;
            case 26:
                return this.mNotSupportVideoLandscapeFreeformModeApp;
            case 27:
                return this.mFreeformGameApp;
            case 28:
                return this.mAlwaysLightActivity;
            case 29:
                return this.mAlwaysDarkActivity;
            case 30:
                return this.mAlwaysNeedApplyInsetsActivity;
            case 31:
                return this.mFreeformCompatibilityToastApp;
            case 32:
                return this.mFreeformHighLoadGameApp;
            case 33:
                return this.mFreeformCompatibilityToastGame;
            case 34:
                return this.mFreeFormGameChanelList;
            case 35:
                return this.mOverlayLandscapeAppPackage;
            case 36:
                return this.mForcedOrientationApp.get("port");
            case 37:
                return this.mForcedOrientationApp.get("land");
        }
    }
}
