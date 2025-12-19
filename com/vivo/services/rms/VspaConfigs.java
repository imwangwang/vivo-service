package com.vivo.services.rms;

import android.app.IApplicationThread;
import android.content.pm.ApplicationInfo;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.SparseArray;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.vivo.services.proxcali.GameSdkInfoListener;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.services.vivo4dgamevibrator.Vivo4DGameVibratorService;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.function.Consumer;

/* loaded from: classes.dex */
public class VspaConfigs {
    private static final int BINDER_CODE_SET_CONFIGS = 20231211;
    private static final String KEY_BROADCAST_ACTION_FILTER = "key_broadcast_action_filter";
    private static final String KEY_DISABLE_DO_FRAME_FRONT = "key_disable_do_frame_front";
    private static final String KEY_DISABLE_GAME_OPT = "key_disable_game_opt";
    private static final String KEY_DISABLE_OVERSCROLL_OPT = "key_disable_overscroll_opt";
    private static final String KEY_DISABLE_PRERENDER_OPT = "key_disable_prerender_opt";
    private static final String KEY_DISABLE_SCROLL_OPT = "key_disable_scroll_opt";
    public static final String KEY_DISABLE_TOUCH_OPT = "key_disable_touch_opt";
    private static final String KEY_ENABLE_HWUI_SCROLL_OPT = "key_enable_hwui_scroll_opt";
    private static final String KEY_ENABLE_SCROLL_OPT = "key_enable_scroll_opt";
    private static final String KEY_FLOAT_WINDOW = "key_float_window";
    public static final String KEY_FRAME_RATE_AWARENESS = "key_frame_rate_awareness";
    private static final String KEY_GAME_SDK_SERVER = "key_game_sdk_server";
    public static final String KEY_GRAB_TICKETS = "key_grab_tickets";
    private static final String KEY_HWUI_IGNORE_VIEW = "key_hwui_ignore_view";
    private static final String KEY_MODEL_SWAP_FOR_GAME = "key_model_swap_for_game";
    private static final String KEY_MOTION_TRACKING_MODE = "key_tracking_mode";
    private static final String KEY_SKIP_UI_FRAME_BY_ACTIVITY = "key_skip_ui_frame_by_activity";
    private static final String KEY_TEXT_VIEW_FILTER = "key_textview_filter";
    private static final String KEY_TOUCH_SCROLL_VIEW = "key_touch_scroll_view";
    private static final String KEY_VERSION = "key_version";
    private static final String KEY_VGT_MTR = "key_vgt_mtr";
    private static final String KEY_VIEW_HARDWARE_ACC_BY_ACTIVITY = "key_view_hardware_acc_by_activity";
    private static final String KEY_VIEW_HARDWARE_ACC_BY_VIEW = "key_view_hardware_acc_by_view";
    private static final String KEY_VIVO_FRAMERATE_ENABLE = "key_vivo_framerate_enable";
    public static final String KEY_VULKAN_MANAGER_SETTING_LIST = "key_vulkan_manager_settings_list";
    private static final String KEY_WINDOW_HARDWARE_ACC = "key_window_hardware_acc";
    private static final ArrayList<String> DISABLE_DO_FRAME_FRONT_LIST = new ArrayList<>();
    private static final ArrayList<String> GAME_SDK_SERVER_LIST = new ArrayList<>();
    private static final ArrayList<String> ENABLE_SCROLL_OPT_LIST = new ArrayList<>();
    private static final ArrayList<String> ENABLE_HWUI_SCROLL_OPT_LIST = new ArrayList<>();
    private static final ArrayList<String> DISABLE_OVERSCROLL_OPT_LIST = new ArrayList<>();
    private static final ArrayList<String> DISABLE_SCROLL_OPT_LIST = new ArrayList<>();
    private static final ArrayList<String> DISABLE_PRERENDER_OPT_LIST = new ArrayList<>();
    private static final ArrayMap<String, ArrayList<String>> WINDOW_HARDWARE_ACC_LIST = new ArrayMap<>();
    private static final ArrayMap<String, ArrayList<String>> VIEW_HARDWARE_ACC_BY_ACTIVITY_LIST = new ArrayMap<>();
    private static final ArrayMap<String, ArrayList<String>> VIEW_HARDWARE_ACC_BY_VIEW_LIST = new ArrayMap<>();
    private static final ArrayMap<String, ArrayList<String>> SKIP_UI_FRAME_LIST = new ArrayMap<>();
    private static final ArrayMap<String, ArrayList<String>> TEXT_VIEW_FILTER_LIST = new ArrayMap<>();
    private static final ArrayMap<String, ArrayList<String>> VGT_MTR_LIST = new ArrayMap<>();
    private static final Bundle FRAME_RATE_AWARENESS_LIST = new Bundle();
    private static final ArrayList<String> DISABLE_TOUCH_OPT_LIST = new ArrayList<>();
    private static final ArrayList<String> DISABLE_GAME_OPT_LIST = new ArrayList<>();
    private static final ArrayList<String> MODEL_SWAP_GAME_LIST = new ArrayList<>();
    private static final ArrayList<String> WINDOW_SHOW_LIST = new ArrayList<>();
    private static final ArrayList<String> ENABLE_VIVO_FRAMERATE_LIST = new ArrayList<>();
    private static final ArrayList<String> GRAB_TICKETS_LIST = new ArrayList<>();
    private static final ArrayMap<String, Bundle> MOTION_TRACKING_MODE_LIST = new ArrayMap<>();
    private static final ArrayMap<String, Bundle> HWUI_IGNORE_VIEW_LIST = new ArrayMap<>();
    private static final ArrayMap<String, Bundle> TOUCH_SCROLL_VIEW_LIST = new ArrayMap<>();
    private static final ArrayMap<String, Bundle> VUKAN_GL_APP_LIST = new ArrayMap<>();
    private static final ArrayMap<String, ArrayList<String>> BROADCAST_ACTION_FILTER_LIST = new ArrayMap<>();
    private static boolean FEATURE_ENABLED = SystemProperties.getBoolean("persist.sys.disable_vspa_configs", true);
    private static Object LOCK = new Object();
    private static int sVersion = -1;

