package com.vivo.services.vboost.config;

import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.SparseIntArray;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.config.QoSConfigConstants;
import com.vivo.services.vboost.VBoostConstants;
import com.vivo.services.vboost.bridge.AppBridgeManager;
import com.vivo.services.vboost.event.EventManager;
import com.vivo.services.vboost.function.FunctionManager;
import com.vivo.services.vboost.scene.SceneManager;
import com.vivo.services.vpivot.utils.PivotConstant;

/* loaded from: classes.dex */
public class VBoostConfigManager {
    public static final int HAVA_ALL_PERMISSION = 2;
    public static final int NO_PERMISSION = 1;
    private static final ArrayMap<String, SparseIntArray> sPermissionsMap = new ArrayMap<>();

    static {
        setPermission(QoSConstants.PKG_VIVO_HIBOARD, FunctionManager.FUNCTION_ID_CPU_FREQ, 3);
        setPermission(QoSConstants.PKG_VIVO_HIBOARD, FunctionManager.FUNCTION_ID_PROCESS_PRIORITY, 2);
        setPermission("com.vivo.gallery", FunctionManager.FUNCTION_ID_THREAD_AFFINITY, 2);
        setPermission("com.vivo.gallery", FunctionManager.FUNCTION_ID_THREAD_PRIORITY, 2);
        setPermission("com.vivo.smartmultiwindow", FunctionManager.FUNCTION_ID_PROCESS_PRIORITY, 2);
        setPermission(QoSConstants.PKG_NAME_GLOBAL_SEARCH, FunctionManager.FUNCTION_ID_CPU_FREQ, 3);
        setPermission(QoSConstants.PKG_NAME_GLOBAL_SEARCH, FunctionManager.FUNCTION_ID_GPU_FREQ, 3);
        setPermission(QoSConstants.PKG_NAME_GLOBAL_SEARCH, FunctionManager.FUNCTION_ID_PROCESS_PRIORITY, 2);
        setPermission("com.android.systemui", FunctionManager.FUNCTION_ID_PROCESS_PRIORITY, 2);
        setPermission("com.android.systemui", FunctionManager.FUNCTION_ID_CPU_FREQ, 2);
        setPermission("com.android.systemui", FunctionManager.FUNCTION_ID_THREAD_PRIORITY, 2);
        setPermission("com.vivo.musicwidgetmix", FunctionManager.FUNCTION_ID_PROCESS_PRIORITY, 2);
        setPermission("com.vivo.smartshot", FunctionManager.FUNCTION_ID_PROCESS_PRIORITY, 2);
        setPermission(QoSConfigConstants.TAG_PHONE, FunctionManager.FUNCTION_ID_THREAD_PRIORITY, 2);
        setPermission("com.vivo.upslide", FunctionManager.FUNCTION_ID_PROCESS_PRIORITY, 2);
        setPermission(QoSConstants.PKG_CALLER_UI, FunctionManager.FUNCTION_ID_PROCESS_PRIORITY, 2);
        setPermission("com.bbk.launcher2", EventManager.EVENT_ID_HI_BOARD_TOP, 2);
        setPermission("com.bbk.launcher2", EventManager.EVENT_ID_NOTIFY_DOWN_ICON, 3);
        setPermission("com.bbk.launcher2", EventManager.EVENT_ID_NOTIFY_START_ANIMATION_TO_EXIT_APP, 2);
        setPermission("com.bbk.launcher2", EventManager.EVENT_ID_LAUNCHER_ICON_ANIMATION, 2);
        setPermission("com.bbk.launcher2", EventManager.EVENT_ID_SLIDE_UP_SCENE, 2);
        setPermission("com.bbk.launcher2", EventManager.EVENT_ID_START_APP_FROM_RECENT_TASKS, 2);
        setPermission("com.bbk.launcher2", FunctionManager.FUNCTION_ID_PROCESS_PRIORITY, 2);
        setPermission("com.bbk.launcher2", FunctionManager.FUNCTION_ID_THREAD_PRIORITY, 2);
        setPermission("com.android.launcher3", FunctionManager.FUNCTION_ID_PROCESS_PRIORITY, 2);
        setPermission("com.android.launcher3", EventManager.EVENT_ID_HI_BOARD_TOP, 2);
        setPermission("com.android.launcher3", EventManager.EVENT_ID_NOTIFY_DOWN_ICON, 2);
        setPermission("com.android.launcher3", EventManager.EVENT_ID_LAUNCHER_ICON_ANIMATION, 2);
        setPermission("com.android.launcher3", EventManager.EVENT_ID_SLIDE_UP_SCENE, 2);
        setPermission("com.android.launcher3", EventManager.EVENT_ID_START_APP_FROM_RECENT_TASKS, 2);
        setPermission("com.vivo.livewallpaper.box", EventManager.EVENT_ID_LIVE_WALLPAPER, 2);
        setPermission("com.vivo.livewallpaper.bluebutterfly", EventManager.EVENT_ID_LIVE_WALLPAPER, 2);
        setPermission("com.vivo.livewallpaper.butterfly", EventManager.EVENT_ID_LIVE_WALLPAPER, 2);
        setPermission("com.vivo.livewallpaper.fold", EventManager.EVENT_ID_LIVE_WALLPAPER, 2);
        setPermission("com.vivo.livewallpaper.redbutterfly", EventManager.EVENT_ID_LIVE_WALLPAPER, 2);
        setPermission("com.vivo.globaldragdrop", EventManager.EVENT_ID_DRAG_DROP_ANIMATION, 2);
        setPermission("com.vivo.deformer", FunctionManager.FUNCTION_ID_PROCESS_PRIORITY, 2);
        setPermission("com.vivo.car.networking", EventManager.EVENT_ID_CAR_NET, 2);
        setPermission("com.vivo.car.networking", FunctionManager.FUNCTION_ID_CPU_FREQ, 2);
        setPermission("com.vivo.carlauncher", FunctionManager.FUNCTION_ID_CPU_FREQ, 2);
        setPermission("com.vivo.carlauncher", EventManager.EVENT_ID_CAR_NET, 2);
        setPermission("com.bbk.launcher2", EventManager.EVENT_ID_LAUNCHER_FLY_IN, 2);
        setPermission("com.vivo.upslide", EventManager.EVENT_ID_SUPER_CARD_ANIMATION, 2);
        setPermission("com.android.camera", EventManager.EVENT_ID_CAMERA_SCENE, 2);
        setPermission("com.android.camera", EventManager.EVENT_ID_SET_QOS_FOR_CAMERA, 2);
        setPermission("com.android.camera", EventManager.EVENT_ID_SET_FREEZE_FOR_CAMERA, 2);
        setPermission("com.bbk.launcher2", EventManager.EVENT_ID_LAUNCHER_FLY_IN, 2);
        setPermission("com.vivo.upslide", EventManager.EVENT_ID_SUPER_CARD_ANIMATION, 2);
        setPermission("com.bbk.launcher2", EventManager.EVENT_ID_LAUNCHER_SWIPE_TO_HIBOARD, 3);
        setPermission("com.bbk.launcher2", EventManager.EVENT_ID_LAUNCHER_SWIPE_DOWN_TO_GLOBAL_SEARCH, 3);
        setPermission("com.bbk.launcher2", EventManager.EVENT_ID_UPSLIDE_START_APP, 2);
        setPermission("com.vivo.upslide", EventManager.EVENT_ID_UPSLIDE_START_APP, 2);
        setPermission("com.vivo.recents", EventManager.EVENT_ID_UPSLIDE_START_APP, 2);
        setPermission("com.vivo.smartshot", EventManager.EVENT_ID_UPSLIDE_START_APP, 2);
        setPermission("com.vivo.smartmultiwindow", EventManager.EVENT_ID_SMART_MULTI_WINDOW, 2);
        setPermission(PivotConstant.PKG_AI_COPILOT, EventManager.EVENT_ID_OCR_RUNTIME, 2);
        setPermission("com.vivo.ai.gptagent", EventManager.EVENT_ID_OCR_RUNTIME, 2);
        setPermission("com.vivo.aiengine", EventManager.EVENT_ID_OCR_RUNTIME, 2);
        setPermission("com.vivo.vtouch", EventManager.EVENT_ID_OCR_RUNTIME, 2);
        setPermission("com.vivo.systemuiplugin", FunctionManager.FUNCTION_ID_PROCESS_PRIORITY, 2);
        setPermission("com.vivo.systemuiplugin", EventManager.EVENT_ID_DRAG_DROP_ANIMATION, 2);
        setPermission(QoSConstants.PKG_VIVO_HIBOARD, EventManager.EVENT_ID_HI_BOARD_TOP, 2);
        setPermission(QoSConstants.PKG_NAME_GLOBAL_SEARCH, EventManager.EVENT_ID_LAUNCHER_SWIPE_DOWN_TO_GLOBAL_SEARCH, 2);
        setPermission("com.bbk.launcher2", AppBridgeManager.BRIDGE_ID_APP_BOOST_THREAD, 2);
        setPermission("com.android.launcher3", AppBridgeManager.BRIDGE_ID_APP_BOOST_THREAD, 2);
        setPermission("com.android.systemui", AppBridgeManager.BRIDGE_ID_APP_BOOST_THREAD, 2);
        setPermission(VBoostConstants.AR_ROKID_PKGNAME, EventManager.EVENT_ID_AR, 2);
        setPermission(QoSConstants.PKG_CALLER_UI, EventManager.EVENT_ID_PHONE_CALL, 2);
    }

