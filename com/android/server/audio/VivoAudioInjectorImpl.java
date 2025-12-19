package com.android.server.audio;

import android.app.ActivityManagerNative;
import android.app.IProcessObserver;
import android.util.Log;
import com.android.server.wm.WindowState;
import com.vivo.vivoaudiopolicy.VivoAudioPolicyManager;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;

/* loaded from: classes.dex */
public class VivoAudioInjectorImpl implements IVivoAudioInjector {
    private static VivoAudioInjectorImpl INSTANCE = null;
    private static final String TAG = "VivoAudioInjectorImpl";
    private final HashMap<Integer, winStatus> mAppWinStatus = new HashMap<>();
    private final HashMap<Integer, notiStatus> mAppNotiStatus = new HashMap<>();
    private VivoAudioInjectorCallback mVivoAudioInjectorCallback = null;
    private IProcessObserver mProcessObserver = new IProcessObserver.Stub() { // from class: com.android.server.audio.VivoAudioInjectorImpl.1
        public void onForegroundActivitiesChanged(int pid, int uid, boolean foreground) {
            if (uid < 10000) {
                return;
            }
            synchronized (VivoAudioInjectorImpl.this.mAppWinStatus) {
            }
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes) {
            if (uid < 10000) {
                return;
            }
            synchronized (VivoAudioInjectorImpl.this.mAppWinStatus) {
            }
        }

        public void onProcessDied(int pid, int uid) {
            if (uid < 10000) {
                return;
            }
            synchronized (VivoAudioInjectorImpl.this.mAppWinStatus) {
                if (VivoAudioPolicyManager.getInstance() != null) {
                    VivoAudioPolicyManager.getInstance().recordWindowsShownEvent("onProcessDied", uid, pid, false);
                }
            }
            synchronized (VivoAudioInjectorImpl.this.mAppNotiStatus) {
                if (VivoAudioPolicyManager.getInstance() != null) {
                    VivoAudioPolicyManager.getInstance().notifyNotificationEvent(pid, false, false, uid, "onProcessDied", false);
                }
            }
        }

        public void onProcessStarted(int pid, int processUid, int packageUid, String packageName, String processName) {
        }
    };

    private VivoAudioInjectorImpl() {
        registerProcessObserver();
        initVivoAudioInjectorCallback();
    }

    public void registerProcessObserver() {
        try {
            ActivityManagerNative.getDefault().registerProcessObserver(this.mProcessObserver);
        } catch (Exception e) {
            Log.e(TAG, "error registerProcessObserver " + e);
        }
    }

