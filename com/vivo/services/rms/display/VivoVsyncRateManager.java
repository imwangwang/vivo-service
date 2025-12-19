package com.vivo.services.rms.display;

import android.app.ActivityManagerNative;
import android.app.IProcessObserver;
import android.content.Context;
import android.os.Looper;
import com.vivo.common.utils.VLog;
import com.vivo.services.rms.display.VivoVsyncRateManager;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.BiConsumer;

/* loaded from: classes.dex */
public class VivoVsyncRateManager {
    public static final String TAG = "VivoVsyncRateManager";
    private HashMap<Integer, AppRequest> APP_REQUEST_LIST;
    public final PhysicalDisplayManager DISPLAY_MANAGER;
    private TreeSet<Integer> SUPPORTED_REFRESH_RATES;
    private int mFocusPid;
    private IProcessObserver mProcessObserver;

    private VivoVsyncRateManager() {
        this.DISPLAY_MANAGER = PhysicalDisplayManager.getInstance();
        this.APP_REQUEST_LIST = new HashMap<>();
        this.SUPPORTED_REFRESH_RATES = new TreeSet<>();
        this.mFocusPid = 0;
        this.mProcessObserver = new IProcessObserver.Stub() { // from class: com.vivo.services.rms.display.VivoVsyncRateManager.1
            public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities) {
                VLog.d(VivoVsyncRateManager.TAG, "onForegroundActivitiesChanged: pid=" + pid + ", uid=" + uid + ", foregroundActivities=" + foregroundActivities);
                if (VivoVsyncRateManager.this.APP_REQUEST_LIST.containsKey(Integer.valueOf(pid)) && VivoVsyncRateManager.this.APP_REQUEST_LIST.get(Integer.valueOf(pid)) != null) {
                    ((AppRequest) VivoVsyncRateManager.this.APP_REQUEST_LIST.get(Integer.valueOf(pid))).handleForgroundAppChanged(foregroundActivities);
                }
            }

            public void onProcessDied(int pid, int uid) {
                if (VivoVsyncRateManager.this.APP_REQUEST_LIST.containsKey(Integer.valueOf(pid)) && VivoVsyncRateManager.this.APP_REQUEST_LIST.get(Integer.valueOf(pid)) != null) {
                    ((AppRequest) VivoVsyncRateManager.this.APP_REQUEST_LIST.get(Integer.valueOf(pid))).release();
                    VivoVsyncRateManager.this.APP_REQUEST_LIST.remove(Integer.valueOf(pid));
                }
            }

            public void onForegroundServicesChanged(int pid, int uid, int serviceTypes) {
            }

            public void onProcessStarted(int pid, int processUid, int packageUid, String packageName, String processName) {
            }
        };
        registerProcessObserver();
    }

    private static class Instance {
        private static final VivoVsyncRateManager INSTANCE = new VivoVsyncRateManager();

        private Instance() {
        }
    }

    public static VivoVsyncRateManager getInstance() {
        return Instance.INSTANCE;
    }

    public void initialize(Context context, Looper looper) {
    }

    public int setVivoFrameRate(int pid, int fps, String reason, int flags) {
        int displayfps = getSupportedDisplayFps(fps);
        if (displayfps == -1) {
            VLog.d(TAG, "setVivoFrameRate faild: fps[" + fps + "], reason[" + reason + "], flags[" + flags + "], pid[" + pid + "]");
            return -1;
        }
        VLog.d(TAG, "setVivoFrameRate: fps[" + fps + "], reason[" + reason + "], flags[" + flags + "], pid[" + pid + "]");
        AppRequest appRequest = this.APP_REQUEST_LIST.get(Integer.valueOf(pid));
        if (appRequest == null) {
            appRequest = new AppRequest(pid, fps, displayfps, reason, flags);
            this.APP_REQUEST_LIST.put(Integer.valueOf(pid), appRequest);
        } else {
            int oldAppFps = appRequest.appFps;
            appRequest.update(fps, displayfps, reason, flags);
            if (appRequest.hasLowRefreshRateRequest() && oldAppFps < 60 && fps == 60) {
                appRequest.acquire();
            }
        }
        if (fps > 60 || fps == 0) {
            appRequest.acquire();
            return 1;
        }
        return 1;
    }

    public void onUserTouchEvent(boolean isUserTouching) {
        for (Map.Entry<Integer, AppRequest> entry : this.APP_REQUEST_LIST.entrySet()) {
            if (this.mFocusPid == entry.getKey().intValue()) {
                entry.getValue().onUserTouchEvent(isUserTouching);
            }
        }
    }

    private int getSupportedDisplayFps(int infps) {
        PhysicalDisplay display = this.DISPLAY_MANAGER.getPhysicalDisplay(0);
        TreeSet<Integer> supportedRefreshRates = new TreeSet<>(display.getSupportedRefreshRates());
        if (infps == 0) {
            return 0;
        }
        Iterator<Integer> it = supportedRefreshRates.iterator();
        while (it.hasNext()) {
            int fps = it.next().intValue();
            if (!GlobalConfigs.isPrivateFps(fps)) {
                VLog.d(TAG, "supportedRefreshRates: fps[" + fps + "], infps[" + infps + "]");
                if (fps % infps == 0) {
                    return fps;
                }
            }
        }
        return -1;
    }

    public void setFocusLocked(int pid, boolean focus) {
        if (focus && this.mFocusPid != pid) {
            if (this.APP_REQUEST_LIST.containsKey(Integer.valueOf(this.mFocusPid)) && this.APP_REQUEST_LIST.get(Integer.valueOf(pid)) != null) {
                VLog.d(TAG, "setFocusLocked pid[" + pid + "]");
                this.APP_REQUEST_LIST.get(Integer.valueOf(this.mFocusPid)).acquire();
            }
            this.mFocusPid = pid;
        }
    }

    public void dump(final PrintWriter pw) {
        this.APP_REQUEST_LIST.forEach(new BiConsumer() { // from class: com.vivo.services.rms.display.VivoVsyncRateManager$$ExternalSyntheticLambda0
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                pw.println(((VivoVsyncRateManager.AppRequest) obj2).toString());
            }
        });
    }

    public void registerProcessObserver() {
        try {
            ActivityManagerNative.getDefault().registerProcessObserver(this.mProcessObserver);
        } catch (Exception e) {
            VLog.e(TAG, "error registerProcessObserver " + e);
        }
    }

    public class AppRequest {
        public int appFps;
        public int displayFps;
        public int flags;
        public int pid;
        public String reason;
        public long requestHandle = -1;
        public boolean forground = true;
        public boolean hasLowFps = false;

        public AppRequest(int pid, int appFps, int displayfps, String reason, int flags) {
            this.pid = pid;
            this.appFps = appFps;
            this.reason = reason;
            this.flags = flags;
            this.displayFps = displayfps;
        }

        public void update(int appFps, int displayfps, String reason, int flags) {
            this.appFps = appFps;
            this.reason = reason;
            this.flags = flags;
            this.displayFps = displayfps;
        }

        public void onUserTouchEvent(boolean isUserTouching) {
            if (!this.forground) {
                return;
            }
            VLog.d(VivoVsyncRateManager.TAG, "onUserTouchEvent[" + isUserTouching + "], pid[" + this.pid + "]");
            if (isUserTouching) {
                if (isLowRefreshRate()) {
                    release();
                    return;
                }
                return;
            }
            acquire();
        }

        public void acquire() {
            release();
            if (this.appFps == 0 || !this.forground) {
                return;
            }
            int arg1 = 0;
            int flags = 0;
            if (this.appFps < 60) {
                arg1 = this.appFps & 255;
                flags = 131072;
            }
            this.requestHandle = RefreshRateAdjuster.getInstance().acquireRefreshRate(SceneManager.APP_REQUEST_SCENE, String.format("setVivoVsyncRate", new Object[0]), -1, 0, this.displayFps, 0, 0, 0, 20, 0, 0, this.pid, flags, arg1, 0);
            this.hasLowFps = this.appFps < 60;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void release() {
            if (this.requestHandle != -1) {
                RefreshRateAdjuster.getInstance().releaseRefreshRate(this.requestHandle);
            }
            this.hasLowFps = false;
            this.requestHandle = -1L;
        }

        public boolean hasLowRefreshRateRequest() {
            return this.hasLowFps && this.requestHandle != -1;
        }

        public boolean isLowRefreshRate() {
            return this.appFps != 0 && this.appFps <= 60;
        }

        public void handleForgroundAppChanged(boolean foregroundActivities) {
            VLog.d(VivoVsyncRateManager.TAG, "handleForgroundAppChanged foregroundActivities[" + foregroundActivities + "], pid[" + this.pid + "]");
            this.forground = foregroundActivities;
            if (foregroundActivities) {
                if (!isLowRefreshRate()) {
                    acquire();
                    return;
                }
                return;
            }
            release();
        }

        public String toString() {
            return "{pid=" + this.pid + ",requestHandle=" + this.requestHandle + ",appFps=" + this.appFps + ",displayFps=" + this.displayFps + ",reason=" + this.reason + ",flags=" + this.flags + "}";
        }
    }
}