    static {
        DISABLE_DO_FRAME_FRONT_LIST.add(VivoPermissionUtils.OS_PKG);
        DISABLE_DO_FRAME_FRONT_LIST.add("com.carrot.carrotfantasy");
        DISABLE_DO_FRAME_FRONT_LIST.add("com.ea.simcitymobile");
        DISABLE_DO_FRAME_FRONT_LIST.add("com.chinsoft.ChineseLunarCalendarLite");
        GAME_SDK_SERVER_LIST.add(PivotConstant.PKG_KING_HONOR);
        GAME_SDK_SERVER_LIST.add(Vivo4DGameVibratorService.EXCLUDE_AWI_SUPPORT_QQ_SPEED_PKG);
        ENABLE_SCROLL_OPT_LIST.add("com.ss.android.article.news");
        ENABLE_HWUI_SCROLL_OPT_LIST.add(PivotConstant.PKG_WEIBO);
        DISABLE_SCROLL_OPT_LIST.add("com.suning.mobile.ebuy");
        DISABLE_PRERENDER_OPT_LIST.add("com.bbk.launcher");
        DISABLE_PRERENDER_OPT_LIST.add("com.bbk.launcher2");
        DISABLE_PRERENDER_OPT_LIST.add("com.android.launcher3");
        DISABLE_PRERENDER_OPT_LIST.add("com.android.systemui");
        GRAB_TICKETS_LIST.add(QoSConstants.PKG_DAMAI);
        GRAB_TICKETS_LIST.add(QoSConstants.PKG_SANKUAI_MOVIE);
        ArrayList<String> list = new ArrayList<>();
        list.clear();
        list.add("com.taobao.taobao/*");
        list.add("com.xueqiu.android/*");
        list.add("com.tencent.mm/*");
        list.add("com.youdao.dict/VerticalActivity");
        list.add("com.jingdong.app.mall/ChatImagePreviewActivity");
        initMapLocked(WINDOW_HARDWARE_ACC_LIST, list);
        list.clear();
        list.add("com.tencent.mm/SnsBrowseUI");
        list.add("com.tencent.mm/ImagePreviewUI");
        list.add("com.tencent.mm/SnsUploadBrowseUI");
        list.add("com.tencent.mobileqq/cooperation.qzone.QzoneFeedsPluginProxyActivity");
        initMapLocked(VIEW_HARDWARE_ACC_BY_ACTIVITY_LIST, list);
        DISABLE_TOUCH_OPT_LIST.add("com.miHoYo.Nap");
        DISABLE_TOUCH_OPT_LIST.add("com.miHoYo.hkrpg");
        DISABLE_TOUCH_OPT_LIST.add("com.miHoYo.hkrpg.bilibili");
        DISABLE_TOUCH_OPT_LIST.add("com.miHoYo.hkrpgcb");
        DISABLE_TOUCH_OPT_LIST.add("com.HoYoverse.hkrpgoversea");
        DISABLE_TOUCH_OPT_LIST.add(PivotConstant.PKG_KING_HONOR);
        DISABLE_TOUCH_OPT_LIST.add("com.netease.l22");
        DISABLE_TOUCH_OPT_LIST.add("com.netease.l22.vivo");
        DISABLE_TOUCH_OPT_LIST.add("com.netease.l22.bytedance.gamecenter");
        DISABLE_TOUCH_OPT_LIST.add("com.netease.party.vivo");
        DISABLE_TOUCH_OPT_LIST.add("com.netease.party");
        DISABLE_TOUCH_OPT_LIST.add("com.miHoYo.Yuanshen");
        DISABLE_TOUCH_OPT_LIST.add("com.miHoYo.ys");
        DISABLE_TOUCH_OPT_LIST.add("com.miHoYo.GenshinImpact");
        DISABLE_TOUCH_OPT_LIST.add("com.miHoYo.ys.mi");
        DISABLE_TOUCH_OPT_LIST.add("com.miHoYo.yuanshencb");
        DISABLE_TOUCH_OPT_LIST.add("com.miHoYo.enterprise.HK4E");
        DISABLE_TOUCH_OPT_LIST.add("com.kurogame.mingchao");
        DISABLE_TOUCH_OPT_LIST.add(GameSdkInfoListener.GAME_PUBG_PKG);
        DISABLE_TOUCH_OPT_LIST.add("com.tencent.tmgp.projectg");
        DISABLE_TOUCH_OPT_LIST.add(Vivo4DGameVibratorService.PUBG_PKG);
        DISABLE_TOUCH_OPT_LIST.add("com.tencent.tmgp.pubgm");
        DISABLE_TOUCH_OPT_LIST.add("com.rekoo.pubgm");
        DISABLE_TOUCH_OPT_LIST.add(Vivo4DGameVibratorService.BGMI_PKG);
        DISABLE_TOUCH_OPT_LIST.add("com.pubg.krmobile");
        DISABLE_TOUCH_OPT_LIST.add("com.tencent.igce");
        Bundle bundle = new Bundle();
        bundle.putString("com.tencent.mm|com.ss.android.article.news|com.bbk.launcher2|com.ss.android.ugc.aweme|com.bbk.appstore|com.android.settings|com.jingdong.app.mall|com.sina.weibo|com.smile.gifmaker|com.taobao.taobao", "50|1024|1024");
        ArrayList<Bundle> bundleList = new ArrayList<>();
        bundleList.add(bundle);
        initBundleLocked(FRAME_RATE_AWARENESS_LIST, bundleList);
    }