    public static synchronized VivoAudioInjectorImpl getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new VivoAudioInjectorImpl();
        }
        return INSTANCE;
    }

    public void notifyWindowsEvent(String pkgName, WindowState ws, int pid, int uid, boolean shown) {
        boolean hasShown;
        if (uid < 10000) {
            return;
        }
        initVivoAudioInjectorCallback();
        if (VivoAudioPolicyManager.getInstance() != null) {
            VivoAudioPolicyManager.getInstance().notifyWindowsEvent(pkgName, ws.hashCode(), pid, uid, shown);
        }
        synchronized (this.mAppWinStatus) {
            winStatus appStatus = this.mAppWinStatus.get(Integer.valueOf(uid));
            int wsHashV = ws.hashCode();
            if (appStatus == null) {
                if (shown) {
                    winStatus appStatus2 = new winStatus(uid, pkgName);
                    this.mAppWinStatus.put(Integer.valueOf(uid), appStatus2);
                    appStatus2.addWinState(wsHashV);
                    hasShown = true;
                } else {
                    hasShown = false;
                }
            } else if (shown) {
                appStatus.addWinState(wsHashV);
                hasShown = true;
            } else {
                appStatus.rmWinState(wsHashV);
                if (appStatus.appWinStatus.size() > 0) {
                    hasShown = true;
                } else {
                    hasShown = false;
                    this.mAppWinStatus.remove(Integer.valueOf(uid));
                }
            }
            if (VivoAudioPolicyManager.getInstance() != null) {
                VivoAudioPolicyManager.getInstance().recordWindowsShownEvent(pkgName, uid, pid, hasShown);
            }
        }
    }

    public void notifyNotificationEvent(int id, boolean enque, boolean post, int pid, int uid, String pkgName) throws Throwable {
        boolean hasNotified;
        if (uid < 10000) {
            return;
        }
        initVivoAudioInjectorCallback();
        synchronized (this.mAppNotiStatus) {
            try {
                try {
                    notiStatus appStatus = this.mAppNotiStatus.get(Integer.valueOf(uid));
                    if (appStatus == null) {
                        if (enque && post) {
                            notiStatus appStatus2 = new notiStatus(uid, pkgName);
                            this.mAppNotiStatus.put(Integer.valueOf(uid), appStatus2);
                            appStatus2.addIdState(id);
                            hasNotified = true;
                        } else {
                            hasNotified = false;
                        }
                    } else if (enque && post) {
                        appStatus.addIdState(id);
                        hasNotified = true;
                    } else {
                        appStatus.rmIdState(id);
                        if (appStatus.appNotiIdStatus.size() > 0) {
                            hasNotified = true;
                        } else {
                            this.mAppNotiStatus.remove(Integer.valueOf(uid));
                            hasNotified = false;
                        }
                    }
                    if (VivoAudioPolicyManager.getInstance() != null) {
                        VivoAudioPolicyManager.getInstance().notifyNotificationEvent(pid, enque, post, uid, pkgName, hasNotified);
                    }
                } catch (Throwable th) {
                    th = th;
                    throw th;
                }
            } catch (Throwable th2) {
                th = th2;
                throw th;
            }
        }
    }

    public boolean checkNotificationShownState(int pid, int uid, String pkgName) {
        boolean ret = false;
        synchronized (this.mAppNotiStatus) {
            notiStatus appStatus = this.mAppNotiStatus.get(Integer.valueOf(uid));
            if (appStatus != null) {
                if (appStatus.appNotiIdStatus.size() > 0) {
                    ret = true;
                }
            } else {
                Iterator iterator = this.mAppNotiStatus.entrySet().iterator();
                while (true) {
                    if (!iterator.hasNext()) {
                        break;
                    }
                    Map.Entry<Integer, notiStatus> entry = iterator.next();
                    notiStatus tempnotiStatus = entry.getValue();
                    if (pkgName != null) {
                        if (pkgName.length() > tempnotiStatus.appName.length()) {
                            if (pkgName.startsWith(tempnotiStatus.appName)) {
                                ret = true;
                                break;
                            }
                        } else if (tempnotiStatus.appName.startsWith(pkgName)) {
                            ret = true;
                            break;
                        }
                    }
                }
            }
        }
        Log.i(TAG, "checkNotificationShownState pid:" + pid + ",uid:" + uid + ",pkgName:" + pkgName + ",ret:" + ret);
        return ret;
    }

    public boolean checkWindowsShownState(int pid, int uid, String pkgName) {
        boolean ret = false;
        synchronized (this.mAppWinStatus) {
            winStatus appStatus = this.mAppWinStatus.get(Integer.valueOf(uid));
            if (appStatus != null) {
                if (appStatus.appWinStatus.size() > 0) {
                    ret = true;
                }
            } else {
                Iterator iterator = this.mAppWinStatus.entrySet().iterator();
                while (true) {
                    if (!iterator.hasNext()) {
                        break;
                    }
                    Map.Entry<Integer, winStatus> entry = iterator.next();
                    winStatus tempWinStatus = entry.getValue();
                    if (pkgName != null) {
                        if (pkgName.length() > tempWinStatus.appName.length()) {
                            if (pkgName.startsWith(tempWinStatus.appName)) {
                                ret = true;
                                break;
                            }
                        } else if (tempWinStatus.appName.startsWith(pkgName)) {
                            ret = true;
                            break;
                        }
                    }
                }
            }
        }
        Log.i(TAG, "checkWindowsShownState pid:" + pid + ",uid:" + uid + ",pkgName:" + pkgName + ",ret:" + ret);
        return ret;
    }

    private class winStatus {
        private String appName;
        private int appUid;
        private HashSet<Integer> appWinStatus = new HashSet<>();
        private HashSet<Integer> appPids = new HashSet<>();

        public winStatus(int uid, String name) {
            this.appUid = uid;
            this.appName = name;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void addWinState(int wsHashV) {
            this.appWinStatus.add(Integer.valueOf(wsHashV));
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void rmWinState(int wsHashV) {
            this.appWinStatus.remove(Integer.valueOf(wsHashV));
        }
    }

    private class notiStatus {
        private String appName;
        private HashSet<Integer> appNotiIdStatus = new HashSet<>();
        private int appUid;

        public notiStatus(int uid, String name) {
            this.appUid = uid;
            this.appName = name;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void addIdState(int notiId) {
            this.appNotiIdStatus.add(Integer.valueOf(notiId));
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void rmIdState(int notiId) {
            this.appNotiIdStatus.remove(Integer.valueOf(notiId));
        }
    }

    public class VivoAudioInjectorCallback implements VivoAudioPolicyManager.VivoAudioInjectorListener {
        public VivoAudioInjectorCallback() {
        }

        public boolean onCheckNotificationShownState(int pid, int uid, String pkgName) {
            return VivoAudioInjectorImpl.this.checkNotificationShownState(pid, uid, pkgName);
        }

        public boolean onCheckWindowsShownState(int pid, int uid, String pkgName) {
            return VivoAudioInjectorImpl.this.checkWindowsShownState(pid, uid, pkgName);
        }
    }

    public void initVivoAudioInjectorCallback() {
        if (VivoAudioPolicyManager.getInstance() != null) {
            this.mVivoAudioInjectorCallback = new VivoAudioInjectorCallback();
            VivoAudioPolicyManager.getInstance().setVivoAudioInjectorListener(this.mVivoAudioInjectorCallback);
        }
    }
}
