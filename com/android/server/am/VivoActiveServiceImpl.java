package com.android.server.am;

import android.app.IApplicationThread;
import android.app.admin.DevicePolicyManager;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.os.IBinder;
import com.android.server.power.stats.StoreUtils;
import com.vivo.services.proxy.game.GameSceneProxyManager;
import com.vivo.services.rms.sp.SpManagerImpl;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoActiveServiceImpl implements IVivoActiveService {
    private static final int MAX_NUM_CONNECTIONRECORD = 1000;
    static final String TAG = "VivoActiveServiceImpl";
    private DevicePolicyManager dpm;
    private ActiveServices mActiveService;
    private AmsDataManager mAmsDataManager;
    ProcessRecord mCallerApp;
    boolean isCustomType = false;
    private List<String> mWhiteServiceList = new ArrayList();
    int mCallingUidFilter = 0;
    int mCallingPidFilter = 0;
    final ArrayList<String> BGSTART_ALLOWED_PACKAGE = new ArrayList<String>() { // from class: com.android.server.am.VivoActiveServiceImpl.1
        {
            add("com.vivo.xspace");
            add("com.vivo.abe");
            add("com.vivo.pushservice");
            add("com.LogiaGroup.LogiaDeck");
            add("com.vivo.sps");
            add("com.bbk.launcher2");
        }
    };
    final ArrayList<String> BGSTART_ALLOWED_ACTION = new ArrayList<String>() { // from class: com.android.server.am.VivoActiveServiceImpl.2
        {
            add("com.vivo.pushservice.action.RECEIVE");
        }
    };

    public VivoActiveServiceImpl(ActiveServices activeService) {
        if (activeService == null) {
            VSlog.i(TAG, "container is " + activeService);
        }
        this.mActiveService = activeService;
        this.mAmsDataManager = AmsDataManager.getInstance();
        GameSceneProxyManager.initialize(this);
    }

    public void dummy() {
        VSlog.i(TAG, "dummy, this=" + this);
    }

    public void setCallerApp(ProcessRecord callerApp) {
        this.mCallerApp = callerApp;
    }

    public ProcessRecord getCallerApp() {
        return this.mCallerApp;
    }

    public void setCallingPidFilter(int callingPidFilter) {
        this.mCallingPidFilter = callingPidFilter;
    }

    public void setCallingUidFilter(int callingUidFilter) {
        this.mCallingUidFilter = callingUidFilter;
    }

    public int getCallingPidFilter() {
        return this.mCallingPidFilter;
    }

    public int getCallingUidFilter() {
        return this.mCallingUidFilter;
    }

    public boolean isBgStartAllowLocked(String callingPackage, IApplicationThread caller, ServiceRecord r) {
        ProcessRecord callerApp;
        boolean bgstart_allowed = false;
        if (callingPackage != null && this.BGSTART_ALLOWED_PACKAGE.contains(callingPackage) && (callerApp = this.mActiveService.mAm.getRecordForAppLOSP(caller)) != null) {
            boolean isSystemApp = (callerApp.info.flags & 129) != 0;
            if (isSystemApp && r != null) {
                bgstart_allowed = true;
                r.bgStartAllowed = true;
            }
        }
        if (r != null && this.mActiveService.mAm.isBgStartAllowed(r.packageName)) {
            bgstart_allowed = true;
            r.bgStartAllowed = true;
        }
        if (this.isCustomType && r != null && this.mWhiteServiceList != null && this.mWhiteServiceList.contains(r.packageName)) {
            r.bgStartAllowed = true;
            return true;
        }
        return bgstart_allowed;
    }

    public void addServiceStartToHistory(ServiceRecord r, Intent service, ProcessRecord callerApp) {
        this.mAmsDataManager.addServiceStartToHistory(r, service, callerApp);
    }

    public void addServiceBindToHistory(ServiceRecord r, Intent service, ProcessRecord callerApp) {
        this.mAmsDataManager.addServiceBindToHistory(r, service, callerApp);
    }

    public void systemServicesReady() {
    }

    public void restartServices(ProcessRecord app, final ServiceRecord sr) {
        if (SpManagerImpl.getInstance().isSuperSystemProcess(app.processName, app.uid) && !SpManagerImpl.getInstance().canStartOnSuperProcess(sr.packageName, sr.appInfo.uid)) {
            app.mServices.stopService(sr);
            app.mServices.updateBoundClientUids();
            if ("com.sp.sdk.PERSISTENT_SERVICE".equals(sr.intent.getIntent().getAction())) {
                for (int index = this.mActiveService.mAm.mApplicationInSps.size() - 1; index >= 0; index--) {
                    final ApplicationInfo appInfo = (ApplicationInfo) this.mActiveService.mAm.mApplicationInSps.get(index);
                    if (appInfo.packageName.equals(sr.packageName)) {
                        this.mActiveService.mAm.mApplicationInSps.remove(appInfo);
                        this.mActiveService.mAm.mHandler.post(new Runnable() { // from class: com.android.server.am.VivoActiveServiceImpl.3
                            @Override // java.lang.Runnable
                            public void run() {
                                VivoActiveServiceImpl.this.mActiveService.mAm.addAppLocked(appInfo, (String) null, false, (String) null, 2);
                            }
                        });
                        return;
                    }
                }
            }
            this.mActiveService.mAm.mHandler.post(new Runnable() { // from class: com.android.server.am.VivoActiveServiceImpl.4
                @Override // java.lang.Runnable
                public void run() {
                    Intent intent = (Intent) sr.intent.getIntent().clone();
                    try {
                        VivoActiveServiceImpl.this.mActiveService.mAm.mContext.startService(intent);
                    } catch (Exception ex) {
                        VSlog.w(VivoActiveServiceImpl.TAG, "restartServices sps exp intent:" + intent, ex);
                    }
                }
            });
        }
    }

    public boolean isTooManyConnectionRecord(ServiceRecord r, IBinder binder) {
        ArrayList<ConnectionRecord> clist;
        if (!this.mActiveService.mAm.isServiceOptEnabled()) {
            VSlog.w(TAG, "Service opt is disabled, just return...");
            return false;
        }
        if (r != null && binder != null) {
            ArrayList<ConnectionRecord> clist2 = (ArrayList) r.getConnections().get(binder);
            VSlog.i(TAG, "check service:" + r + ",binder:" + binder + ",size:" + (clist2 != null ? clist2.size() : 0));
            if (clist2 != null && clist2.size() >= 1000) {
                if (r.packageName != null && r.packageName.startsWith("com.google")) {
                    VSlog.w(TAG, "Too Many gms ConnectionRecord:" + r);
                    return false;
                }
                VSlog.e(TAG, "Too Many ConnectionRecord:" + r);
                return true;
            }
        }
        if (r == null || binder == null || (clist = (ArrayList) this.mActiveService.mServiceConnections.get(binder)) == null || clist.size() < 1500) {
            return false;
        }
        if (r.packageName != null && r.packageName.startsWith("com.google")) {
            VSlog.w(TAG, "Too Many total gms ConnectionRecord:" + r);
            return false;
        }
        VSlog.e(TAG, "Too Many total ConnectionRecord:" + r);
        return true;
    }

    public void proxyServiceInGameSceneLocked(long now, ServiceRecord r) {
        if (r.app != null || r.restartDelay == 0 || r.restartDelay == StoreUtils.MILLIS_PER_HOUR || GameSceneProxyManager.isServiceAllowRestartLocked(r.appInfo.packageName, r.processName, r.shortInstanceName)) {
            return;
        }
        r.restartDelay = StoreUtils.MILLIS_PER_HOUR;
        r.nextRestartTime = r.restartDelay + now;
    }

    public void rescheduleServiceProxyedByGameScene() {
        if (this.mActiveService == null) {
            return;
        }
        ActivityManagerService activityManagerService = this.mActiveService.mAm;
        ActivityManagerService.boostPriorityForLockedSection();
        synchronized (activityManagerService) {
            try {
                for (int i = this.mActiveService.mRestartingServices.size() - 1; i >= 0; i--) {
                    ServiceRecord r = (ServiceRecord) this.mActiveService.mRestartingServices.get(i);
                    if (r.restartDelay == StoreUtils.MILLIS_PER_HOUR) {
                        r.resetRestartCounter();
                        this.mActiveService.scheduleServiceRestartLocked(r, true);
                    }
                }
            } catch (Throwable th) {
                ActivityManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        ActivityManagerService.resetPriorityAfterLockedSection();
    }

    public void dumpServiceProxyedByGameScene(PrintWriter pw) {
        if (this.mActiveService == null) {
            return;
        }
        ActivityManagerService activityManagerService = this.mActiveService.mAm;
        ActivityManagerService.boostPriorityForLockedSection();
        synchronized (activityManagerService) {
            try {
                pw.println("\tServiceDelayedByGameScene:");
                for (int i = this.mActiveService.mRestartingServices.size() - 1; i >= 0; i--) {
                    ServiceRecord r = (ServiceRecord) this.mActiveService.mRestartingServices.get(i);
                    if (r.restartDelay == StoreUtils.MILLIS_PER_HOUR) {
                        pw.print("\t\t");
                        pw.println(r);
                    }
                }
            } catch (Throwable th) {
                ActivityManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        ActivityManagerService.resetPriorityAfterLockedSection();
    }
}
