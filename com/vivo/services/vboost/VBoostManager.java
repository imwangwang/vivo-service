package com.vivo.services.vboost;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.util.SparseArray;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.vboost.bridge.AppBridgeManager;
import com.vivo.services.vboost.event.EventManager;
import com.vivo.services.vboost.function.FunctionManager;
import com.vivo.services.vboost.scene.SceneManager;
import com.vivo.services.vboost.utils.DeviceUtils;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Iterator;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VBoostManager {
    private static final String TAG = "VBoost[VBoostManager]";
    private static final ArrayList<IProcessCreated> sProcessCreatedListeners = new ArrayList<>();
    private static final ArrayList<IProcessDied> sProcessDiedListeners = new ArrayList<>();
    private static final SparseArray<ArrayList<ISceneState>> sSceneStateListeners = new SparseArray<>();
    private AppBridgeManager mAppBridgeManager;
    private final AppManager mAppManager;
    private EventManager mEventManager;
    private FunctionManager mFunctionManager;
    private final Handler mHandler;
    private SceneManager mSceneManager;

    public interface IProcessCreated {
        void onProcessCreated(int i, int i2, String str, String str2);
    }

    public interface IProcessDied {
        void onProcessDied(int i, int i2, String str, String str2);
    }

    public interface ISceneState {
        void onSceneState(int i, Bundle bundle);
    }

    private VBoostManager() {
        this.mAppManager = AppManager.getInstance();
        this.mHandler = VBoostThread.getVBoostHandler();
    }

    public static VBoostManager getInstance() {
        return VBoostManagerInstance.INSTANCE;
    }

    public void initialize(Context context) {
        this.mFunctionManager = new FunctionManager();
        this.mSceneManager = new SceneManager();
        this.mEventManager = new EventManager(context);
        this.mAppBridgeManager = new AppBridgeManager();
    }

    public int setBundle(int callingUid, int callingPid, int id, int apiId, Bundle bundle) {
        if (FunctionManager.sFunctionList.contains(Integer.valueOf(id))) {
            return this.mFunctionManager.setBundle(callingUid, callingPid, id, apiId, bundle);
        }
        if (SceneManager.sSceneList.contains(Integer.valueOf(id))) {
            return this.mSceneManager.setBundle(callingUid, callingPid, id, apiId, bundle);
        }
        if (EventManager.sEventList.contains(Integer.valueOf(id))) {
            return this.mEventManager.setBundle(callingUid, callingPid, id, apiId, bundle);
        }
        return -2;
    }

    public Bundle getBundle(int callingUid, int callingPid, int id, int apiId, Bundle bundle) {
        if (FunctionManager.sFunctionList.contains(Integer.valueOf(id))) {
            return this.mFunctionManager.getBundle(callingUid, callingPid, id, apiId, bundle);
        }
        if (SceneManager.sSceneList.contains(Integer.valueOf(id))) {
            return this.mSceneManager.getBundle(callingUid, callingPid, id, apiId, bundle);
        }
        if (EventManager.sEventList.contains(Integer.valueOf(id))) {
            return this.mEventManager.getBundle(callingUid, callingPid, id, apiId, bundle);
        }
        if (AppBridgeManager.sBridgeList.contains(Integer.valueOf(id))) {
            return this.mAppBridgeManager.onBridge(callingUid, callingPid, id, apiId, bundle);
        }
        return new Bundle();
    }

    public void dump(FileDescriptor fd, PrintWriter pw, String[] args) throws NumberFormatException {
        if (pw == null || args == null) {
            return;
        }
        if (!DeviceUtils.canVBoostDebug()) {
            pw.println("---------------------Permission Denial persist.vivo.vboost.debug false---------------------");
            return;
        }
        try {
            int length = args.length;
            String firstCmd = null;
            int secondCmd = -1;
            if (length == 1) {
                firstCmd = args[0];
            } else if (length == 2) {
                firstCmd = args[0];
                secondCmd = Integer.parseInt(args[1]);
            }
            if ("function".equals(firstCmd) && FunctionManager.sFunctionList.contains(Integer.valueOf(secondCmd))) {
                this.mFunctionManager.dump(secondCmd, fd, pw, args);
                return;
            }
            if ("scene".equals(firstCmd) && !SceneManager.sSceneList.isEmpty()) {
                this.mSceneManager.dump(secondCmd, fd, pw, args);
                return;
            }
            if ("event".equals(firstCmd) && !EventManager.sEventList.isEmpty()) {
                this.mEventManager.dump(secondCmd, fd, pw, args);
                return;
            }
            if ("appBridge".equals(firstCmd) && !AppBridgeManager.sBridgeList.isEmpty()) {
                this.mAppBridgeManager.dump(secondCmd, fd, pw, args);
                return;
            }
            Iterator<Integer> it = FunctionManager.sFunctionList.iterator();
            while (it.hasNext()) {
                int functionId = it.next().intValue();
                pw.println("function " + functionId + " ------ " + this.mFunctionManager.getFunctionName(functionId));
            }
            pw.println("scene        ------ SceneInfo");
            pw.println("event        ------ EventInfo");
            pw.println("appBridge    ------ BridgeInfo");
        } catch (Exception e) {
            VSlog.e(TAG, "dump failed!!!", e);
        }
    }

    public String getPackageNameByPid(int pid) {
        ProcessInfo pi = this.mAppManager.getProcessInfo(pid);
        if (pi != null) {
            return pi.mPkgName;
        }
        return null;
    }

    public ProcessInfo getProcessInfoByPid(int pid) {
        return this.mAppManager.getProcessInfo(pid);
    }

    public void registerProcessCreatedListeners(IProcessCreated listener) {
        if (listener == null) {
            return;
        }
        synchronized (sProcessCreatedListeners) {
            if (!sProcessCreatedListeners.contains(listener)) {
                sProcessCreatedListeners.add(listener);
            }
        }
    }

    public void unRegisterProcessCreatedListeners(IProcessCreated listener) {
        if (listener == null) {
            return;
        }
        synchronized (sProcessCreatedListeners) {
            sProcessCreatedListeners.remove(listener);
        }
    }

    public void registerProcessDiedListeners(IProcessDied listener) {
        if (listener == null) {
            return;
        }
        synchronized (sProcessDiedListeners) {
            if (!sProcessDiedListeners.contains(listener)) {
                sProcessDiedListeners.add(listener);
            }
        }
    }

    public void unRegisterProcessDiedListeners(IProcessDied listener) {
        if (listener == null) {
            return;
        }
        synchronized (sProcessDiedListeners) {
            sProcessDiedListeners.remove(listener);
        }
    }

    public void registerSceneListeners(int sceneId, ISceneState listener) {
        if (!SceneManager.sSceneList.contains(Integer.valueOf(sceneId)) || listener == null) {
            return;
        }
        synchronized (sSceneStateListeners) {
            ArrayList<ISceneState> arrayList = sSceneStateListeners.get(sceneId);
            if (arrayList == null) {
                arrayList = new ArrayList<>();
            }
            if (!arrayList.contains(listener)) {
                arrayList.add(listener);
            }
            sSceneStateListeners.put(sceneId, arrayList);
        }
    }

    public void unRegisterSceneListeners(int sceneId, ISceneState listener) {
        if (!SceneManager.sSceneList.contains(Integer.valueOf(sceneId)) || listener == null) {
            return;
        }
        synchronized (sProcessDiedListeners) {
            ArrayList<ISceneState> arrayList = sSceneStateListeners.get(sceneId);
            if (arrayList != null) {
                arrayList.remove(listener);
            }
        }
    }

    public void notifyProcessCreated(int uid, int pid, String packageName, String processName) {
        synchronized (sProcessCreatedListeners) {
            Iterator<IProcessCreated> it = sProcessCreatedListeners.iterator();
            while (it.hasNext()) {
                IProcessCreated listener = it.next();
                try {
                    listener.onProcessCreated(uid, pid, packageName, processName);
                } catch (Exception e) {
                }
            }
        }
    }

    public void notifyProcessDied(int uid, int pid, String packageName, String processName) {
        synchronized (sProcessDiedListeners) {
            Iterator<IProcessDied> it = sProcessDiedListeners.iterator();
            while (it.hasNext()) {
                IProcessDied listener = it.next();
                try {
                    listener.onProcessDied(uid, pid, packageName, processName);
                } catch (Exception e) {
                }
            }
        }
    }

    public void notifySceneState(final int sceneId, final Bundle params) {
        if (!SceneManager.sSceneList.contains(Integer.valueOf(sceneId)) || params == null || params.keySet().size() == 0) {
            return;
        }
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.vboost.VBoostManager$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                VBoostManager.lambda$notifySceneState$0(sceneId, params);
            }
        });
    }

    static /* synthetic */ void lambda$notifySceneState$0(int finalSceneId, Bundle finalParams) {
        synchronized (sSceneStateListeners) {
            ArrayList<ISceneState> arrayList = sSceneStateListeners.get(finalSceneId);
            if (arrayList != null) {
                Iterator<ISceneState> it = arrayList.iterator();
                while (it.hasNext()) {
                    ISceneState listener = it.next();
                    try {
                        listener.onSceneState(finalSceneId, finalParams);
                    } catch (Exception e) {
                    }
                }
            }
        }
    }

    private static class VBoostManagerInstance {
        private static final VBoostManager INSTANCE = new VBoostManager();

        private VBoostManagerInstance() {
        }
    }
}
