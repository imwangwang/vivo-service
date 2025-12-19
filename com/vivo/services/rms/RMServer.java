package com.vivo.services.rms;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Binder;
import android.os.Bundle;
import android.os.Debug;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Process;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import com.vivo.common.utils.VLog;
import com.vivo.services.freezer.FreezerManager;
import com.vivo.services.proxy.ProxyConfigs;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.appmng.WorkingState;
import com.vivo.services.rms.appmng.oom.OomManager;
import com.vivo.services.rms.cgrp.BinderGroupController;
import com.vivo.services.rms.cgrp.CgrpUtils;
import com.vivo.services.rms.display.PromotionSettings;
import com.vivo.services.rms.display.RefreshRateAdjuster;
import com.vivo.services.rms.display.VivoVsyncRateManager;
import com.vivo.services.rms.freezer.AppQuickFreezer;
import com.vivo.services.rms.sdk.RMNative;
import com.vivo.services.rms.sdk.args.Args;
import com.vivo.statistics.sdk.ArgPack;
import com.vivo.statistics.sdk.perf.PerfDataReporter;
import java.io.BufferedReader;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes.dex */
public class RMServer extends RMNative {
    public static final String TAG = "rms";
    private static RMServer sServer;
    private Context mContext;
    private EventNotifier mEventNotifier;
    private Looper mLooper;

    public static RMServer getInstance() {
        return sServer;
    }

    public static void publish(Context context) {
        if (sServer == null) {
            sServer = new RMServer(context);
        }
        try {
            ServiceManager.addService("rms", sServer);
        } catch (Exception e) {
            VLog.e("rms", "RMServer addService fail");
        }
    }

    private RMServer(Context context) {
        this.mContext = context;
        HandlerThread thread = new HandlerThread("rms");
        thread.start();
        this.mLooper = thread.getLooper();
        this.mEventNotifier = new EventNotifier(context, this.mLooper);
        SystemProperties.set("sys.rms.is_supported", "true");
    }

    public EventNotifier getEventNotifier() {
        return this.mEventNotifier;
    }

    public boolean isReady() {
        if (this.mEventNotifier != null) {
            return this.mEventNotifier.isServiceConnected();
        }
        return false;
    }

    public Context getContext() {
        return this.mContext;
    }

    public void postProcessEvent(int event, Args args) {
        this.mEventNotifier.postProcessEvent(event, args);
    }

    public void postSystemEvent(int event, Args args) {
        this.mEventNotifier.postSystemEvent(event, args);
    }

    public void onPackageFreezeStateChanged(boolean frozen, String pkgName, int uid, int[] pids, int curOwnerFlag, int lastOwnerFlag, long stateChangedUpTime, long duration, String reason) {
        this.mEventNotifier.onPackageFreezeStateChanged(frozen, pkgName, uid, pids, curOwnerFlag, lastOwnerFlag, stateChangedUpTime, duration, reason);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void setAppList(String typeName, ArrayList<String> appList) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void killProcess(int[] pids, int[] curAdjs, String reason, boolean secure) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        RMAms.getInstance().killProcess(pids, curAdjs, reason, secure);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void stopPackage(String pkg, int userId, String reason) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        RMAms.getInstance().stopPackage(pkg, userId, reason);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean writeSysFs(ArrayList<String> fileNames, ArrayList<String> values) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        if (!SysFsModifier.modify(fileNames, values)) {
            SysFsModifier.restore(fileNames);
            return false;
        }
        return true;
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean restoreSysFs(ArrayList<String> fileNames) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        SysFsModifier.restore(fileNames);
        return true;
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public int getPss(int pid) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        return (int) Debug.getPss(pid, null, null);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean setBundle(String name, Bundle bundle) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        return Config.setBundle(name, bundle);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public Bundle getBundle(String name) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        return Config.getBundle(name);
    }

