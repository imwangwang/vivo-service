package com.vivo.services.qos.scene;

import android.app.WallpaperInfo;
import android.content.Context;
import android.content.pm.ServiceInfo;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.util.SparseArray;
import android.view.MotionEvent;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.util.List;

/* loaded from: classes.dex */
public class SceneStateManager implements ISceneListener {
    private static int sCurrentInputMethodPid;
    private static boolean sExitingAppState;
    private static String sFocusAppActivityName;
    private static int sFocusAppPid;
    private static String sFocusAppPkgName;
    private static int sGlobalSearchPid;
    private static int sHiBoardPid;
    private static boolean sInterruptState;
    private static MotionEvent sMotionEvent;
    private static int sSystemUiPid;
    private static String sWallpaperProcessName;
    private static int sWallpaperProcessPid;
    protected Handler mScheduler;
    private int mStates;
    private static final SparseArray<Integer> sStatesRef = new SparseArray<>();
    private static int sGameHangUpPid = -1;
    private static int sGameLivePid = -1;

    private SceneStateManager() {
        this.mStates = 0;
        this.mScheduler = QoSCoreThread.getInstance().getHandler();
    }

    public static SceneStateManager getInstance() {
        return SceneStateManagerInstance.INSTANCE;
    }

    public static int getCurrentMethodPid() {
        return sCurrentInputMethodPid;
    }

    public static int getFocusAppPid() {
        return sFocusAppPid;
    }

    public static String getFocusAppPkg() {
        return sFocusAppPkgName;
    }

    public static String getFocusAppActivity() {
        return sFocusAppActivityName;
    }

    public void setFocusAppActivity(String focusAppActivityName) {
        sFocusAppActivityName = focusAppActivityName;
    }

    public static boolean isExitingApp() {
        return sExitingAppState;
    }

    public static void setExitAppStatue(boolean state) {
        sExitingAppState = state;
    }

    public static MotionEvent getMotionEvent() {
        return sMotionEvent;
    }

    public static void setMotionEvent(MotionEvent event) {
        sMotionEvent = event;
    }

    public static int getSystemUiPid() {
        return sSystemUiPid;
    }

    public static int getHiBoardPid() {
        return sHiBoardPid;
    }

    public static int getsGlobalSearchPid() {
        return sGlobalSearchPid;
    }

    public static void setFocusApp(int pid, String focusAppPkgName) {
        sFocusAppPkgName = focusAppPkgName;
        sFocusAppPid = pid;
        if (TextUtils.equals("com.android.systemui", focusAppPkgName)) {
            sSystemUiPid = pid;
        } else if (TextUtils.equals(QoSConstants.PKG_VIVO_HIBOARD, focusAppPkgName)) {
            sHiBoardPid = pid;
        } else if (TextUtils.equals(QoSConstants.PKG_NAME_GLOBAL_SEARCH, focusAppPkgName)) {
            sGlobalSearchPid = pid;
        }
    }

    public static boolean isInterruptState() {
        return sInterruptState;
    }

    public static void setInterruptState(boolean state) {
        sInterruptState = state;
    }

    public static int getWallpaperProcessPid() {
        ProcessInfo processInfo;
        if (sWallpaperProcessPid <= 0 && sWallpaperProcessName != null) {
            List<ProcessInfo> processInfoList = AppManager.getInstance().getProcessInfoListForProcName(sWallpaperProcessName);
            if (!processInfoList.isEmpty() && (processInfo = processInfoList.get(0)) != null) {
                sWallpaperProcessPid = processInfo.mPid;
            }
        }
        return sWallpaperProcessPid;
    }

    public static String getWallpaperProcessName() {
        return sWallpaperProcessName;
    }

    public static void setWallpaper(WallpaperInfo info) {
        try {
            if (info == null) {
                sWallpaperProcessPid = getSystemUiPid();
                sWallpaperProcessName = "com.android.systemui";
            } else {
                ServiceInfo si = info.getServiceInfo();
                if (si != null) {
                    sWallpaperProcessName = si.processName;
                    getWallpaperProcessPid();
                }
            }
        } catch (Exception e) {
        }
    }