    public static void setBundle(Bundle bundle) {
        int version = bundle.getInt("key_version", sVersion);
        if (sVersion >= version) {
            return;
        }
        sVersion = version;
        synchronized (LOCK) {
            initListLocked(DISABLE_DO_FRAME_FRONT_LIST, bundle.getStringArrayList(KEY_DISABLE_DO_FRAME_FRONT));
            initListLocked(GAME_SDK_SERVER_LIST, bundle.getStringArrayList(KEY_GAME_SDK_SERVER));
            initListLocked(ENABLE_SCROLL_OPT_LIST, bundle.getStringArrayList(KEY_ENABLE_SCROLL_OPT));
            initListLocked(ENABLE_HWUI_SCROLL_OPT_LIST, bundle.getStringArrayList(KEY_ENABLE_HWUI_SCROLL_OPT));
            initListLocked(DISABLE_OVERSCROLL_OPT_LIST, bundle.getStringArrayList(KEY_DISABLE_OVERSCROLL_OPT));
            initListLocked(DISABLE_SCROLL_OPT_LIST, bundle.getStringArrayList(KEY_DISABLE_SCROLL_OPT));
            initListLocked(DISABLE_PRERENDER_OPT_LIST, bundle.getStringArrayList(KEY_DISABLE_PRERENDER_OPT));
            initMapLocked(WINDOW_HARDWARE_ACC_LIST, bundle.getStringArrayList(KEY_WINDOW_HARDWARE_ACC));
            initMapLocked(VIEW_HARDWARE_ACC_BY_ACTIVITY_LIST, bundle.getStringArrayList(KEY_VIEW_HARDWARE_ACC_BY_ACTIVITY));
            initMapLocked(VIEW_HARDWARE_ACC_BY_VIEW_LIST, bundle.getStringArrayList(KEY_VIEW_HARDWARE_ACC_BY_VIEW));
            initMapLocked(SKIP_UI_FRAME_LIST, bundle.getStringArrayList(KEY_SKIP_UI_FRAME_BY_ACTIVITY));
            initMapLocked(TEXT_VIEW_FILTER_LIST, bundle.getStringArrayList(KEY_TEXT_VIEW_FILTER));
            initMapLocked(VGT_MTR_LIST, bundle.getStringArrayList(KEY_VGT_MTR));
            initMapLocked(BROADCAST_ACTION_FILTER_LIST, bundle.getStringArrayList(KEY_BROADCAST_ACTION_FILTER));
            initListLocked(DISABLE_GAME_OPT_LIST, bundle.getStringArrayList(KEY_DISABLE_GAME_OPT));
            initListLocked(MODEL_SWAP_GAME_LIST, bundle.getStringArrayList(KEY_MODEL_SWAP_FOR_GAME));
            initListLocked(WINDOW_SHOW_LIST, bundle.getStringArrayList(KEY_FLOAT_WINDOW));
            initListLocked(ENABLE_VIVO_FRAMERATE_LIST, bundle.getStringArrayList(KEY_VIVO_FRAMERATE_ENABLE));
            initListLocked(DISABLE_TOUCH_OPT_LIST, bundle.getStringArrayList(KEY_DISABLE_TOUCH_OPT));
            initListLocked(GRAB_TICKETS_LIST, bundle.getStringArrayList(KEY_GRAB_TICKETS));
            initBundleLocked(FRAME_RATE_AWARENESS_LIST, bundle.getParcelableArrayList(KEY_FRAME_RATE_AWARENESS));
            initMapBundleLocked(MOTION_TRACKING_MODE_LIST, bundle.getParcelableArrayList(KEY_MOTION_TRACKING_MODE));
            initMapBundleLocked(HWUI_IGNORE_VIEW_LIST, bundle.getParcelableArrayList(KEY_HWUI_IGNORE_VIEW));
            initMapBundleLocked(TOUCH_SCROLL_VIEW_LIST, bundle.getParcelableArrayList(KEY_TOUCH_SCROLL_VIEW));
            initMapBundleLocked(VUKAN_GL_APP_LIST, bundle.getParcelableArrayList(KEY_VULKAN_MANAGER_SETTING_LIST));
        }
        dispatchAppSettings();
        dispatchQoSSettings();
    }