    public static int getPermission(String packageName, int id) {
        int i;
        if (TextUtils.isEmpty(packageName) || !(FunctionManager.sFunctionList.contains(Integer.valueOf(id)) || SceneManager.sSceneList.contains(Integer.valueOf(id)) || EventManager.sEventList.contains(Integer.valueOf(id)) || AppBridgeManager.sBridgeList.contains(Integer.valueOf(id)))) {
            return 1;
        }
        if (VBoostConstants.DEBUG) {
            return 2;
        }
        synchronized (sPermissionsMap) {
            SparseIntArray permissionList = sPermissionsMap.get(packageName);
            i = permissionList != null ? permissionList.get(id, 1) : 1;
        }
        return i;
    }

    private static void setPermission(String packageName, int id, int permission) {
        if (!TextUtils.isEmpty(packageName) && permission >= 0) {
            if (!FunctionManager.sFunctionList.contains(Integer.valueOf(id)) && !SceneManager.sSceneList.contains(Integer.valueOf(id)) && !EventManager.sEventList.contains(Integer.valueOf(id)) && !AppBridgeManager.sBridgeList.contains(Integer.valueOf(id))) {
                return;
            }
            synchronized (sPermissionsMap) {
                SparseIntArray permissionList = sPermissionsMap.get(packageName);
                if (permissionList == null) {
                    permissionList = new SparseIntArray();
                    sPermissionsMap.put(packageName, permissionList);
                }
                permissionList.put(id, permission);
            }
        }
    }
}
