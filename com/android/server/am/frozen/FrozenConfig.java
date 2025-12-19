package com.android.server.am.frozen;

import android.content.ComponentName;
import android.os.Bundle;
import android.os.SystemProperties;
import android.text.TextUtils;
import com.android.server.am.FreezeStateHelperImpl;
import com.android.server.am.ProcessRecord;
import com.android.server.am.frozen.policy.FrozenAppRecord;
import com.android.server.am.frozen.policy.FrozenImApp;
import com.android.server.am.frozen.policy.FrozenQuicker;
import com.android.server.am.frozen.state.SystemState;
import com.android.server.am.frozen.state.WorkingStateManager;
import com.android.server.audio.VivoAudioServiceImpl;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.freezer.FreezeStateSupervisor;
import com.vivo.services.proxcali.GameSdkInfoListener;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.scene.list.InputMethodScene;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FrozenConfig {
    private static final String ACTION_PREFIX = "action_prefix_";
    private static final String BINDER_FULL_THAW_OPT_SUPPORT = "binder_full_thaw_opt";
    private static final String PACKAGE_LIST_AOSP_FROZEN_EXEMPT = "aosp_frozen_exempt_list";
    private static final String PACKAGE_LIST_IM_FROZEN_CLOSE_SOCKET = "im_frozen_csocket";
    private static final String PACKAGE_LIST_IM_FROZEN_PUSH = "im_push";
    public static final String PACKAGE_LIST_PERIOD_BLACK = "period_unfreeze_black_list";
    public static final String PACKAGE_LIST_TYPE_ALARM_APP = "alarm_app";
    public static final String PACKAGE_LIST_TYPE_APP_WIDGET_SHOW = "app_widget_show";
    public static final String PACKAGE_LIST_TYPE_BINDER_PROXY = "binder_proxy";
    public static final String PACKAGE_LIST_TYPE_DOWNLOAD_APP = "download";
    public static final String PACKAGE_LIST_TYPE_DOWNLOAD_THRESHOLD = "download_threshold";
    public static final String PACKAGE_LIST_TYPE_FROZEN_OFFLINE = "frozen_offline";
    public static final String PACKAGE_LIST_TYPE_IGNORE_BLACK = "ignore_black";
    public static final String PACKAGE_LIST_TYPE_JOB_APP = "job_app";
    public static final String PACKAGE_LIST_TYPE_NO_NOTI_DOWNLOAD = "no_noti_download";
    public static final String PACKAGE_LIST_TYPE_REQUEST_AUDIO_FOCUS = "request_audio_focus";
    public static final String PACKAGE_LIST_TYPE_REQUEST_DPMS_PERSISTENT = "type_request_dpms_persistent";
    public static final String PACKAGE_LIST_TYPE_UNFREEZE_PERIOD = "unfreeze_period";
    public static final String PACKAGE_LIST_TYPE_UNFROZEN_INITIATIVE_BROADCAST = "unfrozen_initiative_broadcast";
    private static final String PKG_ALL = "*";
    private static final String POWER_SAVE_FROZEN = "power_save_frozen";
    private static final String POWER_SAVE_STATE = "power_save_state";
    public static final int POWER_SAVE_STATE_ENTER = 1;
    private static final int POWER_SAVE_STATE_EXIT = 0;
    public static final int POWER_SAVE_STATE_REMOVE = 3;
    public static final int POWER_SAVE_STATE_UPDATE = 2;
    private static final String TAG = "FrozenConfig";
    private static final String UNFREEZE_PERIOD_TYPE_NORMAL = "unfreeze_period_normal";
    private static final String UNFREEZE_PERIOD_TYPE_PLUG = "unfreeze_period_plug";
    private static final String WHITE_LIST = "white_list";
    private static final String WIDGET_COMPONENT_LIST_FROZEN_EXEMPT = "widget_exempt_list";
    private static final boolean IS_OVERSEAS = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    public static boolean isFeatureSupport = false;
    public static boolean isBlackListFromPem = false;
    public static boolean isQuickFrozenPause = false;
    public static boolean isWhiteListFromPem = false;
    public static boolean mAospFrozenSupport = false;
    private static final HashSet<String> DEFAULT_FROZEN_BLACK_APP_LIST = new HashSet<String>() { // from class: com.android.server.am.frozen.FrozenConfig.1
        {
            add("com.baidu.map.location");
            add("com.tencent.tmgp.p2y9y.xuanlongji.vivo");
            add("com.vivo.sdkplugin");
            add("com.tencent.mm");
            add("com.tencent.mobileqq");
        }
    };
    private static final HashSet<String> CAST_APP_LIST = new HashSet<String>(2) { // from class: com.android.server.am.frozen.FrozenConfig.2
        {
            add(PivotConstant.PKG_QQ_LIVE);
        }
    };
    private static final HashSet<String> DEFAULT_SCREEN_OFF_BLACK_LIST = new HashSet<String>() { // from class: com.android.server.am.frozen.FrozenConfig.3
        {
            add(InputMethodScene.PKG_JOVI_PRO);
            add(InputMethodScene.PKG_JOVI);
            add("com.vivo.ai.ime.pad");
            add("com.android.cts.mockime");
        }
    };
    private static final HashSet<String> IM_APP_LIST = new HashSet<String>() { // from class: com.android.server.am.frozen.FrozenConfig.4
        {
            add("com.tencent.mm");
            add("com.tencent.mobileqq");
        }
    };
    public static final ArrayList<String> sThirdPartyAppBlackList = new ArrayList<String>() { // from class: com.android.server.am.frozen.FrozenConfig.5
        {
            add("com.baidu.carlife.vivo");
            add("com.baidu.carlife");
            add("net.easyconn.carman");
            add("net.easyconn.carman.neutral");
            add("net.easyconn.carman.neutral.vp");
            add("com.cloudy.jun");
            add("com.longrise.mhjy");
            add("com.hiby.music");
            add("com.antutu.benchmark.full");
            add("com.antutu.ABenchMark");
            add("com.android.chrome");
            add("com.vcts.uiautomator");
            add("com.vcts.uiautomator.test");
            add("test.vcts.uiautomator2");
            add("test.vcts.uiautomator2.test");
            add("com.android.tback");
            add("com.dianming.phoneapp");
            add("com.nirenr.talkman");
            add("com.bjbyhd.voiceback");
            add("com.aaa.xzhd.xzreader.voiceback.pad");
            add("com.aaa.xzhd.xzreader.voiceback");
        }
    };
    public static final ArrayList<String> sSystemAppCanFrozen = new ArrayList<String>() { // from class: com.android.server.am.frozen.FrozenConfig.6
        {
            add("com.vivo.browser");
            add("com.bbk.appstore");
            add(QoSConstants.PKG_VIVO_GAME);
            add("com.android.VideoPlayer");
            add("com.vivo.magazine");
            add("com.vivo.space");
            add("com.vivo.email");
            add("com.vivo.vhome");
            add("com.vivo.videoeditor");
            add("com.chaozh.iReader");
        }
    };
    private static ArrayList<String> sSystemAppUnSceneFreezer = new ArrayList<String>() { // from class: com.android.server.am.frozen.FrozenConfig.7
        {
            add("com.bbk.launcher2");
            add("com.android.launcher3");
            add("com.vivo.upslide");
            add("com.android.systemui");
            add("com.android.dialer");
            add("com.google.android.dialer");
            add(QoSConstants.PKG_NAME_GLOBAL_SEARCH);
            add("com.android.settings");
            add("com.vivo.bsptest");
        }
    };
    private static HashSet<String> sCtsList = new HashSet<String>() { // from class: com.android.server.am.frozen.FrozenConfig.8
        {
            add("com.android.preconditions.cts");
            add("com.android.compatibility.common.deviceinfo");
            add("com.android.cts.encryptionapp");
            add("android.incrementalinstall.cts");
            add("android.incrementalinstall.incrementaltestapp");
            add("com.android.cts.deviceowner");
            add("com.android.cts.permissiondeclareappcompat");
            add("android.permission.cts");
            add("android.provider.cts");
            add("android.tradefed.contentprovider");
            add("com.android.cts.deviceandprofileowner");
            add("com.android.cts.encryptionapp");
            add("com.android.tradefed.utils.wifi");
        }
    };
    private static HashSet<String> sGameList = new HashSet<String>() { // from class: com.android.server.am.frozen.FrozenConfig.9
        {
            add(PivotConstant.PKG_KING_HONOR);
            add(GameSdkInfoListener.GAME_PUBG_PKG);
        }
    };
    private static HashSet<String> sCtsBlackList = new HashSet<String>() { // from class: com.android.server.am.frozen.FrozenConfig.10
        {
            add("com.google.android.apps.docs");
            add("com.android.providers.calendar");
            add("com.google.android.calendar");
            add("com.google.android.gm");
            add("com.google.android.apps.maps");
            add("com.google.android.apps.wellbeing");
            add("com.google.android.cellbroadcastreceiver");
            add("com.google.android.keep");
            add("com.google.android.apps.books");
            add("com.google.android.apps.magazines");
            add("com.google.android.play.games");
            add("com.google.android.apps.authenticator2");
            add("com.google.android.apps.adm");
            add("com.google.chromeremotedesktop");
            add("com.google.android.deskclock");
            add("com.google.android.projection.gearhead");
            add(VivoAudioServiceImpl.FOS_PKG_NAME);
            add("com.android.bbkmusic");
            add("com.android.BBKClock");
            add("com.android.BBKCrontab");
            add("com.android.bbksoundrecorder");
            add("com.android.filemanager");
            add("com.android.mms.service");
            add("com.android.providers.telephony");
            add("com.android.notes");
            add("com.android.permissioncontroller");
            add("com.android.intentresolver");
            add(QoSConstants.PKG_CALLER_UI);
        }
    };
    public static final HashSet<String> mBlackListFromPem = new HashSet<>(DEFAULT_FROZEN_BLACK_APP_LIST);
    public static final HashSet<String> mBlackListFromPemSource = new HashSet<>();
    public static final HashSet<String> mWhiteListFromPem = new HashSet<>();
    public static final HashMap<String, double[]> mUnfreezePeriodMap = new HashMap<>();
    public static final HashSet<String> mAppWidgetListFromLauncher = new HashSet<>();
    public static final HashMap<String, int[]> sDownloadThresholdAppList = new HashMap<>();
    public static final HashMap<String, HashSet<String>> mConfigList = new HashMap<>();
    private static final HashMap<String, HashSet<String>> mPackageToCloseSocketList = new HashMap<>();
    private static final HashMap<String, HashSet<String>> mPackageToPushProcesses = new HashMap<>();
    private static double[] DEFAULT_UNFREEZE_PERIODS_IN_MINUTES = null;
    public static boolean isUnFreezePerSupport = false;
    public static boolean isUnFreezePerPlugSupport = false;
    public static boolean isMuteCheckSupport = false;
    private boolean mBLEModernUpdateEnabled = false;
    private final HashMap<String, HashSet<String>> mUnfrozenBroadcastList = new HashMap<>();
    private final HashSet<String> mUnfrozenActionPrefix = new HashSet<>();
    private final HashSet<String> mAospFrozenExemptList = new HashSet<>();
    private final HashSet<String> mWidgetComponentFrozenExemptList = new HashSet<>();
    private final HashSet<String> mVgcFrozenExemptList = new HashSet<>();
    private final List<FrozenConfigListener> mListeners = new ArrayList(1);
    private WorkingStateManager mWms = WorkingStateManager.getInstance();

    public interface FrozenConfigListener {
        void onConfigChanged(String str);
    }

    public static boolean isInSystemAppCanFreeze(String pkgName) {
        boolean zContains;
        if (!SystemState.mFreezeSystemSupport) {
            return false;
        }
        synchronized (sSystemAppCanFrozen) {
            zContains = sSystemAppCanFrozen.contains(pkgName);
        }
        return zContains;
    }

    public static FrozenConfig getInstance() {
        return Instance.INSTANCE;
    }

    public void registerConfigChangedListener(FrozenConfigListener listener) {
        synchronized (this.mListeners) {
            if (!this.mListeners.contains(listener)) {
                this.mListeners.add(listener);
            }
        }
    }

    private static class Instance {
        private static final FrozenConfig INSTANCE = new FrozenConfig();

        private Instance() {
        }
    }

    public void setQuickFrozenEnable(boolean frozenEnable, long threshold) {
        VSlog.d(TAG, "setQuickFrozenEnable: frozenEnable " + frozenEnable + " threshold " + threshold);
        if (isFeatureSupport != frozenEnable) {
            FrozenQuicker.getInstance().setQuickFrozenEnable(frozenEnable);
            isFeatureSupport = frozenEnable;
        }
        FrozenQuicker.getInstance().setNetflowThreshold(threshold);
    }

    public void setBLEModernUpdateEnabled(boolean enabled) {
        this.mBLEModernUpdateEnabled = enabled;
    }

    public boolean isBLEModernUpdateEnabled() {
        return this.mBLEModernUpdateEnabled;
    }

    public boolean setFrozenPkgBlacklist(List<String> pkgNames, int len) {
        synchronized (mBlackListFromPem) {
            mBlackListFromPem.clear();
            mWhiteListFromPem.clear();
            mBlackListFromPemSource.clear();
            mBlackListFromPemSource.addAll(pkgNames);
            mBlackListFromPem.addAll(pkgNames);
            mBlackListFromPem.addAll(DEFAULT_FROZEN_BLACK_APP_LIST);
            if (SystemState.getInstance().getInputMethod() != null) {
                mBlackListFromPem.add(SystemState.getInstance().getInputMethod());
            }
            mBlackListFromPem.addAll(SystemState.getInstance().getWallPapers());
            FrozenQuicker.getInstance().blackListOrWhiteListChange(true);
            isBlackListFromPem = true;
            isWhiteListFromPem = false;
        }
        return true;
    }

    public boolean setFrozenPkgWhitelist(List<String> pkgNames, int len) {
        if (!IS_OVERSEAS) {
            VSlog.d(TAG, "is not oversea, not allow white list");
            return false;
        }
        synchronized (mWhiteListFromPem) {
            mWhiteListFromPem.clear();
            mBlackListFromPem.clear();
            mBlackListFromPemSource.clear();
            mWhiteListFromPem.addAll(pkgNames);
            VSlog.d(TAG, "get frozen white pkglist size" + mWhiteListFromPem.size());
            FrozenQuicker.getInstance().blackListOrWhiteListChange(false);
            isWhiteListFromPem = true;
            isBlackListFromPem = false;
        }
        return true;
    }

    public boolean isPemAllowFrozen(String pkgName) {
        if (!isWhiteListFromPem && !isBlackListFromPem) {
            return false;
        }
        if (isBlackListFromPem) {
            synchronized (mBlackListFromPem) {
                return !mBlackListFromPem.contains(pkgName);
            }
        }
        if (!isWhiteListFromPem) {
            return false;
        }
        synchronized (mWhiteListFromPem) {
            return mWhiteListFromPem.contains(pkgName);
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:30:0x005f  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean setPackageList(java.lang.String r7, android.os.Bundle r8) {
        /*
            Method dump skipped, instructions count: 330
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.frozen.FrozenConfig.setPackageList(java.lang.String, android.os.Bundle):boolean");
    }

    static /* synthetic */ HashSet lambda$setPackageList$0(ArrayList list, String k) {
        return new HashSet(list.size());
    }

    public void setFrozenFeature(String feature, String value) {
        char c;
        switch (feature.hashCode()) {
            case -2138997639:
                if (feature.equals(BINDER_FULL_THAW_OPT_SUPPORT)) {
                    c = 0;
                    break;
                }
            default:
                c = 65535;
                break;
        }
        switch (c) {
            case 0:
                try {
                    String[] params = value.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    if (params.length != 3) {
                        VSlog.e(TAG, "setFrozenFeature binder_full_thaw_opt failed, value = " + value);
                    } else {
                        FreezeStateSupervisor.getInstance().setAsyncBinderFreeBufThreshold(params[0]);
                        FreezeStateSupervisor.getInstance().setEnableLargeAsyncBinderCheck(params[1]);
                        FreezeStateSupervisor.getInstance().setLargeAsyncBinderCheckMultiple(params[2]);
                    }
                    break;
                } catch (Exception e) {
                    VSlog.e(TAG, "exception in setFrozenFeature binder_full_thaw_opt, value = " + value);
                    return;
                }
        }
    }

    public boolean isInConfigList(String type, String pkgName) {
        synchronized (mConfigList) {
            if (mConfigList.get(type) == null) {
                return false;
            }
            return mConfigList.get(type).contains(pkgName);
        }
    }

    public HashSet<String> getConfigListWithType(String type) {
        HashSet<String> hashSet;
        synchronized (mConfigList) {
            hashSet = mConfigList.get(type);
        }
        return hashSet;
    }

    private boolean setUnfreezePeriodList(Bundle data) {
        ArrayList<String> list;
        double[] periods;
        if (data == null || (list = data.getStringArrayList("list")) == null) {
            return false;
        }
        synchronized (mUnfreezePeriodMap) {
            mUnfreezePeriodMap.clear();
            Iterator<String> it = list.iterator();
            while (it.hasNext()) {
                String pkgName = it.next();
                if (!TextUtils.isEmpty(pkgName) && (periods = data.getDoubleArray(pkgName)) != null && periods.length != 0) {
                    mUnfreezePeriodMap.put(pkgName, periods);
                }
            }
        }
        DEFAULT_UNFREEZE_PERIODS_IN_MINUTES = data.getDoubleArray("unfreezeDefaultPeriods");
        FrozenQuicker.getInstance().updateUnfreezePeriodListLocked();
        return true;
    }

    public boolean inUnfreezePeriodList(String pkgName) {
        boolean zContainsKey;
        synchronized (mUnfreezePeriodMap) {
            zContainsKey = mUnfreezePeriodMap.containsKey(pkgName);
        }
        return zContainsKey;
    }

    public double[] getUnfreezePeriod(String pkgName) {
        double[] dArr;
        synchronized (mUnfreezePeriodMap) {
            dArr = mUnfreezePeriodMap.get(pkgName);
        }
        return dArr;
    }

    public double[] getDefaultUnfreezePeriod() {
        return DEFAULT_UNFREEZE_PERIODS_IN_MINUTES;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:11:0x0041  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void notifyUnFreezePerSupport(java.lang.String r3, boolean r4) {
        /*
            r2 = this;
            java.lang.StringBuilder r0 = new java.lang.StringBuilder
            r0.<init>()
            java.lang.String r1 = "notifyUnFreezePerPause: support "
            java.lang.StringBuilder r0 = r0.append(r1)
            java.lang.StringBuilder r0 = r0.append(r4)
            java.lang.String r1 = " type = "
            java.lang.StringBuilder r0 = r0.append(r1)
            java.lang.StringBuilder r0 = r0.append(r3)
            java.lang.String r0 = r0.toString()
            java.lang.String r1 = "FrozenConfig"
            vivo.util.VSlog.d(r1, r0)
            int r0 = r3.hashCode()
            switch(r0) {
                case 228620694: goto L36;
                case 1260628477: goto L2b;
                default: goto L2a;
            }
        L2a:
            goto L41
        L2b:
            java.lang.String r0 = "unfreeze_period_plug"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L2a
            r0 = 1
            goto L42
        L36:
            java.lang.String r0 = "unfreeze_period_normal"
            boolean r0 = r3.equals(r0)
            if (r0 == 0) goto L2a
            r0 = 0
            goto L42
        L41:
            r0 = -1
        L42:
            switch(r0) {
                case 0: goto L49;
                case 1: goto L46;
                default: goto L45;
            }
        L45:
            goto L4c
        L46:
            com.android.server.am.frozen.FrozenConfig.isUnFreezePerPlugSupport = r4
            goto L4c
        L49:
            com.android.server.am.frozen.FrozenConfig.isUnFreezePerSupport = r4
        L4c:
            boolean r0 = com.android.server.am.frozen.FrozenConfig.isUnFreezePerSupport
            if (r0 != 0) goto L5e
            com.android.server.am.frozen.state.SystemState r0 = com.android.server.am.frozen.state.SystemState.getInstance()
            boolean r0 = r0.isPlugged()
            if (r0 == 0) goto L69
            boolean r0 = com.android.server.am.frozen.FrozenConfig.isUnFreezePerPlugSupport
            if (r0 == 0) goto L69
        L5e:
            boolean r0 = com.android.server.am.frozen.state.SystemState.IS_OVERSEAS
            if (r0 != 0) goto L69
            com.android.server.am.frozen.policy.FrozenQuicker r0 = com.android.server.am.frozen.policy.FrozenQuicker.getInstance()
            r0.unFreezePeriodFail()
        L69:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.frozen.FrozenConfig.notifyUnFreezePerSupport(java.lang.String, boolean):void");
    }

    private boolean setDownloadThresholdAppList(Bundle data) {
        ArrayList<String> list;
        if (data == null || (list = data.getStringArrayList("list")) == null) {
            return false;
        }
        synchronized (sDownloadThresholdAppList) {
            sDownloadThresholdAppList.clear();
            Iterator<String> it = list.iterator();
            while (it.hasNext()) {
                String appName = it.next();
                if (appName != null && data.getIntArray(appName) != null) {
                    sDownloadThresholdAppList.put(appName, data.getIntArray(appName));
                }
            }
        }
        return true;
    }

    public int[] getDownloadThresholdParam(String pkgName) {
        int[] iArr;
        synchronized (sDownloadThresholdAppList) {
            iArr = sDownloadThresholdAppList.get(pkgName);
        }
        return iArr;
    }

    public boolean setUnfrozenInitiativeBroadcastList(Bundle data) {
        ArrayList<String> pkgList;
        String[] targets;
        int i = 0;
        if (data == null || (pkgList = data.getStringArrayList("list")) == null) {
            return false;
        }
        synchronized (this.mUnfrozenBroadcastList) {
            this.mUnfrozenBroadcastList.clear();
            this.mUnfrozenActionPrefix.clear();
            Iterator<String> it = pkgList.iterator();
            while (it.hasNext()) {
                String pkgName = it.next();
                if (!TextUtils.isEmpty(pkgName)) {
                    String value = data.getString(pkgName);
                    if (!TextUtils.isEmpty(value)) {
                        String[] groups = value.split(";");
                        if (groups == null) {
                            i = 0;
                        } else if (groups.length != 0) {
                            int length = groups.length;
                            for (int i2 = i; i2 < length; i2++) {
                                String group = groups[i2];
                                if (!TextUtils.isEmpty(group) && (targets = group.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)) != null && targets.length >= 2) {
                                    String action = targets[1];
                                    if (!TextUtils.isEmpty(action)) {
                                        if (PKG_ALL.equals(pkgName) && action.startsWith(ACTION_PREFIX) && action.length() > ACTION_PREFIX.length()) {
                                            this.mUnfrozenActionPrefix.add(action.substring(ACTION_PREFIX.length()));
                                        } else {
                                            HashSet<String> actionSet = this.mUnfrozenBroadcastList.get(pkgName);
                                            if (actionSet == null) {
                                                actionSet = new HashSet<>();
                                                this.mUnfrozenBroadcastList.put(pkgName, actionSet);
                                            }
                                            actionSet.add(action);
                                        }
                                    }
                                }
                            }
                            i = 0;
                        }
                    }
                }
            }
        }
        return true;
    }

    public boolean isInUnfrozenInitiativeBroadcastList(String callerPackage, String targetPackage, String action, ProcessRecord targetApp) {
        boolean unfreeze = false;
        synchronized (this.mUnfrozenBroadcastList) {
            Collection<? extends String> actionsPackage = (HashSet) this.mUnfrozenBroadcastList.get(targetPackage);
            Collection<? extends String> actionsGeneral = (HashSet) this.mUnfrozenBroadcastList.get(PKG_ALL);
            HashSet<String> mTempActions = new HashSet<>();
            mTempActions.clear();
            if (actionsPackage != null) {
                mTempActions.addAll(actionsPackage);
            }
            if (actionsGeneral != null) {
                mTempActions.addAll(actionsGeneral);
            }
            if (!mTempActions.isEmpty()) {
                unfreeze = mTempActions.contains(action);
            }
            if (targetApp.isSystemApp && !unfreeze && !this.mUnfrozenActionPrefix.isEmpty()) {
                Iterator<String> it = this.mUnfrozenActionPrefix.iterator();
                while (true) {
                    if (!it.hasNext()) {
                        break;
                    }
                    String actionPrefix = it.next();
                    if (action.startsWith(actionPrefix)) {
                        unfreeze = true;
                        break;
                    }
                }
            }
        }
        return unfreeze;
    }

    public void reportWallPaperService(String wallpaper, boolean add) {
        if (wallpaper == null) {
            return;
        }
        boolean changed = false;
        synchronized (mBlackListFromPem) {
            if (add) {
                changed = false | mBlackListFromPem.add(wallpaper);
            } else if (!mBlackListFromPemSource.contains(wallpaper)) {
                changed = false | mBlackListFromPem.remove(wallpaper);
            }
        }
        if (changed) {
            FrozenQuicker.getInstance().blackListOrWhiteListChange(true);
        }
    }

    public void updateInputMethod(String previousIME, String inputMethod) {
        if (inputMethod == null) {
            return;
        }
        synchronized (mBlackListFromPem) {
            if (mBlackListFromPem.contains(inputMethod)) {
                return;
            }
            if (!mBlackListFromPemSource.contains(previousIME)) {
                mBlackListFromPem.remove(previousIME);
            }
            mBlackListFromPem.add(inputMethod);
            FrozenQuicker.getInstance().blackListOrWhiteListChange(true);
        }
    }

    public boolean isInBlackListFromPemSource(String pkgName) {
        boolean zContains;
        synchronized (mBlackListFromPem) {
            zContains = mBlackListFromPemSource.contains(pkgName);
        }
        return zContains;
    }

    public boolean isInBlackList(String packageName) {
        boolean zContains;
        synchronized (mBlackListFromPem) {
            zContains = mBlackListFromPem.contains(packageName);
        }
        return zContains;
    }

    public HashSet<String> getDefaultBackList() {
        HashSet<String> list = new HashSet<>();
        list.addAll(DEFAULT_FROZEN_BLACK_APP_LIST);
        return list;
    }

    public boolean isCasting(FrozenAppRecord appRecord) {
        return CAST_APP_LIST.contains(appRecord.pkgName) && appRecord.castStatus && FrozenQuicker.getInstance().isPerceptible(appRecord);
    }

    public boolean inScreenOffDefaultBlackList(String pkgName) {
        boolean zContains;
        synchronized (DEFAULT_SCREEN_OFF_BLACK_LIST) {
            zContains = DEFAULT_SCREEN_OFF_BLACK_LIST.contains(pkgName);
        }
        return zContains;
    }

    public boolean isImApp(String pkgName) {
        return IM_APP_LIST.contains(pkgName);
    }

    private boolean updateImFrozenCloseSocketList(Bundle data) {
        ArrayList<String> pkgList;
        String[] groups;
        if (data == null || (pkgList = data.getStringArrayList("list")) == null) {
            return false;
        }
        synchronized (mPackageToCloseSocketList) {
            mPackageToCloseSocketList.clear();
            Iterator<String> it = pkgList.iterator();
            while (it.hasNext()) {
                String pkgName = it.next();
                if (!TextUtils.isEmpty(pkgName)) {
                    String value = data.getString(pkgName);
                    VSlog.d(TAG, "close socket pkgName:" + pkgName + ", value:" + value);
                    if (!TextUtils.isEmpty(value) && (groups = value.split(";")) != null && groups.length != 0) {
                        for (String group : groups) {
                            if (!TextUtils.isEmpty(group)) {
                                HashSet<String> processSet = mPackageToCloseSocketList.get(pkgName);
                                if (processSet == null) {
                                    processSet = new HashSet<>();
                                    mPackageToCloseSocketList.put(pkgName, processSet);
                                }
                                processSet.add(group);
                            }
                        }
                    }
                }
            }
        }
        return true;
    }

    public HashSet<String> getPackageToCloseSocketList(String pkgName) {
        HashSet<String> hashSet;
        synchronized (mPackageToCloseSocketList) {
            hashSet = mPackageToCloseSocketList.get(pkgName);
        }
        return hashSet;
    }

    private boolean updateImFrozenPushList(Bundle data) {
        ArrayList<String> pkgList;
        String[] groups;
        if (data == null || (pkgList = data.getStringArrayList("list")) == null) {
            return false;
        }
        synchronized (mPackageToPushProcesses) {
            mPackageToPushProcesses.clear();
            Iterator<String> it = pkgList.iterator();
            while (it.hasNext()) {
                String pkgName = it.next();
                if (!TextUtils.isEmpty(pkgName)) {
                    String value = data.getString(pkgName);
                    VSlog.d(TAG, "push pkgName:" + pkgName + ", value:" + value);
                    if (!TextUtils.isEmpty(value) && (groups = value.split(";")) != null && groups.length != 0) {
                        for (String group : groups) {
                            if (!TextUtils.isEmpty(group)) {
                                HashSet<String> processSet = mPackageToPushProcesses.get(pkgName);
                                if (processSet == null) {
                                    processSet = new HashSet<>();
                                    mPackageToPushProcesses.put(pkgName, processSet);
                                }
                                processSet.add(group);
                            }
                        }
                    }
                }
            }
        }
        FrozenImApp.getInstance().updateImFrozenPushList(pkgList);
        return true;
    }

    public HashSet<String> getPackageToPushProcesses(String pkgName) {
        HashSet<String> hashSet;
        synchronized (mPackageToPushProcesses) {
            hashSet = mPackageToPushProcesses.get(pkgName);
        }
        return hashSet;
    }

    public static boolean sceneFreezerSupport() {
        return SystemState.mSceneFreezerSupport;
    }

    public static boolean freezeSystemSupport() {
        return SystemState.mFreezeSystemSupport;
    }

    public static boolean isInThirdPartyAppBlackList(String pkgName) {
        boolean zContains;
        synchronized (sThirdPartyAppBlackList) {
            zContains = sThirdPartyAppBlackList.contains(pkgName);
        }
        return zContains;
    }

    public static ArrayList<String> getFreezeSystemAppList() {
        ArrayList<String> tempList;
        synchronized (sSystemAppCanFrozen) {
            tempList = new ArrayList<>(sSystemAppCanFrozen);
        }
        return tempList;
    }

    public static boolean isInSystemAppUnSceneFreezer(String pkgName) {
        boolean zContains;
        synchronized (sSystemAppUnSceneFreezer) {
            zContains = sSystemAppUnSceneFreezer.contains(pkgName);
        }
        return zContains;
    }

    public boolean isCtsPackage(String pkgName) {
        boolean isCtsPkgName;
        synchronized (sCtsBlackList) {
            if (sCtsBlackList.contains(pkgName)) {
                VSlog.d(TAG, "isCtsBlackPackage pkgName:" + pkgName);
                return false;
            }
            synchronized (sCtsList) {
                isCtsPkgName = sCtsList.contains(pkgName);
                if (!isCtsPkgName && (isCtsPkgName = FreezeStateHelperImpl.getInstance().isCtsPackage(pkgName))) {
                    sCtsList.add(pkgName);
                }
            }
            if (isCtsPkgName) {
                VSlog.d(TAG, "isCtsPackage pkgName:" + pkgName);
            }
            return isCtsPkgName;
        }
    }

    public void addThirdPartyAppBlackList(String pkgName) {
        synchronized (sThirdPartyAppBlackList) {
            if (!sThirdPartyAppBlackList.contains(pkgName)) {
                VSlog.d(TAG, "addThirdPartyAppBlackList pkgName:" + pkgName);
                sThirdPartyAppBlackList.add(pkgName);
            }
        }
    }

    public void setMuteCheckSupport(boolean support) {
        VSlog.d(TAG, "setMuteCheckSupport :" + support);
        isMuteCheckSupport = support;
    }

    public boolean isGamePackage(String pkgName) {
        boolean zContains;
        synchronized (sGameList) {
            zContains = sGameList.contains(pkgName);
        }
        return zContains;
    }

    public void addGamePackage(String pkgName) {
        synchronized (sGameList) {
            sGameList.add(pkgName);
        }
    }

    private boolean updateAospFrozenExemptList(Bundle data) {
        ArrayList<String> list;
        if (data == null || (list = data.getStringArrayList("list")) == null) {
            return false;
        }
        synchronized (this.mAospFrozenExemptList) {
            this.mAospFrozenExemptList.clear();
            this.mAospFrozenExemptList.addAll(list);
        }
        return true;
    }

    public HashSet<String> getAospFrozenExemptList() {
        HashSet<String> hashSet;
        synchronized (this.mAospFrozenExemptList) {
            hashSet = this.mAospFrozenExemptList;
        }
        return hashSet;
    }

    public boolean isPackageInAospFrozenExemptList(String packageName) {
        boolean zContains;
        synchronized (this.mAospFrozenExemptList) {
            zContains = this.mAospFrozenExemptList.contains(packageName);
        }
        return zContains;
    }

    public boolean isAppInAospFrozenExemptList(ProcessRecord app) {
        if (app == null || app.getPackageList() == null) {
            return false;
        }
        String[] packageNames = app.getPackageList();
        synchronized (this.mAospFrozenExemptList) {
            for (String str : packageNames) {
                if (this.mAospFrozenExemptList.contains(str)) {
                    return true;
                }
            }
            return false;
        }
    }

    private boolean updateWidgetComponetFrozenExemptList(Bundle data) {
        ArrayList<String> list;
        if (data == null || (list = data.getStringArrayList("list")) == null) {
            return false;
        }
        synchronized (this.mWidgetComponentFrozenExemptList) {
            this.mWidgetComponentFrozenExemptList.clear();
            this.mWidgetComponentFrozenExemptList.addAll(list);
        }
        return true;
    }

    public boolean isInWidgetComponetFrozenExemptList(ComponentName name) {
        synchronized (this.mWidgetComponentFrozenExemptList) {
            if (name != null) {
                if (this.mWidgetComponentFrozenExemptList.contains(name.getClassName())) {
                    return true;
                }
            }
            return false;
        }
    }

    public void setVgcFrozenExemptList(List<String> lists) {
        synchronized (this.mVgcFrozenExemptList) {
            this.mVgcFrozenExemptList.clear();
            if (lists != null && lists.size() != 0) {
                this.mVgcFrozenExemptList.addAll(lists);
            }
        }
    }

    public boolean isAppInVgcFrozenExemptList(ProcessRecord app) {
        if (app == null || app.getPackageList() == null) {
            return false;
        }
        String[] packageNames = app.getPackageList();
        synchronized (this.mVgcFrozenExemptList) {
            for (String str : packageNames) {
                if (this.mVgcFrozenExemptList.contains(str)) {
                    return true;
                }
            }
            return false;
        }
    }

    public boolean isAppInVgcFrozenExemptList(String pkgName) {
        synchronized (this.mVgcFrozenExemptList) {
            return this.mVgcFrozenExemptList.contains(pkgName);
        }
    }

    public void setAospFrozenSupport(boolean aospFrozenSupport) {
        mAospFrozenSupport = aospFrozenSupport;
    }

    public boolean getAospFrozenSupport() {
        return mAospFrozenSupport;
    }

    public void dumpList(PrintWriter pw) {
        synchronized (this.mUnfrozenBroadcastList) {
            pw.println("------Unfrozen Broadcast List:");
            for (String pkgName : this.mUnfrozenBroadcastList.keySet()) {
                HashSet<String> actionSet = this.mUnfrozenBroadcastList.get(pkgName);
                pw.println(PKG_ALL.equals(pkgName) ? "[All Packages]" : FrozenQuicker.getInstance().getDisplayAppName(pkgName));
                Iterator<String> it = actionSet.iterator();
                while (it.hasNext()) {
                    String action = it.next();
                    pw.println("    " + action);
                }
            }
            if (!this.mUnfrozenActionPrefix.isEmpty()) {
                pw.println("Action Prefix:");
                Iterator<String> it2 = this.mUnfrozenActionPrefix.iterator();
                while (it2.hasNext()) {
                    String actionPrefix = it2.next();
                    pw.println("    " + actionPrefix);
                }
            }
            pw.println("------------------------");
            pw.println("------sceneFreezer thirdPartyAppBlack List:");
            if (!sThirdPartyAppBlackList.isEmpty()) {
                Iterator<String> it3 = sThirdPartyAppBlackList.iterator();
                while (it3.hasNext()) {
                    String pkgName2 = it3.next();
                    pw.println("    " + pkgName2);
                }
            }
            pw.println("------------------------");
            pw.println("------customized machine blacklist List:");
            if (!mConfigList.isEmpty() && mConfigList.get(PACKAGE_LIST_TYPE_REQUEST_DPMS_PERSISTENT) != null) {
                Iterator<String> it4 = mConfigList.get(PACKAGE_LIST_TYPE_REQUEST_DPMS_PERSISTENT).iterator();
                while (it4.hasNext()) {
                    String pkgName3 = it4.next();
                    pw.println("    " + pkgName3);
                }
            }
            pw.println("------------------------");
            pw.println("------aosp frozen support : " + mAospFrozenSupport);
            pw.println("------------------------");
            pw.println("------aosp frozen exempt List:");
            if (!this.mAospFrozenExemptList.isEmpty()) {
                Iterator<String> it5 = this.mAospFrozenExemptList.iterator();
                while (it5.hasNext()) {
                    String pkgName4 = it5.next();
                    pw.println("    " + pkgName4);
                }
            }
            pw.println("------------------------");
            pw.println("------widget component frozen exempt List:");
            if (!this.mWidgetComponentFrozenExemptList.isEmpty()) {
                Iterator<String> it6 = this.mWidgetComponentFrozenExemptList.iterator();
                while (it6.hasNext()) {
                    String widgetName = it6.next();
                    pw.println("    " + widgetName);
                }
            }
            pw.println("------------------------");
            pw.println("------vgc frozen exempt List:");
            if (!this.mVgcFrozenExemptList.isEmpty()) {
                Iterator<String> it7 = this.mVgcFrozenExemptList.iterator();
                while (it7.hasNext()) {
                    String pkgName5 = it7.next();
                    pw.println("    " + pkgName5);
                }
            }
            pw.println("------------------------");
        }
    }
}