    private static void dispatchAppSettings() {
        if (!FEATURE_ENABLED) {
            return;
        }
        AppManager appManager = AppManager.getInstance();
        synchronized (appManager) {
            SparseArray<ProcessInfo> processes = appManager.getProcsLocked();
            for (int index = 0; index < processes.size(); index++) {
                ProcessInfo process = processes.valueAt(index);
                String packageName = process.mPkgName;
                if (!TextUtils.isEmpty(packageName)) {
                    Bundle setting = getAppSetting(process, packageName, null);
                    try {
                        if (!setting.isEmpty()) {
                            sendSettingsToProcess(process, setting);
                        }
                    } catch (RemoteException e) {
                    }
                }
            }
        }
    }

    private static void dispatchQoSSettings() {
        if (!FEATURE_ENABLED) {
            return;
        }
        Bundle bundle = new Bundle();
        bundle.putStringArrayList(KEY_DISABLE_TOUCH_OPT, DISABLE_TOUCH_OPT_LIST);
        bundle.putStringArrayList(KEY_GRAB_TICKETS, GRAB_TICKETS_LIST);
        bundle.putBundle(KEY_FRAME_RATE_AWARENESS, FRAME_RATE_AWARENESS_LIST);
        QoSInjectorImpl.getInstance().setConfig(bundle);
    }

    private static boolean sendSettingsToProcess(ProcessInfo pi, Bundle settings) throws RemoteException {
        IApplicationThread thread = pi.mParent.mThread;
        IBinder remote = null;
        if (thread != null) {
            remote = thread.asBinder();
        }
        if (remote != null) {
            Parcel data = Parcel.obtain();
            try {
                data.writeBundle(settings);
                remote.transact(BINDER_CODE_SET_CONFIGS, data, null, 1);
            } finally {
                data.recycle();
            }
        }
        return true;
    }

    public static void dump(PrintWriter pw, String[] args) {
        if (!isAllowDump()) {
            return;
        }
        if (args.length >= 1 && "disable".equals(args[0])) {
            FEATURE_ENABLED = false;
        } else if (args.length >= 1 && VivoMultiLandsConstants.CLIENT_ENABLE.equals(args[0])) {
            FEATURE_ENABLED = true;
        }
        pw.println("FEATURE_ENABLED = " + FEATURE_ENABLED);
        pw.println("VERSION = " + sVersion);
        synchronized (LOCK) {
            dumpListLocked(pw, DISABLE_DO_FRAME_FRONT_LIST, "DISABLE_DO_FRAME_FRONT_LIST");
            dumpListLocked(pw, GAME_SDK_SERVER_LIST, "GAME_SDK_SERVER_LIST");
            dumpListLocked(pw, ENABLE_SCROLL_OPT_LIST, "ENABLE_SCROLL_OPT_LIST");
            dumpListLocked(pw, ENABLE_HWUI_SCROLL_OPT_LIST, "ENABLE_HWUI_SCROLL_OPT_LIST");
            dumpListLocked(pw, DISABLE_OVERSCROLL_OPT_LIST, "DISABLE_OVERSCROLL_OPT_LIST");
            dumpListLocked(pw, DISABLE_SCROLL_OPT_LIST, "DISABLE_SCROLL_OPT_LIST");
            dumpListLocked(pw, ENABLE_VIVO_FRAMERATE_LIST, "ENABLE_VIVO_FRAMERATE_LIST");
            dumpMapLocked(pw, WINDOW_HARDWARE_ACC_LIST, "WINDOW_HARDWARE_ACC_LIST");
            dumpMapLocked(pw, VIEW_HARDWARE_ACC_BY_ACTIVITY_LIST, "VIEW_HARDWARE_ACC_BY_ACTIVITY_LIST");
            dumpMapLocked(pw, VIEW_HARDWARE_ACC_BY_VIEW_LIST, "VIEW_HARDWARE_ACC_BY_VIEW_LIST");
            dumpMapLocked(pw, SKIP_UI_FRAME_LIST, "SKIP_UI_FRAME_LIST");
            dumpMapLocked(pw, TEXT_VIEW_FILTER_LIST, "TEXT_VIEW_FILTER_LIST");
            dumpMapLocked(pw, BROADCAST_ACTION_FILTER_LIST, "BROADCAST_ACTION_FILTER_LIST");
            dumpMapLocked(pw, VGT_MTR_LIST, "VGT_MTR_LIST");
            dumpListLocked(pw, MODEL_SWAP_GAME_LIST, "MODEL_SWAP_GAME_LIST");
            dumpListLocked(pw, DISABLE_TOUCH_OPT_LIST, "DISABLE_TOUCH_OPT_LIST");
            dumpListLocked(pw, GRAB_TICKETS_LIST, "GRAB_TICKETS_LIST");
            dumpBundleLocked(pw, FRAME_RATE_AWARENESS_LIST, "FRAME_RATE_AWARENESS_LIST");
            dumpMapBundleLocked(pw, MOTION_TRACKING_MODE_LIST, "MOTION_TRACKING_MODE_LIST");
            dumpMapBundleLocked(pw, HWUI_IGNORE_VIEW_LIST, "HWUI_IGNORE_VIEW_LIST");
            dumpMapBundleLocked(pw, TOUCH_SCROLL_VIEW_LIST, "TOUCH_SCROLL_VIEW_LIST");
            dumpMapBundleLocked(pw, VUKAN_GL_APP_LIST, "VUKAN_GL_APP_LIST");
        }
    }

