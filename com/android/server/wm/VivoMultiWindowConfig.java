package com.android.server.wm;

import android.content.Context;
import android.graphics.Rect;
import android.os.FtBuild;
import android.os.Handler;
import android.os.SystemProperties;
import android.text.TextUtils;
import com.android.internal.os.BackgroundThread;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoMultiWindowConfig extends VivoMultiWindowFeature implements IVivoMultiWindowConfig {
    public static final String ADB_DEBUG_ADD = "add";
    public static final String ADB_DEBUG_DUMP = "dump";
    public static final String ADB_DEBUG_REMOVE = "remove";
    public static final String ADJUST_MAX_BOUNDS_APP = "AdjustMaxBoundsApp";
    private static final String ALLOW_ALLTYPE_DRAG_IND_APP = "AllowAllTypDragIndApp";
    private static final String ALLOW_SPLIT_APPS_PACKAGENAME_lIST = "AllowSplitAppsList";
    private static final String ALLOW_SPLIT_INPUT_METHODS = "InputMethodApp";
    public static final String APP_CHANNELS = "AppChannels";
    public static final String CHANNEL_SUFFIX = ".*";
    public static boolean DEBUG = false;
    public static final String EVENT_ID_FREEFORM_TO_SPLIT = "F339|10015";
    private static final String EVENT_ID_MULTIWINDOW_COLLABORATION_DRAG = "F339|10017";
    private static final String EVENT_ID_MULTIWINDOW_COLLABORATION_DROP = "F339|10018";
    public static final String EVENT_ID_SPLIT_TO_FREEFORM = "F339|10016";
    public static final String EVENT_ID_UNSUPPORT_TOAST = "F339|10020";
    private static final String EVENT_WRITE_TAG = "split_info:";
    private static final String FORCE_FULL_SCREEN_ACTIVITIES_LIST = "ForceFullscreenActivity";
    private static final String FORCE_RESIZABLE_ACTIVITIES_LIST = "ForceResizableActivity";
    private static final String IGNORE_RELAUNCH_ACTIVITY = "IgnoreRelaunchActivity";
    private static final String IGNORE_RELAUNCH_ACTIVITY_AFTER_SPLIT = "IgnoreRelaunchActivityAlreadySplit";
    private static final String IGNORE_RELAUNCH_APP = "IgnoreRelaunchApp";
    private static final String IGNORE_RELAUNCH_ORIENTATION_ACTIVITY = "IgnoreRelaunchOrientationActivity";
    public static final String KEY_DEFAULT = "default";
    private static final String KEY_MULTIWINDOW_DRAG_APP = "from_app";
    private static final String KEY_MULTIWINDOW_DRAG_FILE_TYPE = "file_type";
    private static final String KEY_MULTIWINDOW_DROP_APP = "to_app";
    private static final String KEY_MULT_DRAG = "stride";
    private static final String KEY_MULT_DRAG_APP = "app1";
    private static final String KEY_MULT_DROP_APP = "app2";
    private static final String KEY_SCREEN_TYPE = "screen_type";
    public static final String MODULE_ID = "F339";
    private static final String NEED_RELAUNCH_ACTIVITY = "NeedRelaunchActivity";
    private static final String NEED_RELAUNCH_APP = "NeedRelaunchApp";
    private static final String NEED_RELAUNCH_ORIENTATION_ACTIVITY = "NeedRelaunchOrientationActivity";
    private static final String NOT_ALLOW_SPLIT_APPS_PACKAGENAME_LIST = "NotAllowSplitAppsList";
    public static final String NOT_ALLOW_START_SPLIT_ACTIVITY = "NotAllowStartSplitActivity";
    public static final String REMOVE_DISPLAY_CUTOUT_ACTIVITY = "RemoveDisplayCutoutActivity";
    public static final String REMOVE_DISPLAY_CUTOUT_APP = "RemoveDisplayCutoutApp";
    public static final String REMOVE_STATUS_BAR_ACTIVITY = "RemoveStatusBarActivity";
    public static final String SMART_MULTIWINDOW_ACTIVITY = "com.vivo.smartmultiwindow.minilauncher2.Launcher";
    public static final String SMART_MULTIWINDOW_NAME = "com.vivo.smartmultiwindow";
    private static final String SUB_EVENT_ID_DRAG = "107293";
    private static final String TAG = "VivoMultiWindowConfig";
    public static final int TYPE_ADJUST_MAX_BOUNDS_APP = 70;
    public static final int TYPE_ALLOW_ALLTYPE_DRAG_IND_MASK_APP = 54;
    public static final int TYPE_ALLOW_SPLIT_APPS_PACKAGENAME_LIST = 1;
    public static final int TYPE_ALLOW_SPLIT_INPUT_METHOD = 53;
    public static final int TYPE_APP_CHANNELS = 71;
    public static final int TYPE_FORCE_FULL_SCREEN_ACTIVITIES_LIST = 3;
    public static final int TYPE_FORCE_RESIZABLE_ACTIVITIES_LIST = 5;
    public static final int TYPE_IGNORE_RELAUNCH_ACTIVITY = 19;
    public static final int TYPE_IGNORE_RELAUNCH_ACTIVITY_AFTER_SPLIT = 52;
    public static final int TYPE_IGNORE_RELAUNCH_APP = 18;
    public static final int TYPE_IGNORE_RELAUNCH_ORIENTATION_ACTIVITY = 21;
    public static final int TYPE_NEED_RELAUNCH_ACTIVITY = 17;
    public static final int TYPE_NEED_RELAUNCH_APP = 16;
    public static final int TYPE_NEED_RELAUNCH_ORIENTATION_ACTIVITY = 20;
    public static final int TYPE_NOT_ALLOW_SPLIT_APPS_PACKAGENAME_LIST = 2;
    public static final int TYPE_NOT_ALLOW_START_SPLIT_ACTIVITY = 68;
    public static final int TYPE_REMOVE_DISPLAY_CUTOUT_ACTIVITY = 73;
    public static final int TYPE_REMOVE_DISPLAY_CUTOUT_APP = 72;
    public static final int TYPE_REMOVE_STATUS_BAR_ACTIVITY = 80;
    public static final int TYPE_UNFOLD_ALLOW_SPLIT_VERTICAL_APP = 67;
    public static final int TYPE_UNFOLD_ENTER_SPLIT_TOP_ACTIVITY = 69;
    public static final String UNFOLD_ALLOW_SPLIT_VERTICAL_APP = "UnfoldAllowSplitVerticalApp";
    public static final String UNFOLD_ENTER_SPLIT_TOP_ACTIVITY = "UnfoldEnterSplitTopActivity";
    public static final String VAL_EXTERNAL_SCREEN = "0";
    public static final String VAL_INNER_SCREEN = "1";
    private static VivoMultiWindowConfig sVivoMultiWindowConfig;
    private Handler mHandler;
    private boolean mIsOverseas;
    private int mTierLevel;
    private static boolean isSplitScreenEventEnable = false;
    private static final boolean IS_FORCE_APP_SUPPORT_TOP_BOTTOM_SPLIT = "yes".equals(SystemProperties.get("persist.vivo.multiwindow.force_app_support_vertical_split_unfold", LcmProperty.DEFAULT_SYS_LOG_CTRL));
    private static final boolean ifCheckLockDebug = SystemProperties.getBoolean("persist.vivo.split_checkthreadlock", false);
    public static boolean SYS_LOG_CTRL = "yes".equals(SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL));
    public static boolean DEBUG_LOG_CTRL = "yes".equals(SystemProperties.get("persist.multiwindowlog.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL));
    private final String EVENT_ID = "1072";
    private final String SUB_EVENT_ID_EXIT_SPLIT = "107254";
    private final String KEY_MULT_SCREEN_QUIT = "quit";
    private final String KEY_MULT_SCREEN_QUIT_WAY = VCD_FF_1.KEY_WAY;
    private final String VAL_QUIT_TYPE_4 = "4";
    private boolean mMultiWindowConfigInitialization = false;
    private final Set<String> mSupportVerticalSplitUnFoldSystemApp = new HashSet(Arrays.asList("com.android.intentresolver"));
    private HashMap<String, Collection> mDebugConfigsList = new HashMap<>();
    private ArrayList<String> mAllowSplitAppslist = new ArrayList<>();
    private ArrayList<String> mNotAllowSplitAppslist = new ArrayList<>();
    private ArrayList<String> mForceFullScreenActivitylist = new ArrayList<>();
    private ArrayList<String> mForceResizableActivitylist = new ArrayList<>();
    private ArrayList<String> mNeedRelaunchApp = new ArrayList<>();
    private ArrayList<String> mNeedRelaunchActivity = new ArrayList<>();
    private ArrayList<String> mIgnoreRelaunchApp = new ArrayList<>();
    private ArrayList<String> mIgnoreRelaunchActivity = new ArrayList<>();
    private ArrayList<String> mIgnoreRelaunchActivityAlreadySplit = new ArrayList<>();
    private ArrayList<String> mNeedRelaunchOrientationActivity = new ArrayList<>();
    private ArrayList<String> mIgnoreRelaunchOrientationActivity = new ArrayList<>();
    private ArrayList<String> mAllowSplitInputMethods = new ArrayList<>();
    private HashSet<String> mUnfoldAllowSplitVerticalApp = new HashSet<>();
    private HashSet<String> mUnfoldEnterSplitTopActivity = new HashSet<>();
    private HashSet<String> mNotAllowStartSplitActivity = new HashSet<>();
    private ArrayList<String> mVivoAllowAllTypeDragIndMaskApp = new ArrayList<>();
    private HashSet<String> mAdjustMaxBoundsApp = new HashSet<>();
    private HashSet<String> mRemoveDisplayCutoutApp = new HashSet<>();
    private HashSet<String> mRemoveDisplayCutoutActivity = new HashSet<>();
    private HashSet<String> mRemoveStatusBarActivity = new HashSet<>();
    private ArrayList<String> mAppChannels = new ArrayList<>();

    static {
        DEBUG = SYS_LOG_CTRL || DEBUG_LOG_CTRL;
    }

    public static VivoMultiWindowConfig getInstance() {
        if (sVivoMultiWindowConfig == null) {
            synchronized (VivoMultiWindowConfig.class) {
                if (sVivoMultiWindowConfig == null) {
                    sVivoMultiWindowConfig = new VivoMultiWindowConfig();
                }
            }
        }
        return sVivoMultiWindowConfig;
    }

    private void addDefaultValueToList() {
        if (this.mNotAllowSplitAppslist != null) {
            this.mNotAllowSplitAppslist.add("com.bbk.SuperPowerSave");
        }
        if (this.mIgnoreRelaunchActivity != null) {
            this.mIgnoreRelaunchActivity.add("com.bbk.SuperPowerSave/.SuperPowerSaveActivity");
        } else {
            VSlog.wtf(TAG, "ignore relaunch activity list is null");
        }
    }

    private VivoMultiWindowConfig() {
        this.mHandler = null;
        this.mTierLevel = 0;
        this.mIsOverseas = false;
        if (BackgroundThread.getHandler().getLooper() != null) {
            this.mHandler = new Handler(BackgroundThread.getHandler().getLooper());
        }
        addDefaultValueToList();
        initDebugConfigsList();
        this.mTierLevel = FtBuild.getTierLevel();
        this.mIsOverseas = FtBuild.isOverSeas();
        dumpCurrentConfig();
    }

    void dumpArrayList(String info, Collection<String> list) {
        if (list != null) {
            VSlog.v(TAG, "" + info + VivoWmsFoldUiUtil.COLON_SEPARATOR + Arrays.toString(list.toArray()));
        } else {
            VSlog.v(TAG, "" + info + ":<null>");
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:8:0x0023  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void setMultiWindowConfig(java.util.Map<java.lang.String, java.util.ArrayList<java.lang.String>> r6) {
        /*
            Method dump skipped, instructions count: 982
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoMultiWindowConfig.setMultiWindowConfig(java.util.Map):void");
    }

    private Collection<String> getMultiWindowConfig(int type) {
        switch (type) {
            case 1:
                return this.mAllowSplitAppslist;
            case 2:
                return this.mNotAllowSplitAppslist;
            case 3:
                return this.mForceFullScreenActivitylist;
            case 5:
                return this.mForceResizableActivitylist;
            case 16:
                return this.mNeedRelaunchApp;
            case 17:
                return this.mNeedRelaunchActivity;
            case 18:
                return this.mIgnoreRelaunchApp;
            case 19:
                return this.mIgnoreRelaunchActivity;
            case 20:
                return this.mNeedRelaunchOrientationActivity;
            case 21:
                return this.mIgnoreRelaunchOrientationActivity;
            case 52:
                return this.mIgnoreRelaunchActivityAlreadySplit;
            case 53:
                return this.mAllowSplitInputMethods;
            case 54:
                return this.mVivoAllowAllTypeDragIndMaskApp;
            case 67:
                return this.mUnfoldAllowSplitVerticalApp;
            case 68:
                return this.mNotAllowStartSplitActivity;
            case 69:
                return this.mUnfoldEnterSplitTopActivity;
            case 70:
                return this.mAdjustMaxBoundsApp;
            case 71:
                return this.mAppChannels;
            case 72:
                return this.mRemoveDisplayCutoutApp;
            case 73:
                return this.mRemoveDisplayCutoutActivity;
            case 80:
                return this.mRemoveStatusBarActivity;
            default:
                VSlog.v(TAG, "getMultiWindowConfig:unknown type " + type);
                return null;
        }
    }

    public String replaceAppChannelPackage(String packageName) {
        for (int i = 0; i < this.mAppChannels.size(); i++) {
            if (this.mAppChannels.get(i) != null) {
                String channel = LcmContext.LCM_JSON_DELIMITER_OBJ + this.mAppChannels.get(i);
                int endIndex = packageName.indexOf(channel, packageName.length() - channel.length());
                if (endIndex > 0 && endIndex < packageName.length()) {
                    return packageName.substring(0, endIndex);
                }
            }
        }
        return packageName;
    }

    public boolean isInListByType(int type, String str) {
        Collection list = getMultiWindowConfig(type);
        if (list == null || str == null) {
            return false;
        }
        if (isAppPackageNameType(type)) {
            return getInListNameConsiderChannel(list, str) != null;
        }
        return list.contains(str);
    }

    public String getInListNameConsiderChannel(Collection<String> list, String name) {
        if (list.contains(name)) {
            return name;
        }
        String noChannel = replaceAppChannelPackage(name);
        if (noChannel == name) {
            String starPkg = replaceSuffixStar(name);
            if (starPkg != null && list.contains(starPkg)) {
                return starPkg;
            }
        } else if (list.contains(noChannel)) {
            return noChannel;
        }
        String starPkg2 = noChannel + CHANNEL_SUFFIX;
        if (list.contains(starPkg2)) {
            return starPkg2;
        }
        return null;
    }

    private boolean isAppPackageNameType(int type) {
        return type == 1 || type == 2 || type == 16 || type == 18 || type == 53 || type == 70 || type == 72 || type == 67 || type == 54;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:32:0x0065  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean isAppPackageNameType(java.lang.String r4) {
        /*
            r3 = this;
            int r0 = r4.hashCode()
            r1 = 0
            r2 = 1
            switch(r0) {
                case -2106698235: goto L5b;
                case -1279074636: goto L51;
                case -578664585: goto L47;
                case -253472096: goto L3d;
                case -48127447: goto L33;
                case 74568407: goto L28;
                case 1019728577: goto L1e;
                case 1150431478: goto L14;
                case 1996426057: goto La;
                default: goto L9;
            }
        L9:
            goto L65
        La:
            java.lang.String r0 = "IgnoreRelaunchApp"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L9
            r0 = 3
            goto L66
        L14:
            java.lang.String r0 = "InputMethodApp"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L9
            r0 = 4
            goto L66
        L1e:
            java.lang.String r0 = "AllowSplitAppsList"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L9
            r0 = r1
            goto L66
        L28:
            java.lang.String r0 = "RemoveDisplayCutoutApp"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L9
            r0 = 8
            goto L66
        L33:
            java.lang.String r0 = "AllowAllTypDragIndApp"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L9
            r0 = 6
            goto L66
        L3d:
            java.lang.String r0 = "UnfoldAllowSplitVerticalApp"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L9
            r0 = 5
            goto L66
        L47:
            java.lang.String r0 = "AdjustMaxBoundsApp"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L9
            r0 = 7
            goto L66
        L51:
            java.lang.String r0 = "NotAllowSplitAppsList"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L9
            r0 = r2
            goto L66
        L5b:
            java.lang.String r0 = "NeedRelaunchApp"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L9
            r0 = 2
            goto L66
        L65:
            r0 = -1
        L66:
            switch(r0) {
                case 0: goto L6a;
                case 1: goto L6a;
                case 2: goto L6a;
                case 3: goto L6a;
                case 4: goto L6a;
                case 5: goto L6a;
                case 6: goto L6a;
                case 7: goto L6a;
                case 8: goto L6a;
                default: goto L69;
            }
        L69:
            return r1
        L6a:
            return r2
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoMultiWindowConfig.isAppPackageNameType(java.lang.String):boolean");
    }

    public boolean isAllowSplitApp(String packageName) {
        boolean zIsInListByType;
        synchronized (this) {
            zIsInListByType = isInListByType(1, packageName);
        }
        return zIsInListByType;
    }

    public boolean isNotAllowSplitApp(String packageName) {
        boolean zIsInListByType;
        synchronized (this) {
            zIsInListByType = isInListByType(2, packageName);
        }
        return zIsInListByType;
    }

    public boolean isForceFullscreenActivity(String fullActivityName) {
        boolean zIsInListByType;
        synchronized (this) {
            zIsInListByType = isInListByType(3, fullActivityName);
        }
        return zIsInListByType;
    }

    public boolean isForceResizableActivity(String fullActivityName) {
        boolean zIsInListByType;
        synchronized (this) {
            zIsInListByType = isInListByType(5, fullActivityName);
        }
        return zIsInListByType;
    }

    public boolean isAppSupportVerticalSplitUnFold(String packageName) {
        boolean zIsInListByType;
        if (IS_FORCE_APP_SUPPORT_TOP_BOTTOM_SPLIT) {
            return true;
        }
        synchronized (this) {
            zIsInListByType = isInListByType(67, packageName);
        }
        return zIsInListByType;
    }

    public void addAppSupportVerticalSplitUnFold(String packageName) {
        synchronized (this) {
            Collection c = getMultiWindowConfig(67);
            if (c != null && !c.contains(packageName)) {
                c.add(packageName);
            }
        }
    }

    public boolean isNeedRelaunchApp(String packageName) {
        boolean zIsInListByType;
        synchronized (this) {
            zIsInListByType = isInListByType(16, packageName);
        }
        return zIsInListByType;
    }

    public boolean isNeedRelaunchActivity(String fullActivityName) {
        boolean zIsInListByType;
        synchronized (this) {
            zIsInListByType = isInListByType(17, fullActivityName);
        }
        return zIsInListByType;
    }

    public boolean isIgnoreRelaunchApp(String packageName) {
        boolean zIsInListByType;
        synchronized (this) {
            zIsInListByType = isInListByType(18, packageName);
        }
        return zIsInListByType;
    }

    public boolean isIgnoreRelaunchActivity(String fullActivityName) {
        boolean zIsInListByType;
        synchronized (this) {
            zIsInListByType = isInListByType(19, fullActivityName);
        }
        return zIsInListByType;
    }

    public boolean isIgnoreRelaunchActivityAlreadySplit(String fullActivityName) {
        boolean zIsInListByType;
        synchronized (this) {
            zIsInListByType = isInListByType(52, fullActivityName);
        }
        return zIsInListByType;
    }

    public boolean isNeedRelaunchOrientationActivity(String fullActivityName) {
        boolean zIsInListByType;
        synchronized (this) {
            zIsInListByType = isInListByType(20, fullActivityName);
        }
        return zIsInListByType;
    }

    public boolean isIgnoreRelaunchOrientationActivity(String fullActivityName) {
        boolean zIsInListByType;
        synchronized (this) {
            zIsInListByType = isInListByType(21, fullActivityName);
        }
        return zIsInListByType;
    }

    public boolean isVivoAllowSplitInputMethod(String packageName) {
        boolean zIsInListByType;
        synchronized (this) {
            zIsInListByType = isInListByType(53, packageName);
        }
        return zIsInListByType;
    }

    public boolean isVivoAllowAllTypeDragIndMaskApp(String packageName) {
        boolean zIsInListByType;
        synchronized (this) {
            zIsInListByType = isInListByType(54, packageName);
        }
        return zIsInListByType;
    }

    public boolean isUnfoldEnterSplitTopActivity(String fullActivityName) {
        boolean zIsInListByType;
        synchronized (this) {
            zIsInListByType = isInListByType(69, fullActivityName);
        }
        return zIsInListByType;
    }

    public boolean isAdjustMaxBoundsApp(String packageName) {
        boolean zIsInListByType;
        synchronized (this) {
            zIsInListByType = isInListByType(70, packageName);
        }
        return zIsInListByType;
    }

    public boolean isRemoveDisplayCutoutApp(String packageName) {
        boolean zIsInListByType;
        synchronized (this) {
            zIsInListByType = isInListByType(72, packageName);
        }
        return zIsInListByType;
    }

    public boolean isRemoveDisplayCutoutActivity(String fullActivityName) {
        boolean zIsInListByType;
        synchronized (this) {
            zIsInListByType = isInListByType(73, fullActivityName);
        }
        return zIsInListByType;
    }

    public boolean isRemoveStatusBarActivity(String fullActivityName) {
        boolean zIsInListByType;
        synchronized (this) {
            zIsInListByType = isInListByType(80, fullActivityName);
        }
        return zIsInListByType;
    }

    public boolean isMultiWindowConfigInitialization() {
        return this.mMultiWindowConfigInitialization;
    }

    boolean isMultiWindowSupport() {
        return IS_VIVO_SUPPORT_MULTIWINDOW_PROPERTY;
    }

    public void enterFreeformFromSplitScreenEvent(final Context context) {
        if (this.mHandler != null) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoMultiWindowConfig$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$enterFreeformFromSplitScreenEvent$0(context);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: enterFreeformFromSplitScreenProcess, reason: merged with bridge method [inline-methods] */
    public void lambda$enterFreeformFromSplitScreenEvent$0(Context context) {
        try {
            HashMap<String, String> params = new HashMap<>();
            params.put("uuid", UUID.randomUUID().toString());
            params.put(KEY_DEFAULT, "1");
            EventTransfer.getInstance().singleEvent("F339", EVENT_ID_SPLIT_TO_FREEFORM, System.currentTimeMillis(), 0L, params);
        } catch (Exception exception) {
            VSlog.e(TAG, "enterFreeformFromSplitScreenProcess event processing Error e = " + exception);
            exception.printStackTrace();
        }
    }

    public void enterSplitScreenFromFreeformEvent(final Context context, final String pkgName, final String bgPkgName, final int bgAppMode, final boolean isLandcape, final boolean isDrag, final Rect enterBounds, final String screenType) {
        if (this.mHandler != null) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoMultiWindowConfig$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$enterSplitScreenFromFreeformEvent$1(context, pkgName, bgPkgName, bgAppMode, isLandcape, isDrag, enterBounds, screenType);
                }
            });
        }
    }

    public void enterUnSupportToastEvent(final Context context, final String pkgName, final int pop_name, final int way) {
        if (this.mHandler != null) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoMultiWindowConfig$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$enterUnSupportToastEvent$2(context, pkgName, pop_name, way);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: enterUnSupportToastProcess, reason: merged with bridge method [inline-methods] */
    public void lambda$enterUnSupportToastEvent$2(Context context, String pkgName, int pop_name, int way) {
        try {
            HashMap<String, String> params = new HashMap<>();
            params.put("uuid", UUID.randomUUID().toString());
            params.put("pkgname", pkgName);
            params.put("pop_name", Integer.toString(pop_name));
            params.put(VCD_FF_1.KEY_WAY, Integer.toString(way));
            EventTransfer.getInstance().singleEvent("F339", EVENT_ID_UNSUPPORT_TOAST, System.currentTimeMillis(), 0L, params);
        } catch (Exception exception) {
            VSlog.e(TAG, "enterUnSupportToastProcess event processing Error e = " + exception);
            exception.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: enterSplitScreenFromFreeProcess, reason: merged with bridge method [inline-methods] */
    public void lambda$enterSplitScreenFromFreeformEvent$1(Context context, String pkgName, String bgPkgName, int bgAppMode, boolean isLandcape, boolean isDrag, Rect enterBounds, String screenType) {
        int direction;
        try {
            HashMap<String, String> params = new HashMap<>();
            params.put("uuid", UUID.randomUUID().toString());
            params.put(KEY_DEFAULT, "1");
            try {
                params.put("pkgname", pkgName);
                try {
                    params.put(VCD_FF_1.KEY_BACKGROUND_PACKAGE_NAME, bgPkgName);
                    if (bgAppMode > 0) {
                        params.put(VCD_FF_1.KEY_SETTING_TYPE, Integer.toString(bgAppMode));
                    } else {
                        params.put(VCD_FF_1.KEY_SETTING_TYPE, "");
                    }
                    params.put("type", isLandcape ? "horizontal" : "vertical");
                    params.put("default_way", Integer.toString(isDrag ? 1 : 2));
                    boolean isTopOrLeft = enterBounds.top == 0 && enterBounds.left == 0;
                    if (("1".equals(screenType) && VivoMultiWindowSwitcherUtil.sIsFoldableDevice) || isLandcape) {
                        direction = isTopOrLeft ? 1 : 2;
                    } else {
                        direction = isTopOrLeft ? 3 : 4;
                    }
                    params.put("direction", Integer.toString(direction));
                    params.put("screen_type", screenType);
                    EventTransfer.getInstance().singleEvent("F339", EVENT_ID_FREEFORM_TO_SPLIT, System.currentTimeMillis(), 0L, params);
                } catch (Exception e) {
                    exception = e;
                    VSlog.e(TAG, "enterSplitScreenFromFreeProcess event processing Error e = " + exception);
                    exception.printStackTrace();
                }
            } catch (Exception e2) {
                exception = e2;
                VSlog.e(TAG, "enterSplitScreenFromFreeProcess event processing Error e = " + exception);
                exception.printStackTrace();
            }
        } catch (Exception e3) {
            exception = e3;
        }
    }

    public void splitBackEventThreadRun(final Context context) {
        if (!this.mIsOverseas && this.mHandler != null) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoMultiWindowConfig$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$splitBackEventThreadRun$3(context);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: splitBackExiEventProcess, reason: merged with bridge method [inline-methods] */
    public void lambda$splitBackEventThreadRun$3(Context context) {
    }

    public void splitDragEventThreadRun(final Context context, final String dragPackage, final String dropPackage, final String fileType, final boolean inDragEvent) {
        if (!this.mIsOverseas && this.mHandler != null) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoMultiWindowConfig$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$splitDragEventThreadRun$4(context, dragPackage, dropPackage, fileType, inDragEvent);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:13:0x002b A[RETURN] */
    /* JADX WARN: Removed duplicated region for block: B:26:0x002c A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* renamed from: splitDragEventProcess, reason: merged with bridge method [inline-methods] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void lambda$splitDragEventThreadRun$4(android.content.Context r15, java.lang.String r16, java.lang.String r17, java.lang.String r18, boolean r19) {
        /*
            r14 = this;
            r1 = r16
            r2 = r17
            java.lang.String r3 = "VivoMultiWindowConfig"
            java.util.HashMap r0 = new java.util.HashMap     // Catch: java.lang.Exception -> L23
            r0.<init>()     // Catch: java.lang.Exception -> L23
            java.lang.String r4 = "from_app"
            r0.put(r4, r1)     // Catch: java.lang.Exception -> L23
            java.lang.String r4 = "to_app"
            r0.put(r4, r2)     // Catch: java.lang.Exception -> L23
            java.lang.String r4 = "file_type"
            r5 = r18
            r0.put(r4, r5)     // Catch: java.lang.Exception -> L21
            goto L29
        L21:
            r0 = move-exception
            goto L26
        L23:
            r0 = move-exception
            r5 = r18
        L26:
            r0.printStackTrace()
        L29:
            if (r19 != 0) goto L2c
            return
        L2c:
            com.vivo.common.VivoCollectData r0 = com.vivo.common.VivoCollectData.getInstance(r15)     // Catch: java.lang.Exception -> Lab
            java.lang.String r4 = "1072"
            boolean r4 = r0.getControlInfo(r4)     // Catch: java.lang.Exception -> Lab
            com.android.server.wm.VivoMultiWindowConfig.isSplitScreenEventEnable = r4     // Catch: java.lang.Exception -> Lab
            boolean r4 = com.android.server.wm.VivoMultiWindowConfig.DEBUG     // Catch: java.lang.Exception -> Lab
            if (r4 == 0) goto L54
            java.lang.StringBuilder r4 = new java.lang.StringBuilder     // Catch: java.lang.Exception -> Lab
            r4.<init>()     // Catch: java.lang.Exception -> Lab
            java.lang.String r6 = "attachStack isSplitScreenEventEnable = "
            java.lang.StringBuilder r4 = r4.append(r6)     // Catch: java.lang.Exception -> Lab
            boolean r6 = com.android.server.wm.VivoMultiWindowConfig.isSplitScreenEventEnable     // Catch: java.lang.Exception -> Lab
            java.lang.StringBuilder r4 = r4.append(r6)     // Catch: java.lang.Exception -> Lab
            java.lang.String r4 = r4.toString()     // Catch: java.lang.Exception -> Lab
            vivo.util.VSlog.i(r3, r4)     // Catch: java.lang.Exception -> Lab
        L54:
            boolean r4 = com.android.server.wm.VivoMultiWindowConfig.isSplitScreenEventEnable     // Catch: java.lang.Exception -> Lab
            if (r4 == 0) goto Laa
            java.util.HashMap r4 = new java.util.HashMap     // Catch: java.lang.Exception -> Lab
            r4.<init>()     // Catch: java.lang.Exception -> Lab
            java.lang.String r6 = "uuid"
            java.util.UUID r7 = java.util.UUID.randomUUID()     // Catch: java.lang.Exception -> Lab
            java.lang.String r7 = r7.toString()     // Catch: java.lang.Exception -> Lab
            r4.put(r6, r7)     // Catch: java.lang.Exception -> Lab
            java.lang.String r6 = "stride"
            java.lang.String r7 = "1"
            r4.put(r6, r7)     // Catch: java.lang.Exception -> Lab
            java.lang.String r6 = "app1"
            r4.put(r6, r1)     // Catch: java.lang.Exception -> Lab
            java.lang.String r6 = "app2"
            r4.put(r6, r2)     // Catch: java.lang.Exception -> Lab
            com.vivo.vcodetransbase.EventTransfer r6 = com.vivo.vcodetransbase.EventTransfer.getInstance()     // Catch: java.lang.Exception -> Lab
            java.lang.String r7 = "1072"
            java.lang.String r8 = "107293"
            long r9 = java.lang.System.currentTimeMillis()     // Catch: java.lang.Exception -> Lab
            r11 = 0
            r13 = r4
            r6.singleEvent(r7, r8, r9, r11, r13)     // Catch: java.lang.Exception -> Lab
            boolean r6 = com.android.server.wm.VivoMultiWindowConfig.DEBUG     // Catch: java.lang.Exception -> Lab
            if (r6 == 0) goto Laa
            java.lang.StringBuilder r6 = new java.lang.StringBuilder     // Catch: java.lang.Exception -> Lab
            r6.<init>()     // Catch: java.lang.Exception -> Lab
            java.lang.String r7 = "split_info:107293 -- split drag event : params = "
            java.lang.StringBuilder r6 = r6.append(r7)     // Catch: java.lang.Exception -> Lab
            java.lang.StringBuilder r6 = r6.append(r4)     // Catch: java.lang.Exception -> Lab
            java.lang.String r6 = r6.toString()     // Catch: java.lang.Exception -> Lab
            vivo.util.VSlog.d(r3, r6)     // Catch: java.lang.Exception -> Lab
        Laa:
            goto Lc6
        Lab:
            r0 = move-exception
            java.lang.StringBuilder r4 = new java.lang.StringBuilder
            r4.<init>()
            java.lang.String r6 = "splitdrag devent processing Error e = "
            java.lang.StringBuilder r4 = r4.append(r6)
            java.lang.StringBuilder r4 = r4.append(r0)
            java.lang.String r4 = r4.toString()
            vivo.util.VSlog.e(r3, r4)
            r0.printStackTrace()
        Lc6:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoMultiWindowConfig.lambda$splitDragEventThreadRun$4(android.content.Context, java.lang.String, java.lang.String, java.lang.String, boolean):void");
    }

    public static void checkSplitThreadLockIfEnabled(String funcTag, Object lockObj) {
        if (ifCheckLockDebug) {
            VSlog.i(TAG, funcTag + " checkSplitThreadLock " + Thread.holdsLock(lockObj) + " thread name =" + Thread.currentThread().getName() + " thread id = " + Thread.currentThread().getId());
        }
    }

    void dumpCurrentConfig() {
        VSlog.v(TAG, "MultiWindowConfig:");
        VSlog.v(TAG, "        IS_VIVO_SUPPORT_MULTIWINDOW_PROPERTY:" + IS_VIVO_SUPPORT_MULTIWINDOW_PROPERTY);
        VSlog.v(TAG, "        IS_VIVO_SUPPORT_MULTIWINDOW_DEBUG_PROPERTY:" + IS_VIVO_SUPPORT_MULTIWINDOW_DEBUG_PROPERTY);
        VSlog.v(TAG, "        IS_VIVO_AM_RESIZABLE_PROPERTY:" + IS_VIVO_AM_RESIZABLE_PROPERTY);
        VSlog.v(TAG, "        IS_VIVO_AM_RELAUNCH_PROPERTY:" + IS_VIVO_AM_RELAUNCH_PROPERTY);
        VSlog.v(TAG, "        IS_VIVO_DOUBLE_RESUME_PROPERTY:" + IS_VIVO_DOUBLE_RESUME_PROPERTY);
        VSlog.v(TAG, "        IS_VIVO_ROTATE_FREE:" + IS_VIVO_ROTATE_FREE);
        VSlog.v(TAG, "        IS_VIVO_DEFER_ROTATE:" + IS_VIVO_DEFER_ROTATE);
        VSlog.v(TAG, "        IS_VIVO_SPLIT_NAV_COLOR:" + IS_VIVO_SPLIT_NAV_COLOR);
        VSlog.v(TAG, "        IS_VIVO_SPLIT_BACK_PROCESS:" + IS_VIVO_SPLIT_BACK_PROCESS);
        VSlog.v(TAG, "        TIERLEVEL:" + this.mTierLevel);
        VSlog.v(TAG, "        ISOVERSEAS:" + this.mIsOverseas);
    }

    public static void updateDebugConfigs(boolean logOpen) {
        SYS_LOG_CTRL = logOpen;
        DEBUG_LOG_CTRL = "yes".equals(SystemProperties.get("persist.multiwindowlog.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL));
        DEBUG = SYS_LOG_CTRL || DEBUG_LOG_CTRL;
    }

    public static boolean isDebugAllPrivateInfo() {
        return DEBUG_ALL_SPLIT_PRIV_LOG;
    }

    public static final String replaceSuffixStar(String originPackage) {
        int splitIndex = originPackage.lastIndexOf(LcmContext.LCM_JSON_DELIMITER_OBJ);
        if (splitIndex > 0 && splitIndex < originPackage.length()) {
            return originPackage.substring(0, splitIndex) + CHANNEL_SUFFIX;
        }
        return null;
    }

    private void initDebugConfigsList() {
        this.mDebugConfigsList.put(ALLOW_SPLIT_APPS_PACKAGENAME_lIST, this.mAllowSplitAppslist);
        this.mDebugConfigsList.put(NOT_ALLOW_SPLIT_APPS_PACKAGENAME_LIST, this.mNotAllowSplitAppslist);
        this.mDebugConfigsList.put(FORCE_FULL_SCREEN_ACTIVITIES_LIST, this.mForceFullScreenActivitylist);
        this.mDebugConfigsList.put(FORCE_RESIZABLE_ACTIVITIES_LIST, this.mForceResizableActivitylist);
        this.mDebugConfigsList.put("NeedRelaunchApp", this.mNeedRelaunchApp);
        this.mDebugConfigsList.put(NEED_RELAUNCH_ACTIVITY, this.mNeedRelaunchActivity);
        this.mDebugConfigsList.put(IGNORE_RELAUNCH_APP, this.mIgnoreRelaunchApp);
        this.mDebugConfigsList.put("IgnoreRelaunchActivity", this.mIgnoreRelaunchActivity);
        this.mDebugConfigsList.put(IGNORE_RELAUNCH_ACTIVITY_AFTER_SPLIT, this.mIgnoreRelaunchActivityAlreadySplit);
        this.mDebugConfigsList.put(NEED_RELAUNCH_ORIENTATION_ACTIVITY, this.mNeedRelaunchOrientationActivity);
        this.mDebugConfigsList.put(IGNORE_RELAUNCH_ORIENTATION_ACTIVITY, this.mIgnoreRelaunchOrientationActivity);
        this.mDebugConfigsList.put(ALLOW_SPLIT_INPUT_METHODS, this.mAllowSplitInputMethods);
        this.mDebugConfigsList.put(UNFOLD_ALLOW_SPLIT_VERTICAL_APP, this.mUnfoldAllowSplitVerticalApp);
        this.mDebugConfigsList.put(UNFOLD_ENTER_SPLIT_TOP_ACTIVITY, this.mUnfoldEnterSplitTopActivity);
        this.mDebugConfigsList.put(NOT_ALLOW_START_SPLIT_ACTIVITY, this.mNotAllowStartSplitActivity);
        this.mDebugConfigsList.put(ALLOW_ALLTYPE_DRAG_IND_APP, this.mVivoAllowAllTypeDragIndMaskApp);
        this.mDebugConfigsList.put(ADJUST_MAX_BOUNDS_APP, this.mAdjustMaxBoundsApp);
        this.mDebugConfigsList.put(REMOVE_DISPLAY_CUTOUT_APP, this.mRemoveDisplayCutoutApp);
        this.mDebugConfigsList.put(REMOVE_DISPLAY_CUTOUT_ACTIVITY, this.mRemoveDisplayCutoutActivity);
        this.mDebugConfigsList.put(REMOVE_STATUS_BAR_ACTIVITY, this.mRemoveStatusBarActivity);
    }

    String debugAddMultiWindowConfigWithType(String type, String packageName, String activityName) {
        String name = isAppPackageNameType(type) ? packageName : activityName;
        if (TextUtils.isEmpty(name)) {
            return "Config: packageName is Null";
        }
        Collection c = this.mDebugConfigsList.get(type);
        if (c == null) {
            return "Config: cannot get type " + type;
        }
        c.add(name);
        return "Config: " + name + " add to " + type;
    }

    String debugRemoveMultiWindowConfigWithType(String type, String packageName, String activityName) {
        String name = isAppPackageNameType(type) ? packageName : activityName;
        if (TextUtils.isEmpty(name)) {
            return "Config: packageName is Null";
        }
        Collection c = this.mDebugConfigsList.get(type);
        if (c == null) {
            return "Config: cannot get type " + type;
        }
        c.remove(name);
        return "Config: " + name + " remove from " + type;
    }

    String debugDumpMultiWindowConfigWithType(final String packageName, final String activityName) {
        final StringBuilder sb = new StringBuilder();
        if ("list".equals(packageName)) {
            sb.append("Config: List Names");
            this.mDebugConfigsList.forEach(new BiConsumer() { // from class: com.android.server.wm.VivoMultiWindowConfig$$ExternalSyntheticLambda3
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    sb.append("\n").append((String) obj);
                }
            });
        } else {
            final ArrayList<String> pkgTypes = new ArrayList<>();
            final ArrayList<String> actTypes = new ArrayList<>();
            this.mDebugConfigsList.forEach(new BiConsumer() { // from class: com.android.server.wm.VivoMultiWindowConfig$$ExternalSyntheticLambda4
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    VivoMultiWindowConfig.lambda$debugDumpMultiWindowConfigWithType$6(packageName, pkgTypes, activityName, actTypes, (String) obj, (Collection) obj2);
                }
            });
            sb.append("Config:");
            if (!TextUtils.isEmpty(packageName)) {
                sb.append("\n");
                sb.append(packageName + " in " + pkgTypes);
            }
            if (!TextUtils.isEmpty(activityName)) {
                sb.append("\n");
                sb.append(activityName + " in " + actTypes);
            }
        }
        return sb.toString();
    }

    static /* synthetic */ void lambda$debugDumpMultiWindowConfigWithType$6(String packageName, ArrayList pkgTypes, String activityName, ArrayList actTypes, String type, Collection collection) {
        if (collection.contains(packageName)) {
            pkgTypes.add(type);
        }
        if (collection.contains(activityName)) {
            actTypes.add(type);
        }
    }
}