    @Override // android.os.Binder
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) throws Throwable {
        if (args.length >= 1) {
            String[] args2 = new String[args.length - 1];
            for (int i = 1; i < args.length; i++) {
                args2[i - 1] = args[i];
            }
            if ("--native".equalsIgnoreCase(args[0])) {
                AppManager.getInstance().dump(pw);
                return;
            }
            if ("--preloadn".equals(args[0])) {
                PreloadedAppRecordMgr.getInstance().dump(pw);
                return;
            }
            if ("--proxy".equals(args[0])) {
                ProxyConfigs.dump(pw, args2);
                return;
            }
            if ("--binder-group".equals(args[0])) {
                BinderGroupController.getInstance().dump(pw, args2);
                return;
            }
            if ("--vspa-configs".equals(args[0])) {
                VspaConfigs.dump(pw, args2);
                return;
            }
            if ("--cgrp-configs".equals(args[0])) {
                CgrpUtils.dump(pw, args2);
                return;
            }
            if ("--display".equals(args[0])) {
                RefreshRateAdjuster.getInstance().dump(pw, args2);
                return;
            }
            if ("--quickfreezer".equals(args[0])) {
                AppQuickFreezer.getInstance().dump(pw, args2);
                return;
            }
            if ("--freezer".equals(args[0])) {
                FreezerManager.getInstance().dump(this.mContext, pw, args2);
                return;
            }
            if ("--oom".equals(args[0])) {
                OomManager.getInstance().dump(pw);
                return;
            } else if ("--promotion-settings".equals(args[0])) {
                PromotionSettings.dump(pw, args2);
                return;
            } else if ("--perf-data".equals(args[0])) {
                PerfDataReporter.getInstance().dump(pw, args2);
                return;
            }
        }
        this.mEventNotifier.postDump(fd, pw, args);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean readProcFile(String file, int[] format, String[] outStrings, long[] outLongs, float[] outFloats) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        boolean ret = Process.readProcFile(file, format, outStrings, outLongs, outFloats);
        return ret;
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean writePath(String path, String value) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        PrintWriter pw = null;
        boolean result = false;
        try {
            try {
                pw = new PrintWriter(new FileOutputStream(path));
                pw.write(value);
                result = true;
            } catch (Exception e) {
                VLog.e("rms", String.format("writeFile fail %s %s", path, e.toString()));
                if (pw != null) {
                }
            }
            pw.close();
            return result;
        } catch (Throwable th) {
            if (pw != null) {
                pw.close();
            }
            throw th;
        }
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public ArrayList<String> readPath(String path, int bufferSize) throws Exception {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        BufferedReader reader = null;
        ArrayList<String> result = null;
        try {
            try {
                reader = new BufferedReader(new FileReader(path), bufferSize);
                while (true) {
                    String line = reader.readLine();
                    if (line == null) {
                        break;
                    }
                    if (result == null) {
                        result = new ArrayList<>();
                    }
                    result.add(line);
                }
            } catch (Exception e) {
                VLog.d("rms", "readPath e = " + e.getMessage());
            }
            return result;
        } finally {
            closeQuietly(reader);
        }
    }

    private static void closeQuietly(AutoCloseable closeable) throws Exception {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (RuntimeException rethrown) {
                throw rethrown;
            } catch (Exception e) {
            }
        }
    }

    public void startRms() {
        this.mEventNotifier.startRms();
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public int startProcess(int userId, String pkg, String proc, String reason, boolean keepQuiet, long delay) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        if (reason == null || reason.length() <= 0) {
            reason = "by " + Binder.getCallingPid();
        }
        return RMAms.getInstance().startProcess(userId, pkg, proc, reason, keepQuiet, delay);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean needKeepQuiet(int pid, int uid, int flag) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        return PreloadedAppRecordMgr.getInstance().needKeepQuiet(pid, uid, flag);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean needKeepQuiet(String pkgName, int userId, int uid, int flag) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        return PreloadedAppRecordMgr.getInstance().needKeepQuiet(pkgName, userId, uid, flag);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void setNeedKeepQuiet(int pid, int uid, boolean keepQuiet) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        PreloadedAppRecordMgr.getInstance().setNeedKeepQuiet(pid, uid, keepQuiet);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void setNeedKeepQuiet(String pkgName, int userId, int uid, boolean keepQuiet) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        PreloadedAppRecordMgr.getInstance().setNeedKeepQuiet(pkgName, userId, uid, keepQuiet);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void proxyApp(List<String> pkgList, int userId, int flags, boolean proxy, String module) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        ProxyConfigs.proxyApp(pkgList, userId, flags, proxy, module);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public ActivityManager.RunningAppProcessInfo getRunningAppProcesses(int pid) throws RemoteException {
        ProcessInfo app = AppManager.getInstance().getProcessInfo(pid);
        ActivityManager.RunningAppProcessInfo currApp = new ActivityManager.RunningAppProcessInfo();
        if (app != null && app.mPid != -1) {
            currApp.pid = app.mPid;
            currApp.processName = app.mProcName;
            currApp.pkgList = AppManager.getInstance().getPackageList(app);
            currApp.uid = app.mUid;
            currApp.flags = app.mPkgFlags;
        }
        return currApp;
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean isBroadcastRegistered(String pkgName, int userId, String action, int flags) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        return RMAms.getInstance().isBroadcastRegistered(pkgName, userId, action, flags);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public ArgPack exeAppCmd(int pid, int cmd, ArgPack argPack) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        ArgPack result = AppCmdExecutor.exeAppCmd(pid, cmd, argPack);
        if (result == null) {
            return new ArgPack(new Object[]{false});
        }
        return result;
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public Debug.MemoryInfo[] getProcessMemoryInfo(int[] pids, boolean cached) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        return RMAms.getInstance().getProcessMemoryInfo(pids, cached);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void notifyWorkingState(String pkgName, int uid, int mask, boolean state) throws RemoteException {
        WorkingState.notifyWorkingState(pkgName, uid, mask, state);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void acquireRefreshRate(long handle, String sceneName, String reason, int fps, int priority, int duration, int caller, int client, int states, boolean dfps, int extra) throws RemoteException {
        RefreshRateAdjuster.getInstance().acquireRefreshRate(handle, sceneName, reason, fps, priority, duration, caller, client, states, dfps, extra);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void acquireRefreshRate(long handle, String sceneName, String reason, int reqDisplay, int reqResolution, int reqFps, int reqDFps, int reqConfigBits, int reqStates, int priority, int duration, int caller, int client, int flags, int arg1, int arg2) throws RemoteException {
        RefreshRateAdjuster.getInstance().acquireRefreshRate(handle, sceneName, reason, reqDisplay, reqResolution, reqFps, reqDFps, reqConfigBits, reqStates, priority, duration, caller, client, flags, arg1, arg2);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void releaseRefreshRate(int caller, long handle) throws RemoteException {
        RefreshRateAdjuster.getInstance().releaseRefreshRate(caller, handle);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean createRefreshRateScene(String name, int priority, boolean powerFirst) throws RemoteException {
        return RefreshRateAdjuster.getInstance().createScene(name, priority, powerFirst);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public float getActiveRefreshRate() throws RemoteException {
        return RefreshRateAdjuster.getInstance().getActiveRefreshRate();
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean freeze(int[] uids, String[] pkgNames, String reason) throws RemoteException {
        return AppQuickFreezer.getInstance().requestFreeze(uids, pkgNames, reason);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public boolean thaw(int[] uids, String[] pkgNames, String reason) throws RemoteException {
        return AppQuickFreezer.getInstance().requestThaw(uids, pkgNames, reason);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public int checkFrozenOwner(int uid, String pkgName) throws RemoteException {
        return AppQuickFreezer.getInstance().checkFronzenOwner(uid, pkgName);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public int getFixedRefreshRateConfigBits(int fps, int hop) {
        return RefreshRateAdjuster.getInstance().getFixedRefreshRateConfigBits(fps, hop);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void registerRmsSceneType(long typeMix) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        RmsSceneProxy.getInstance().registerRmsSceneType(typeMix);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public void updateAmsPolicySKipPackages(int[] policies, ArrayList<ArrayList<String>> packages) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        RmsKillingSkipServer.getInstance().updateAmsPolicySKipPackages(policies, packages);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public Bundle getDexFilterInfo(String[] pkgNames) throws RemoteException {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Permission Denial callingUid=" + Binder.getCallingUid());
        }
        return BenchMarkModeManager.getInstance().getDexFilterInfo(pkgNames);
    }

    @Override // com.vivo.services.rms.sdk.IRM
    public int setVivoFrameRate(int pid, int frameRate, String reason, int frameRateFlags) throws RemoteException {
        return VivoVsyncRateManager.getInstance().setVivoFrameRate(pid, frameRate, reason, frameRateFlags);
    }
}