    public static void initAppCoreSettings(ProcessInfo pi, Bundle coreSettings, ApplicationInfo info) {
        if (!FEATURE_ENABLED || coreSettings == null || info == null || info.packageName == null || info.packageName == null) {
            return;
        }
        synchronized (LOCK) {
            addFlagsLocked(coreSettings, info, info.packageName);
            addListsLocked(coreSettings, info.packageName);
            getAppSetting(pi, info.packageName, coreSettings);
        }
    }

    private static Bundle getAppSetting(ProcessInfo pi, String procName, Bundle outBundle) {
        if (outBundle == null) {
            outBundle = new Bundle();
        }
        synchronized (LOCK) {
            if (pi.mVspaVersion < sVersion) {
                addBundlesLocked(outBundle, procName);
                pi.mVspaVersion = sVersion;
            }
        }
        return outBundle;
    }

    private static void addFlagsLocked(Bundle coreSettings, ApplicationInfo info, String procName) {
        int flags = 0;
        if (isDoframeFront(info, procName)) {
            flags = 0 | 1;
        }
        if (isGameSdkServer(info, procName)) {
            flags |= 2;
        }
        if (isScrolOpt(info, procName)) {
            flags |= 4;
        }
        if (isPrerenderOpt(info, procName)) {
            flags |= 8;
        }
        if (isHwuiPrerenderOpt(info, procName)) {
            flags |= 32;
        }
        if (isDisableOverScrollPrerenderOpt(info, procName)) {
            flags |= 128;
        }
        if (isGameSwapModel(procName)) {
            flags |= 16;
        }
        if (isVivoFrameRateEnable(info, procName)) {
            flags |= 64;
        }
        if (isConsecutiveFrame(procName)) {
            flags |= 256;
        }
        if (flags != 0) {
            coreSettings.putInt("__key_vspa_flags", flags);
        }
    }

