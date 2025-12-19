package com.vivo.services.qos.event;

import android.os.Bundle;
import android.os.SystemProperties;
import android.text.TextUtils;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.vboost.bridge.AppBridgeManager;
import com.vivo.services.vboost.event.EventManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VBoostEventManager {
    private static final String TAG = "PerfQoS[VBoostEventManager]";
    private final QoSManager mQoSManager;

    public VBoostEventManager(QoSManager manager) {
        this.mQoSManager = manager;
    }

    public int reportEvent(int callingUid, int callingPid, String callingPkg, int eventId, boolean begin, Bundle params) {
        if (eventId == EventManager.EVENT_ID_HI_BOARD_TOP) {
            return onHiBoardToTopScene(begin, params);
        }
        if (eventId == EventManager.EVENT_ID_NOTIFY_DOWN_ICON) {
            return onDownIconEvent(begin, params);
        }
        if (eventId == EventManager.EVENT_ID_LIVE_WALLPAPER) {
            return onLiveWallpaperScene(begin, callingUid, callingPid, params);
        }
        if (eventId == EventManager.EVENT_ID_NOTIFY_START_ANIMATION_TO_EXIT_APP) {
            return onStartAnimationToExitApp(begin, params);
        }
        if (eventId == EventManager.EVENT_ID_CAR_NET) {
            return onCarNetScene(begin, callingUid, callingPid, params);
        }
        if (eventId == EventManager.EVENT_ID_LAUNCHER_ICON_ANIMATION) {
            return onLauncherIconAnimation(begin, callingUid, callingPid, params);
        }
        if (eventId == EventManager.EVENT_ID_SLIDE_UP_SCENE) {
            return onSlideUpScene(begin, callingUid, callingPid, params);
        }
        if (eventId == EventManager.EVENT_ID_START_APP_FROM_RECENT_TASKS) {
            return onStartAppFromRecentTasks(begin, callingUid, callingPid, params);
        }
        if (eventId == EventManager.EVENT_ID_CAMERA_SCENE) {
            return onCameraScene(begin, callingUid, callingPid, callingPkg, params);
        }
        if (eventId == EventManager.EVENT_ID_SET_QOS_FOR_CAMERA) {
            return setQoSForCamera(begin, callingUid, callingPid, params);
        }
        if (eventId == EventManager.EVENT_ID_SET_FREEZE_FOR_CAMERA) {
            return setFreezeForCamera(begin, callingUid, callingPid, params);
        }
        if (eventId == EventManager.EVENT_ID_LAUNCHER_FLY_IN) {
            return onLauncherFlyInScene(begin, params);
        }
        if (eventId == EventManager.EVENT_ID_SUPER_CARD_ANIMATION) {
            return onSuperCardAnimationScene(begin, params);
        }
        if (eventId == EventManager.EVENT_ID_LAUNCHER_SWIPE_TO_HIBOARD || eventId == EventManager.EVENT_ID_LAUNCHER_SWIPE_DOWN_TO_GLOBAL_SEARCH || eventId == EventManager.EVENT_ID_UPSLIDE_START_APP || eventId == EventManager.EVENT_ID_SMART_MULTI_WINDOW) {
            return onUiFirstMessageScene(begin, callingUid, callingPid, params, eventId);
        }
        if (eventId == EventManager.EVENT_ID_DRAG_DROP_ANIMATION) {
            return onDragDropAnimationScene(begin, callingUid, callingPid, params);
        }
        if (eventId == EventManager.EVENT_ID_OCR_RUNTIME) {
            return onOCRRuntime(begin, params, callingPid, callingPkg);
        }
        if (eventId == EventManager.EVENT_ID_AR) {
            return onARScene(callingPid, begin, params);
        }
        if (eventId == EventManager.EVENT_ID_PHONE_CALL) {
            return onPhoneCallScene(callingPid, params);
        }
        return -2;
    }

    public Bundle onBridge(int callingUid, int callingPid, int bridgeId, boolean begin, Bundle bundle) {
        if (bridgeId == AppBridgeManager.BRIDGE_ID_APP_SLIDE) {
            return onAppSlide(callingUid, callingPid, begin, bundle);
        }
        if (bridgeId == AppBridgeManager.BRIDGE_ID_STATE_SET_THREAD_RT) {
            return onSetThreadRT(callingUid, callingPid, begin, bundle);
        }
        if (bridgeId == AppBridgeManager.BRIDGE_ID_APP_LAUNCH) {
            return onAppLaunch(callingUid, callingPid, begin, bundle);
        }
        if (bridgeId == AppBridgeManager.BRIDGE_ID_APP_BOOST_THREAD) {
            return onBoostThread(callingUid, callingPid, begin, bundle);
        }
        if (bridgeId == AppBridgeManager.BRIDGE_ID_CONSECUTIVE_FRAME) {
            onConsecutiveFrame(callingUid, callingPid, begin, bundle);
        }
        return new Bundle();
    }

    private int onHiBoardToTopScene(boolean begin, Bundle params) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onHiBoardToTopScene begin:" + begin + ", params:" + (params != null ? params : ""));
        }
        if (params != null && !params.getBoolean("isWill")) {
            String sceneId = params.getString("sceneId", "");
            if (!TextUtils.isEmpty(sceneId)) {
                this.mQoSManager.notifySystemInteractionPara(params);
                return 0;
            }
            int hiBoardPid = params.getInt(VBoostEventConstants.BUNDLE_HI_BOARD_PID, -1);
            this.mQoSManager.notifyHiBoardTop(begin, hiBoardPid);
            return 0;
        }
        return 0;
    }

    private int onDownIconEvent(boolean begin, Bundle params) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onDownIconEvent params:" + (params != null ? params : ""));
        }
        if (params != null && !params.getBoolean("isWill")) {
            int type = params.getInt("type", -1);
            int targetUid = params.getInt(VBoostEventConstants.BUNDLE_TARGET_UID, -1);
            long time = params.getLong("time", -1L);
            String targetPkg = params.getString("targetPkg");
            long animStartTime = params.getLong(VBoostEventConstants.BUNDLE_KEY_ANIM_START_TIME, -1L);
            long animEndTime = params.getLong(VBoostEventConstants.BUNDLE_KEY_ANIM_END_TIME, -1L);
            float realAnimDurationMS = params.getFloat(VBoostEventConstants.BUNDLE_KEY_REAL_ANIM_DURATION, -1.0f);
            float expectedAnimDurationMS = params.getFloat(VBoostEventConstants.BUNDLE_KEY_EXPECTED_ANIM_DURATION, -1.0f);
            float maxFrameIntervalMS = params.getFloat(VBoostEventConstants.BUNDLE_KEY_MAX_FRAME_INTERVAL, -1.0f);
            boolean isSwitchFRate = params.getBoolean(VBoostEventConstants.BUNDLE_KEY_IS_SWITCH_F_RATE, false);
            int animType = params.getInt(VBoostEventConstants.BUNDLE_KEY_ANIM_TYPE, -1);
            int animScene = params.getInt(VBoostEventConstants.BUNDLE_KEY_ANIM_SCENE, -1);
            this.mQoSManager.notifyTouchAppFromLauncher(begin, targetUid, targetPkg, type, time, animStartTime, animEndTime, realAnimDurationMS, expectedAnimDurationMS, maxFrameIntervalMS, isSwitchFRate, animType, animScene);
            return 0;
        }
        return -2;
    }

    private int onLiveWallpaperScene(boolean begin, int callingUid, int callingPid, Bundle params) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onLiveWallpaperScene begin:" + begin + ", uid:" + callingUid + ", pid:" + callingPid + ", params:" + (params != null ? params : ""));
        }
        if (params != null) {
            this.mQoSManager.notifyLiveWallpaperStateChanged(callingUid, begin, callingPid);
            return 0;
        }
        return -2;
    }

    private int onStartAnimationToExitApp(boolean begin, Bundle params) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onStartAnimationToExitApp begin:" + begin + ", params:" + (params != null ? params : ""));
        }
        if (params != null) {
            this.mQoSManager.notifyStartAnimationToHomeActivity(begin);
            return 0;
        }
        return -2;
    }

    private int onCarNetScene(boolean begin, int callingUid, int callingPid, Bundle params) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onCarNetScene begin:" + begin + ", uid:" + callingUid + ", pid:" + callingPid + ", params:" + (params != null ? params : ""));
        }
        if (params != null) {
            int protocolPid = params.getInt(VBoostEventConstants.BUNDLE_PROTOCOL_PID, -1);
            String protocolPkgName = params.getString(VBoostEventConstants.BUNDLE_PROTOCOL_PKG_NAME);
            this.mQoSManager.notifyCarNetChanged(begin, protocolPid, protocolPkgName, params);
            return 0;
        }
        return -2;
    }

    private int onLauncherIconAnimation(boolean begin, int callingUid, int callingPid, Bundle params) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onLauncherIconAnimation begin:" + begin + ", uid:" + callingUid + ", pid:" + callingPid + ", params:" + (params != null ? params : ""));
        }
        if (params != null) {
            boolean isStartApp = params.getBoolean(VBoostEventConstants.BUNDLE_IS_START_APP, false);
            int appUid = params.getInt("appUid", -1);
            String appPkgName = params.getString("appPkgName", "");
            if (appUid != -1 && !TextUtils.isEmpty(appPkgName)) {
                this.mQoSManager.onLauncherIconAnimation(begin, callingUid, callingPid, isStartApp, appUid, appPkgName);
                return 0;
            }
            return -2;
        }
        return -2;
    }

    private int onCameraScene(boolean begin, int callingUid, int callingPid, String callingPkg, Bundle params) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onCameraScene begin:" + begin + ", uid:" + callingUid + ", pid:" + callingPid + ", callingPkg:" + callingPkg + ", params:" + (params != null ? params : ""));
        }
        if (params != null) {
            int actionType = params.getInt(VBoostEventConstants.BUNDLE_ACTION_TYPE, -1);
            String actionReason = params.getString(VBoostEventConstants.BUNDLE_ACTION_REASON, "");
            if (actionType < 0) {
                return -2;
            }
            this.mQoSManager.onCameraScene(begin, callingUid, callingPid, callingPkg, actionType, actionReason);
            return 0;
        }
        return -2;
    }

    private int setQoSForCamera(boolean begin, int callingUid, int callingPid, Bundle params) {
        Bundle qosLists;
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "setQoSForCamera begin:" + begin + ", uid:" + callingUid + ", pid:" + callingPid + ", params:" + (params != null ? params : ""));
        }
        if (params != null && (qosLists = params.getBundle(VBoostEventConstants.BUNDLE_QOS_LIST)) != null) {
            this.mQoSManager.setQoSForCamera(begin, qosLists);
            return 0;
        }
        return -2;
    }

    private int onSlideUpScene(boolean begin, int callingUid, int callingPid, Bundle params) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onSlideUpScene begin:" + begin + ", uid:" + callingUid + ", pid:" + callingPid + ", params:" + (params != null ? params : ""));
        }
        if (params != null) {
            int routeId = params.getInt(VBoostEventConstants.BUNDLE_ROUTE_ID, -1);
            int actionId = params.getInt("actionId", -1);
            int type = params.getInt("type", 0);
            String target = params.getString(VBoostEventConstants.BUNDLE_TARGET, "");
            if (type == 0) {
                if (routeId != -1 && actionId != -1 && !TextUtils.isEmpty(target)) {
                    this.mQoSManager.onSlideUpScene(begin, callingUid, callingPid, routeId, actionId, target);
                    return 0;
                }
                return -2;
            }
            if (type == 1) {
                this.mQoSManager.notifySystemInteractionPara(params);
                return 0;
            }
            return -2;
        }
        return -2;
    }

    private int onStartAppFromRecentTasks(boolean begin, int callingUid, int callingPid, Bundle params) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onStartAppFromRecentTasks begin:" + begin + ", uid:" + callingUid + ", pid:" + callingPid + ", params:" + (params != null ? params : ""));
        }
        if (params != null) {
            int appUid = params.getInt("appUid", -1);
            int type = params.getInt("type", 0);
            String appPkgName = params.getString("appPkgName", "");
            if (type == 0) {
                if (appUid != -1 && !TextUtils.isEmpty(appPkgName)) {
                    this.mQoSManager.onStartAppFromRecentTasks(begin, callingUid, callingPid, appUid, appPkgName);
                    return 0;
                }
                return -2;
            }
            this.mQoSManager.notifySystemInteractionPara(params);
            return 0;
        }
        return -2;
    }

    private int setFreezeForCamera(boolean begin, int callingUid, int callingPid, Bundle params) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "setFreezeForCamera begin:" + begin + ", uid:" + callingUid + ", pid:" + callingPid + ", params:" + (params != null ? params : ""));
        }
        if (params == null) {
            return -2;
        }
        int timeout = params.getInt("timeout", -1);
        String reason = params.getString("reason", "");
        if (timeout < 0 || TextUtils.isEmpty(reason)) {
            return -2;
        }
        this.mQoSManager.setFreezeForCamera(begin, timeout, reason);
        return 0;
    }

    private int onLauncherFlyInScene(boolean begin, Bundle params) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onLauncherFlyInScene begin:" + begin);
        }
        if (params != null) {
            int displayId = params.getInt(VBoostEventConstants.BUNDLE_KEY_DISPLAY_ID);
            this.mQoSManager.onAnimationScene(begin, displayId, VBoostEventConstants.REASON_LAUNCHER_FLY_IN);
            return -2;
        }
        return -2;
    }

    private int onSuperCardAnimationScene(boolean begin, Bundle params) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onSuperCardAnimationScene begin:" + begin);
        }
        if (params != null) {
            int displayId = params.getInt(VBoostEventConstants.BUNDLE_KEY_DISPLAY_ID);
            this.mQoSManager.onAnimationScene(begin, displayId, VBoostEventConstants.REASON_SUPER_CARD);
            return -2;
        }
        return -2;
    }

    private int onDragDropAnimationScene(boolean begin, int callingUid, int callingPid, Bundle params) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onDragDropAnimationScene begin:" + begin + ", uid:" + callingUid + ", pid:" + callingPid + ", params:" + (params != null ? params : ""));
        }
        if (params != null) {
            this.mQoSManager.notifyDragDropAnimation(callingPid, begin);
            return 0;
        }
        return -2;
    }

    private int onOCRRuntime(boolean begin, Bundle params, int callingPid, String callingPkg) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onOCRRuntime begin:" + begin + ", params:" + (params != null ? params : ""));
        }
        if (params != null) {
            this.mQoSManager.notifyOCRRuntime(params.getString(VBoostEventConstants.BUNDLE_KEY_PROCESS_NAME, ""), begin, callingPid, callingPkg);
            return 0;
        }
        return -2;
    }

    private int onUiFirstMessageScene(boolean begin, int callingUid, int callingPid, Bundle params, int eventId) {
        if (params != null) {
            long time = params.getLong("time");
            int type = params.getInt("type", -1);
            int tid = params.getInt("tid", -1);
            int targetPid = params.getInt("targetPid", -1);
            String targetPkg = params.getString("targetPkg");
            if ((eventId == EventManager.EVENT_ID_LAUNCHER_SWIPE_TO_HIBOARD || eventId == EventManager.EVENT_ID_LAUNCHER_SWIPE_DOWN_TO_GLOBAL_SEARCH) && type == 1) {
                this.mQoSManager.notifySystemInteraction(eventId, type, params);
                return 0;
            }
            if ((eventId == EventManager.EVENT_ID_LAUNCHER_SWIPE_DOWN_TO_GLOBAL_SEARCH && type == 201) || (eventId == EventManager.EVENT_ID_UPSLIDE_START_APP && (type == 202 || type == 203 || type == 204))) {
                this.mQoSManager.notifySystemInteractionPara(params);
                return 0;
            }
            this.mQoSManager.notifyUIFirstMessageScene(begin, eventId, callingUid, callingPid, targetPid, targetPkg, tid, type, time);
            return 0;
        }
        return -2;
    }

    private Bundle onAppSlide(int uid, int pid, boolean start, Bundle params) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onAppSlide uid:" + uid + ", pid:" + pid + ", start:" + start + ", params:" + (params != null ? params : ""));
        }
        if (uid > 0 && params != null) {
            String packageName = params.getString(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME, "");
            String processName = params.getString(VBoostEventConstants.BUNDLE_KEY_PROCESS_NAME, "");
            String activityName = params.getString("activityName", "");
            String viewRootTitle = params.getString(VBoostEventConstants.BUNDLE_KEY_VIEW_ROOT_TITLE, "");
            String viewName = params.getString(VBoostEventConstants.BUNDLE_KEY_VIEW_NAME, "");
            boolean hardwareAccelerated = params.getBoolean(VBoostEventConstants.BUNDLE_KEY_HARDWARE_ACCELERATED, true);
            int renderThreadTid = params.getInt(VBoostEventConstants.BUNDLE_KEY_RENDER_THREAD_TID, -1);
            return this.mQoSManager.notifyAppSlide(uid, pid, packageName, processName, activityName, viewRootTitle, viewName, start, hardwareAccelerated, renderThreadTid);
        }
        return new Bundle();
    }

    private Bundle onSetThreadRT(int callingUid, int callingPid, boolean set, Bundle params) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onSetThreadRT uid:" + callingUid + ", pid:" + callingPid + ", set:" + set + ", params:" + (params != null ? params : ""));
        }
        if (SystemProperties.getInt(ISystemPropKey.QOS_APP_START_PID, -1) != callingPid) {
            VSlog.w(TAG, "not allow setRT" + callingUid + ", pid:" + callingPid);
            return null;
        }
        if (callingUid > 0 && params != null) {
            int timeout = params.getInt("timeout");
            int bundlePid = params.getInt("targetPid");
            int bundleTid = params.getInt("tid");
            return this.mQoSManager.setThreadRT(set, 6, timeout, bundlePid, bundleTid);
        }
        return new Bundle();
    }

    private Bundle onAppLaunch(int callingUid, int callingPid, boolean start, Bundle params) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onAppLaunch callingUid:" + callingUid + ", callingPid:" + callingPid + ", start:" + start + ", params:" + (params != null ? params : ""));
        }
        if (callingUid > 0 && params != null) {
            String packageName = params.getString(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME, "");
            int type = params.getInt("type", -1);
            if (type == 1) {
                long bindApplicationBegin = params.getLong(VBoostEventConstants.BUNDLE_KEY_BIND_APPLICATION_BEGIN);
                long bindApplicationEnd = params.getLong(VBoostEventConstants.BUNDLE_KEY_BIND_APPLICATION_END);
                long firstFrameDuration = params.getLong(VBoostEventConstants.DO_FRAME_DURATION);
                long doFrameEnd = params.getLong(VBoostEventConstants.BUNDLE_KEY_DO_FRAME_END);
                return this.mQoSManager.notifyAppLaunch(callingUid, callingPid, packageName, bindApplicationBegin, bindApplicationEnd, firstFrameDuration, doFrameEnd, start);
            }
            if (type == 2) {
                long animBeginTime = params.getLong(VBoostEventConstants.BUNDLE_KEY_ACTIVITY_SWITCH_ANIM_BEGIN);
                long animEndTime = params.getLong(VBoostEventConstants.BUNDLE_KEY_ACTIVITY_SWITCH_ANIM_END);
                return this.mQoSManager.activitySwitchAnim(packageName, animBeginTime, animEndTime);
            }
        }
        return new Bundle();
    }

    private int onARScene(int pid, boolean begin, Bundle params) {
        int renderTid;
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onAR pid:" + pid + ", begin:" + begin + ", params:" + (params != null ? params : ""));
        }
        if (params != null && (renderTid = params.getInt(VBoostEventConstants.BUNDLE_KEY_RENDER_ID, -1)) > 0) {
            this.mQoSManager.notifyARChanged(pid, begin, renderTid);
            return 0;
        }
        return -2;
    }

    private int onPhoneCallScene(int pid, Bundle params) {
        int callState;
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onPhoneCall pid:" + pid + ", params:" + (params != null ? params : ""));
        }
        if (params != null && (callState = params.getInt(VBoostEventConstants.BUNDLE_KEY_CALL_STATE, -1)) >= 0) {
            this.mQoSManager.notifyCallStateChanged(callState);
            return 0;
        }
        return -2;
    }

    private Bundle onBoostThread(int callingUid, int callingPid, boolean enable, Bundle params) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onBoostThread uid:" + callingUid + ", pid:" + callingPid + ", enable:" + enable + ", params:" + (params != null ? params : ""));
        }
        if (callingUid > 0 && params != null) {
            if (params.getInt("type", -1) == 1 && enable && SystemProperties.getInt(ISystemPropKey.QOS_APP_START_PID, -1) != callingPid) {
                VSlog.w(TAG, "not allow boostThread uid:" + callingUid + ", pid:" + callingPid);
                return new Bundle();
            }
            boolean isSetSvp = params.getBoolean(VBoostEventConstants.BUNDLE_KEY_BOOST_SVP_ENABLE, false);
            boolean isSetRT = params.getBoolean(VBoostEventConstants.BUNDLE_KEY_BOOST_RT_ENABLE, false);
            int tid = params.getInt("tid");
            int timeout = params.getInt("timeout");
            int svpFunc = params.getInt(VBoostEventConstants.BUNDLE_KEY_BOOST_SVP);
            int rtFunc = params.getInt(VBoostEventConstants.BUNDLE_KEY_BOOST_RT);
            int type = params.getInt("type");
            return this.mQoSManager.boostThread(callingPid, tid, type, enable, isSetSvp, svpFunc, isSetRT, rtFunc, timeout);
        }
        return new Bundle();
    }

    private void onConsecutiveFrame(int callingUid, int callingPid, boolean enable, Bundle params) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(TAG, "onConsecutiveFrame uid:" + callingUid + ", pid:" + callingPid + ", enable:" + enable + ", params:" + (params != null ? params : ""));
        }
        if (callingUid > 0 && params != null) {
            this.mQoSManager.notifyConsecutiveFrame(enable);
        }
    }
}