    public void initialize(Context context) {
        QoSManager.getInstance().registerScene(2, this);
        QoSManager.getInstance().registerScene(4, this);
        QoSManager.getInstance().registerScene(5, this);
        QoSManager.getInstance().registerScene(6, this);
        QoSManager.getInstance().registerScene(7, this);
        QoSManager.getInstance().registerScene(8, this);
        QoSManager.getInstance().registerScene(9, this);
        QoSManager.getInstance().registerScene(10, this);
        QoSManager.getInstance().registerScene(11, this);
        QoSManager.getInstance().registerScene(12, this);
        QoSManager.getInstance().registerScene(13, this);
        QoSManager.getInstance().registerScene(22, this);
    }

    private void updateRef(int sceneId, boolean begin) {
        Integer refCountInteger = sStatesRef.get(sceneId);
        int refCount = refCountInteger != null ? refCountInteger.intValue() : 0;
        if (begin) {
            sStatesRef.put(sceneId, Integer.valueOf(refCount + 1));
        } else if (refCount > 1) {
            sStatesRef.put(sceneId, Integer.valueOf(refCount - 1));
        } else {
            sStatesRef.remove(sceneId);
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        int sceneId2 = sceneId;
        int sceneMask = 1 << sceneId2;
        if (sceneId2 == 6) {
            if ("record".equals(reason)) {
                sceneId2 = 16;
                sceneMask = 1 << 16;
            }
            updateRef(sceneId2, begin);
            if (begin) {
                this.mStates |= sceneMask;
            } else if (sStatesRef.get(sceneId2) == null) {
                this.mStates &= ~sceneMask;
            }
            return;
        }
        if (sceneId2 == 11 || sceneId2 == 7 || sceneId2 == 3) {
            updateRef(sceneId, begin);
            if (begin) {
                this.mStates |= sceneMask;
                return;
            } else {
                if (sStatesRef.get(sceneId) == null) {
                    this.mStates &= ~sceneMask;
                    return;
                }
                return;
            }
        }
        if (sceneId2 == 8) {
            if (type == 0 && "com.android.camera".equals(pkgName)) {
                if (begin) {
                    this.mStates |= sceneMask;
                    return;
                } else {
                    this.mStates &= ~sceneMask;
                    return;
                }
            }
            return;
        }
        if (sceneId2 == 4) {
            if (SceneConstants.GAME_REASON_SCENE_SWITCH.equals(reason)) {
                if (begin) {
                    this.mStates |= sceneMask;
                    return;
                } else {
                    this.mStates &= ~sceneMask;
                    return;
                }
            }
            if (SceneConstants.GAME_REASON_HANG_UP_SWITCH.equals(reason)) {
                if (begin) {
                    sGameHangUpPid = pid;
                    return;
                } else {
                    sGameHangUpPid = -1;
                    return;
                }
            }
            if (SceneConstants.GAME_REASON_LIVE_GAME.equals(reason)) {
                if (begin) {
                    sGameLivePid = pid;
                    return;
                } else {
                    sGameLivePid = -1;
                    return;
                }
            }
            return;
        }
        if (sceneId2 == 9 && !SceneConstants.SCAN_REASON_SCENE_SWITCH.equals(reason)) {
            return;
        }
        if (begin) {
            this.mStates |= sceneMask;
        } else {
            this.mStates &= ~sceneMask;
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
        if (data != null && sceneId == 17) {
            boolean begin = data.getBoolean("begin");
            int type = data.getInt(QoSConstants.BUNDLE_KEY_START_TYPE);
            int pid = data.getInt("pid");
            if (begin && type == 0) {
                sCurrentInputMethodPid = pid;
            }
        }
    }

    public boolean hasState(int sceneId) {
        int sceneMask = 1 << sceneId;
        return (this.mStates & sceneMask) == sceneMask;
    }

    public boolean isGameHangUp(int pid) {
        return sGameHangUpPid == pid;
    }

    public boolean isGameLiveApp(int pid) {
        return sGameLivePid == pid;
    }

    private static class SceneStateManagerInstance {
        private static final SceneStateManager INSTANCE = new SceneStateManager();

        private SceneStateManagerInstance() {
        }
    }
}