    private static void addListsLocked(Bundle coreSettings, String procName) {
        Bundle data = new Bundle();
        ArrayList<String> list = null;
        for (String key : WINDOW_HARDWARE_ACC_LIST.keySet()) {
            if (procName.startsWith(key)) {
                ArrayList<String> list2 = WINDOW_HARDWARE_ACC_LIST.get(key);
                list = list2;
            }
        }
        if (list == null || list.isEmpty()) {
            ArrayList<String> list3 = WINDOW_HARDWARE_ACC_LIST.get("*");
            list = list3;
        }
        if (list != null && !list.isEmpty()) {
            data.putStringArrayList("__key_window_hardware_acc", new ArrayList<>(list));
        }
        ArrayList<String> list4 = null;
        for (String key2 : VIEW_HARDWARE_ACC_BY_ACTIVITY_LIST.keySet()) {
            if (procName.startsWith(key2)) {
                ArrayList<String> list5 = VIEW_HARDWARE_ACC_BY_ACTIVITY_LIST.get(key2);
                list4 = list5;
            }
        }
        if (list4 == null || list4.isEmpty()) {
            ArrayList<String> list6 = VIEW_HARDWARE_ACC_BY_ACTIVITY_LIST.get("*");
            list4 = list6;
        }
        if (list4 != null && !list4.isEmpty()) {
            data.putStringArrayList("__key_view_hardware_acc_by_activity", new ArrayList<>(list4));
        }
        ArrayList<String> list7 = null;
        for (String key3 : VIEW_HARDWARE_ACC_BY_VIEW_LIST.keySet()) {
            if (procName.startsWith(key3)) {
                ArrayList<String> list8 = VIEW_HARDWARE_ACC_BY_VIEW_LIST.get(key3);
                list7 = list8;
            }
        }
        if (list7 == null || list7.isEmpty()) {
            ArrayList<String> list9 = VIEW_HARDWARE_ACC_BY_VIEW_LIST.get("*");
            list7 = list9;
        }
        if (list7 != null && !list7.isEmpty()) {
            data.putStringArrayList("__key_view_hardware_acc_by_view", new ArrayList<>(list7));
        }
        ArrayList<String> list10 = null;
        for (String key4 : TEXT_VIEW_FILTER_LIST.keySet()) {
            if (procName.startsWith(key4)) {
                ArrayList<String> list11 = TEXT_VIEW_FILTER_LIST.get(key4);
                list10 = list11;
            }
        }
        if (list10 == null || list10.isEmpty()) {
            ArrayList<String> list12 = TEXT_VIEW_FILTER_LIST.get("*");
            list10 = list12;
        }
        if (list10 != null && !list10.isEmpty()) {
            data.putStringArrayList("__key_text_view_filter", new ArrayList<>(list10));
        }
        ArrayList<String> list13 = null;
        for (String key5 : BROADCAST_ACTION_FILTER_LIST.keySet()) {
            if (procName.startsWith(key5)) {
                ArrayList<String> list14 = BROADCAST_ACTION_FILTER_LIST.get(key5);
                list13 = list14;
            }
        }
        if (list13 == null || list13.isEmpty()) {
            ArrayList<String> list15 = BROADCAST_ACTION_FILTER_LIST.get("*");
            list13 = list15;
        }
        if (list13 != null && !list13.isEmpty()) {
            data.putStringArrayList("__key_broadcast_action_filter", new ArrayList<>(list13));
        }
        ArrayList<String> list16 = VGT_MTR_LIST.get(procName);
        ArrayList<String> list17 = list16;
        if (list17 != null) {
            data.putStringArrayList("__key_vgt_mtr_values", new ArrayList<>(list17));
        }
        ArrayList<String> list18 = null;
        for (String key6 : SKIP_UI_FRAME_LIST.keySet()) {
            if (procName.startsWith(key6)) {
                ArrayList<String> list19 = SKIP_UI_FRAME_LIST.get(key6);
                list18 = list19;
            }
        }
        if (list18 == null || list18.isEmpty()) {
            ArrayList<String> list20 = SKIP_UI_FRAME_LIST.get("*");
            list18 = list20;
        }
        if (list18 != null && !list18.isEmpty()) {
            data.putStringArrayList("__key_skip_ui_frame_by_activity", new ArrayList<>(list18));
        }
        if (!data.isEmpty()) {
            coreSettings.putBundle("__key_vspa_lists", data);
        }
    }

    private static void addBundlesLocked(Bundle coreSettings, String procName) {
        Bundle data = new Bundle();
        addAppConfigToData(data, procName, "__key_tracking_mode", MOTION_TRACKING_MODE_LIST);
        addAppConfigToData(data, procName, "__key_hwui_ignore_view", HWUI_IGNORE_VIEW_LIST);
        addAppConfigToData(data, procName, "__key_touch_scroll_view", TOUCH_SCROLL_VIEW_LIST);
        addVulkanGLAppConfigToData(data, procName, "_key_vulkan_manager_settings_list", VUKAN_GL_APP_LIST);
        if (!data.isEmpty()) {
            coreSettings.putBundle("__key_vspa_bundles", data);
        }
    }

    private static void addAppConfigToData(Bundle data, String procName, String key, ArrayMap<String, Bundle> map) {
        Bundle appConfig = new Bundle();
        if (map.containsKey(procName)) {
            Bundle appConfig2 = map.get(procName);
            appConfig = appConfig2;
        } else {
            for (String pkgName : map.keySet()) {
                if (procName.startsWith(pkgName)) {
                    Bundle appConfig3 = map.get(pkgName);
                    appConfig = appConfig3;
                }
            }
        }
        if (appConfig != null) {
            boolean hasCommonSettings = false;
            Iterator<String> it = appConfig.keySet().iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                String value = it.next();
                if (appConfig.getStringArrayList(value).contains("*")) {
                    hasCommonSettings = true;
                    break;
                }
            }
            if (!hasCommonSettings && map.containsKey("*")) {
                appConfig.putAll(map.get("*"));
            }
        } else {
            Bundle appConfig4 = map.get("*");
            appConfig = appConfig4;
        }
        if (appConfig != null && !appConfig.isEmpty()) {
            data.putBundle(key, appConfig);
        }
    }

    private static void initListLocked(ArrayList<String> targetList, ArrayList<String> list) {
        if (list == null) {
            return;
        }
        targetList.clear();
        targetList.addAll(list);
    }

    private static void dumpListLocked(PrintWriter pw, ArrayList<String> list, String tag) {
        if (list == null) {
            return;
        }
        pw.print(tag);
        pw.print("=");
        pw.println(list);
    }

    private static void initMapLocked(ArrayMap<String, ArrayList<String>> map, ArrayList<String> list) {
        if (list == null) {
            return;
        }
        map.clear();
        Iterator<String> it = list.iterator();
        while (it.hasNext()) {
            String item = it.next();
            int index = item.indexOf(47);
            if (index > 0 && index != item.length() - 1) {
                String key = item.substring(0, index);
                String value = item.substring(index + 1);
                if (!TextUtils.isEmpty(key) && !TextUtils.isEmpty(value)) {
                    ArrayList<String> targetList = map.get(key);
                    if (targetList == null) {
                        targetList = new ArrayList<>();
                        map.put(key, targetList);
                    }
                    targetList.add(value);
                }
            }
        }
    }

    private static void dumpMapLocked(PrintWriter pw, ArrayMap<String, ArrayList<String>> map, String tag) {
        if (map == null) {
            return;
        }
        pw.print(tag);
        pw.print("=");
        pw.println(map);
    }

    private static void initMapBundleLocked(final ArrayMap<String, Bundle> map, ArrayList<Bundle> data) {
        if (data == null || data.isEmpty()) {
            return;
        }
        map.clear();
        data.forEach(new Consumer() { // from class: com.vivo.services.rms.VspaConfigs$$ExternalSyntheticLambda3
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                Bundle bundle = (Bundle) obj;
                bundle.keySet().forEach(new Consumer() { // from class: com.vivo.services.rms.VspaConfigs$$ExternalSyntheticLambda5
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj2) {
                        VspaConfigs.lambda$initMapBundleLocked$0(bundle, arrayMap, (String) obj2);
                    }
                });
            }
        });
    }

    static /* synthetic */ void lambda$initMapBundleLocked$0(Bundle item, ArrayMap map, String nameList) {
        String value = item.getString(nameList);
        initMapBundleLocked(map, nameList, value);
    }

    private static void initBundleLocked(final Bundle map, ArrayList<Bundle> data) {
        if (data == null || data.isEmpty()) {
            return;
        }
        map.clear();
        data.forEach(new Consumer() { // from class: com.vivo.services.rms.VspaConfigs$$ExternalSyntheticLambda0
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                Bundle bundle = (Bundle) obj;
                bundle.keySet().forEach(new Consumer() { // from class: com.vivo.services.rms.VspaConfigs$$ExternalSyntheticLambda1
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj2) {
                        VspaConfigs.lambda$initBundleLocked$3(bundle, bundle, (String) obj2);
                    }
                });
            }
        });
    }

    static /* synthetic */ void lambda$initBundleLocked$3(Bundle item, final Bundle map, String nameList) {
        String itemValue = item.getString(nameList);
        String[] numberArray = itemValue.split("\\|");
        final ArrayList<Integer> arrayList = new ArrayList<>();
        for (String num : numberArray) {
            try {
                arrayList.add(Integer.valueOf(Integer.parseInt(num)));
            } catch (NumberFormatException e) {
                arrayList.add(-1);
            }
        }
        Arrays.stream(nameList.split("\\|")).forEach(new Consumer() { // from class: com.vivo.services.rms.VspaConfigs$$ExternalSyntheticLambda4
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                map.putIntegerArrayList((String) obj, arrayList);
            }
        });
    }

    private static void dumpBundleLocked(PrintWriter pw, Bundle map, String tag) {
        if (map == null) {
            return;
        }
        pw.print(tag);
        for (String name : map.keySet()) {
            pw.print("  #" + name + " {");
            ArrayList<Integer> value = map.getIntegerArrayList(name);
            if (value != null) {
                for (int i = 0; i < value.size(); i++) {
                    pw.print(" value" + i + "=" + value.get(i));
                }
                pw.println("}");
            }
        }
    }

    private static void initMapBundleLocked(final ArrayMap<String, Bundle> map, String nameList, final String value) {
        if (nameList.equals("*")) {
            Bundle settings = new Bundle();
            settings.putStringArrayList(value, new ArrayList<>(Arrays.asList("*")));
            map.put("*", settings);
            return;
        }
        Arrays.stream(nameList.split("\\|")).forEach(new Consumer() { // from class: com.vivo.services.rms.VspaConfigs$$ExternalSyntheticLambda2
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                VspaConfigs.lambda$initMapBundleLocked$5(map, value, (String) obj);
            }
        });
    }

    static /* synthetic */ void lambda$initMapBundleLocked$5(ArrayMap map, String value, String name) {
        int index = name.indexOf(47);
        int index2 = index > 0 ? index : name.length();
        String pkgName = name.substring(0, index2);
        String actName = index2 < name.length() + (-1) ? name.substring(index2 + 1) : "*";
        if (!TextUtils.isEmpty(pkgName) && !TextUtils.isEmpty(actName)) {
            Bundle appConfig = (Bundle) map.get(pkgName);
            if (appConfig == null) {
                appConfig = new Bundle();
                appConfig.putStringArrayList(value, new ArrayList<>());
                map.put(pkgName, appConfig);
            }
            ArrayList<String> actList = appConfig.getStringArrayList(value);
            if (actList == null) {
                actList = new ArrayList<>();
                appConfig.putStringArrayList(value, actList);
            }
            actList.add(actName);
        }
    }

    private static void dumpMapBundleLocked(PrintWriter pw, ArrayMap<String, Bundle> map, String tag) {
        if (map == null) {
            return;
        }
        pw.println(tag);
        for (String pkgName : map.keySet()) {
            pw.print("  #" + pkgName + " {");
            Bundle appConfig = map.get(pkgName);
            if (appConfig != null) {
                for (int i = 0; i < appConfig.size(); i++) {
                    if (i != 0) {
                        pw.print(", ");
                    }
                    String value = (String) appConfig.keySet().toArray()[i];
                    pw.print(appConfig.get(value) + "=" + value);
                }
                pw.println("}");
            }
        }
    }

    private static boolean isDoframeFront(ApplicationInfo info, String procName) {
        if ((info.flags & 8) != 0 || info.category == 0) {
            return false;
        }
        Iterator<String> it = DISABLE_DO_FRAME_FRONT_LIST.iterator();
        while (it.hasNext()) {
            String prefix = it.next();
            if (procName.startsWith(prefix)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isGameSdkServer(ApplicationInfo info, String procName) {
        if (info.isSystemApp() || !info.packageName.equals(procName) || UserHandle.getAppId(info.uid) < 10000) {
            return false;
        }
        Iterator<String> it = GAME_SDK_SERVER_LIST.iterator();
        while (it.hasNext()) {
            String prefix = it.next();
            if (procName.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isScrolOpt(ApplicationInfo info, String procName) {
        if (info.category == 0) {
            return false;
        }
        boolean checkDisableList = false;
        Iterator<String> it = ENABLE_SCROLL_OPT_LIST.iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            String prefix = it.next();
            if (!procName.startsWith(prefix)) {
                if (prefix != null && prefix.equals("*")) {
                    checkDisableList = true;
                    break;
                }
            } else {
                return true;
            }
        }
        if (!checkDisableList) {
            return false;
        }
        Iterator<String> it2 = DISABLE_SCROLL_OPT_LIST.iterator();
        while (it2.hasNext()) {
            String disableName = it2.next();
            if (procName.startsWith(disableName)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isHwuiPrerenderOpt(ApplicationInfo info, String procName) {
        Iterator<String> it = ENABLE_HWUI_SCROLL_OPT_LIST.iterator();
        while (it.hasNext()) {
            String prefix = it.next();
            if (procName.contains(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isDisableOverScrollPrerenderOpt(ApplicationInfo info, String procName) {
        Iterator<String> it = DISABLE_OVERSCROLL_OPT_LIST.iterator();
        while (it.hasNext()) {
            String prefix = it.next();
            if (procName.contains(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isPrerenderOpt(ApplicationInfo info, String procName) {
        Iterator<String> it = DISABLE_PRERENDER_OPT_LIST.iterator();
        while (it.hasNext()) {
            String prefix = it.next();
            if (procName.contains(prefix)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isVivoFrameRateEnable(ApplicationInfo info, String procName) {
        Iterator<String> it = ENABLE_VIVO_FRAMERATE_LIST.iterator();
        while (it.hasNext()) {
            String prefix = it.next();
            if (procName.contains(prefix)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isGameOpt(String procName) {
        Iterator<String> it = DISABLE_GAME_OPT_LIST.iterator();
        while (it.hasNext()) {
            String prefix = it.next();
            if ((prefix != null && prefix.equals("*")) || procName.contains(prefix)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isGameSwapModel(String procName) {
        Iterator<String> it = MODEL_SWAP_GAME_LIST.iterator();
        while (it.hasNext()) {
            String pkgName = it.next();
            if (procName.equals(pkgName)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isConsecutiveFrame(String procName) {
        Iterator<String> it = GRAB_TICKETS_LIST.iterator();
        while (it.hasNext()) {
            String pkgName = it.next();
            if (procName.equals(pkgName)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isWindowShowNotify(String pkgName) {
        if (WINDOW_SHOW_LIST.contains(pkgName)) {
            return true;
        }
        return false;
    }

    public static boolean isBroadCastFilter(String pkgName, String text) {
        ArrayList<String> list;
        return (TextUtils.isEmpty(text) || TextUtils.isEmpty(pkgName) || (list = BROADCAST_ACTION_FILTER_LIST.get(pkgName)) == null || list.isEmpty() || !list.contains(text)) ? false : true;
    }

    public static boolean isAllowDump() {
        return SystemProperties.getBoolean("persist.rms.allow_dump", false);
    }

    private static void addVulkanGLAppConfigToData(Bundle data, String procName, String key, ArrayMap<String, Bundle> map) {
        if (!map.isEmpty() && map.containsKey(procName)) {
            Bundle bundleItem = new Bundle();
            for (int i = 0; i < map.size(); i++) {
                String packageName = map.keyAt(i);
                Bundle value = map.valueAt(i);
                String keyValue = "-1";
                for (String bundleValue : value.keySet()) {
                    keyValue = bundleValue;
                }
                bundleItem.putString(packageName, keyValue);
            }
            data.putBundle(key, bundleItem);
        }
    }
}
