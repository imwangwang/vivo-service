package com.vivo.services.vboost.scene;

import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.SparseArray;
import android.util.SparseIntArray;
import com.vivo.services.vboost.VBoostConstants;
import com.vivo.services.vboost.VBoostManager;
import com.vivo.services.vboost.scene.lists.AppLaunchTimeScene;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SceneManager implements VBoostManager.IProcessDied {
    private static final int API_ID_NU_REGISTER_SCENES = 2;
    private static final int API_ID_REGISTER_SCENES = 1;
    private static final String BUNDLE_KEY_BINDER = "binder";
    private static final String TAG = "VBoost[ScenesManager]";
    public static final List<Integer> sSceneList = new ArrayList<Integer>() { // from class: com.vivo.services.vboost.scene.SceneManager.1
        {
            add(0, 1000);
        }
    };
    public static final int SCENE_ID_APP_LAUNCH_TIME = sSceneList.get(0).intValue();
    private static final ConcurrentHashMap<Integer, BaseScene> sScenesInstanceMap = new ConcurrentHashMap<>();
    private static final ArrayMap<String, SparseIntArray> sPermissionMap = new ArrayMap<>();
    private static final SparseArray<IBinder> sBinderLists = new SparseArray<>();
    private static final SparseArray<List<Integer>> sPidLists = new SparseArray<>();

    public SceneManager() {
        VBoostManager.getInstance().registerProcessDiedListeners(this);
    }

    public int setBundle(int callingUid, int callingPid, int sceneId, int apiId, Bundle bundle) {
        if (bundle != null) {
            switch (apiId) {
                case 1:
                    return registerScenes(callingPid, sceneId, bundle.getBinder(BUNDLE_KEY_BINDER), bundle.getString(VBoostConstants.BUNDLE_KEY_PKG_NAME, ""));
                case 2:
                    return unRegisterScenes(callingPid, sceneId);
                default:
                    return -2;
            }
        }
        return -2;
    }

    public Bundle getBundle(int callingUid, int callingPid, int sceneId, int apiId, Bundle bundle) {
        return new Bundle();
    }

    public void dump(int sceneId, FileDescriptor fd, PrintWriter pw, String[] args) {
        if (pw != null) {
            pw.println("----------------------------- PermissionLists -----------------------------");
            synchronized (sPermissionMap) {
                pw.println(Arrays.toString(new HashMap(sPermissionMap).entrySet().toArray()));
            }
            pw.println("----------------------------- BinderLists -----------------------------");
            synchronized (sBinderLists) {
                int binderSize = sBinderLists.size();
                for (int i = 0; i < binderSize; i++) {
                    int pid = sBinderLists.keyAt(i);
                    pw.println("pid:" + pid + " binder:" + sBinderLists.get(pid));
                }
                pw.println("----------------------------- PidLists -----------------------------");
                int size = sPidLists.size();
                for (int i2 = 0; i2 < size; i2++) {
                    int id = sPidLists.keyAt(i2);
                    pw.println("sceneId:" + id + " pidList:" + Arrays.toString(sPidLists.get(id).toArray()));
                }
            }
        }
    }

    private int registerScenes(int callingPid, int sceneId, IBinder iBinder, String pkgName) {
        if (callingPid < 0 || !sSceneList.contains(Integer.valueOf(sceneId)) || iBinder == null || TextUtils.isEmpty(pkgName)) {
            VSlog.w(TAG, "param err sceneId:" + sceneId + " iBinder:" + iBinder + " pkgName:" + pkgName + " callingPid:" + callingPid);
            return -2;
        }
        int permission = registerPermission(callingPid, sceneId, pkgName);
        if (permission >= 2) {
            synchronized (sBinderLists) {
                sBinderLists.put(callingPid, iBinder);
                List<Integer> pidLists = sPidLists.get(sceneId);
                if (pidLists == null) {
                    pidLists = new ArrayList();
                }
                if (!pidLists.contains(Integer.valueOf(callingPid))) {
                    BaseScene baseScene = getBaseScene(sceneId);
                    if (baseScene == null) {
                        return -2;
                    }
                    baseScene.notifyRegister();
                    pidLists.add(Integer.valueOf(callingPid));
                    sPidLists.put(sceneId, pidLists);
                }
            }
        }
        return permission;
    }

    /* JADX WARN: Removed duplicated region for block: B:8:0x0015 A[Catch: all -> 0x0077, TryCatch #0 {, blocks: (B:4:0x0003, B:6:0x000d, B:24:0x004f, B:8:0x0015, B:10:0x001f, B:12:0x0025, B:15:0x002e, B:17:0x0035, B:22:0x0041, B:23:0x004c, B:26:0x0051, B:27:0x0074), top: B:33:0x0003 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private int registerPermission(int r7, int r8, java.lang.String r9) {
        /*
            r6 = this;
            android.util.ArrayMap<java.lang.String, android.util.SparseIntArray> r0 = com.vivo.services.vboost.scene.SceneManager.sPermissionMap
            monitor-enter(r0)
            android.util.ArrayMap<java.lang.String, android.util.SparseIntArray> r1 = com.vivo.services.vboost.scene.SceneManager.sPermissionMap     // Catch: java.lang.Throwable -> L77
            java.lang.Object r1 = r1.get(r9)     // Catch: java.lang.Throwable -> L77
            android.util.SparseIntArray r1 = (android.util.SparseIntArray) r1     // Catch: java.lang.Throwable -> L77
            if (r1 == 0) goto L15
            r2 = -1
            int r3 = r1.get(r8, r2)     // Catch: java.lang.Throwable -> L77
            r4 = r3
            if (r3 != r2) goto L4f
        L15:
            com.vivo.services.vboost.VBoostManager r2 = com.vivo.services.vboost.VBoostManager.getInstance()     // Catch: java.lang.Throwable -> L77
            com.vivo.services.rms.ProcessInfo r2 = r2.getProcessInfoByPid(r7)     // Catch: java.lang.Throwable -> L77
            if (r2 == 0) goto L51
            boolean r3 = android.text.TextUtils.isEmpty(r9)     // Catch: java.lang.Throwable -> L77
            if (r3 != 0) goto L51
            java.lang.String r3 = r2.mPkgName     // Catch: java.lang.Throwable -> L77
            boolean r3 = r9.equals(r3)     // Catch: java.lang.Throwable -> L77
            if (r3 != 0) goto L2e
            goto L51
        L2e:
            int r3 = com.vivo.services.vboost.config.VBoostConfigManager.getPermission(r9, r8)     // Catch: java.lang.Throwable -> L77
            r4 = 1
            if (r3 > r4) goto L3e
            int r4 = r2.mUid     // Catch: java.lang.Throwable -> L77
            r5 = 1000(0x3e8, float:1.401E-42)
            if (r4 != r5) goto L3e
            r3 = 2
            r4 = r3
            goto L3f
        L3e:
            r4 = r3
        L3f:
            if (r1 != 0) goto L4c
            android.util.SparseIntArray r3 = new android.util.SparseIntArray     // Catch: java.lang.Throwable -> L77
            r3.<init>()     // Catch: java.lang.Throwable -> L77
            r1 = r3
            android.util.ArrayMap<java.lang.String, android.util.SparseIntArray> r3 = com.vivo.services.vboost.scene.SceneManager.sPermissionMap     // Catch: java.lang.Throwable -> L77
            r3.put(r9, r1)     // Catch: java.lang.Throwable -> L77
        L4c:
            r1.put(r8, r4)     // Catch: java.lang.Throwable -> L77
        L4f:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L77
            return r4
        L51:
            java.lang.String r3 = "VBoost[ScenesManager]"
            java.lang.StringBuilder r4 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L77
            r4.<init>()     // Catch: java.lang.Throwable -> L77
            java.lang.String r5 = "registerPermission. request pkgName go wrong:"
            java.lang.StringBuilder r4 = r4.append(r5)     // Catch: java.lang.Throwable -> L77
            java.lang.StringBuilder r4 = r4.append(r9)     // Catch: java.lang.Throwable -> L77
            java.lang.String r5 = " callingPid:"
            java.lang.StringBuilder r4 = r4.append(r5)     // Catch: java.lang.Throwable -> L77
            java.lang.StringBuilder r4 = r4.append(r7)     // Catch: java.lang.Throwable -> L77
            java.lang.String r4 = r4.toString()     // Catch: java.lang.Throwable -> L77
            vivo.util.VSlog.w(r3, r4)     // Catch: java.lang.Throwable -> L77
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L77
            r0 = -2
            return r0
        L77:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L77
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vboost.scene.SceneManager.registerPermission(int, int, java.lang.String):int");
    }

    private int unRegisterScenes(int callingPid, int sceneId) {
        BaseScene baseScene;
        if (callingPid < 0 || !sSceneList.contains(Integer.valueOf(sceneId))) {
            VSlog.w(TAG, "param err sceneId:" + sceneId + " callingPid:" + callingPid);
            return -2;
        }
        synchronized (sBinderLists) {
            List<Integer> pidLists = sPidLists.get(sceneId);
            if (pidLists != null && pidLists.size() > 0) {
                pidLists.remove(Integer.valueOf(callingPid));
                if (pidLists.size() == 0 && (baseScene = getBaseScene(sceneId)) != null) {
                    baseScene.notifyUnRegister();
                }
            }
        }
        return 0;
    }

    private BaseScene getBaseScene(int sceneId) {
        BaseScene baseScene = sScenesInstanceMap.get(Integer.valueOf(sceneId));
        if (baseScene == null) {
            synchronized (SceneManager.class) {
                baseScene = sScenesInstanceMap.get(Integer.valueOf(sceneId));
                if (baseScene == null) {
                    if (sceneId == SCENE_ID_APP_LAUNCH_TIME) {
                        baseScene = new AppLaunchTimeScene(this, sceneId);
                    }
                    if (baseScene != null) {
                        sScenesInstanceMap.put(Integer.valueOf(sceneId), baseScene);
                    }
                }
            }
        }
        return baseScene;
    }

    public void onSceneCallback(int sceneId, Bundle params) {
        IBinder iBinder;
        String str;
        String str2;
        if (sSceneList.contains(Integer.valueOf(sceneId)) && params != null && params.keySet().size() > 0) {
            synchronized (sBinderLists) {
                List<Integer> pidLists = sPidLists.get(sceneId);
                if (pidLists != null && pidLists.size() > 0) {
                    for (Integer pid : pidLists) {
                        if (pid != null && (iBinder = sBinderLists.get(pid.intValue())) != null) {
                            Parcel data = Parcel.obtain();
                            Parcel reply = Parcel.obtain();
                            try {
                                try {
                                    data.writeInt(sceneId);
                                    data.writeBundle(params);
                                    iBinder.transact(1, data, reply, 0);
                                } finally {
                                    try {
                                        data.recycle();
                                    } catch (Exception e) {
                                        VSlog.e(TAG, "onSceneCallback data recycle failed!!!");
                                    }
                                    try {
                                        reply.recycle();
                                        throw th;
                                    } catch (Exception e2) {
                                        VSlog.e(TAG, "onSceneCallback reply recycle failed!!!");
                                    }
                                }
                            } catch (Exception e3) {
                                VSlog.e(TAG, "onSceneCallback transact failed!!!");
                                try {
                                    data.recycle();
                                } catch (Exception e4) {
                                    VSlog.e(TAG, "onSceneCallback data recycle failed!!!");
                                }
                                try {
                                    reply.recycle();
                                } catch (Exception e5) {
                                    str = TAG;
                                    str2 = "onSceneCallback reply recycle failed!!!";
                                    VSlog.e(str, str2);
                                }
                            }
                            try {
                                reply.recycle();
                            } catch (Exception e6) {
                                str = TAG;
                                str2 = "onSceneCallback reply recycle failed!!!";
                                VSlog.e(str, str2);
                            }
                        }
                    }
                }
            }
        }
    }

    @Override // com.vivo.services.vboost.VBoostManager.IProcessDied
    public void onProcessDied(int uid, int pid, String packageName, String processName) {
        BaseScene baseScene;
        if (pid > 0) {
            synchronized (sBinderLists) {
                if (sBinderLists.get(pid) != null) {
                    sBinderLists.remove(pid);
                    int size = sPidLists.size();
                    for (int i = 0; i < size; i++) {
                        int sceneId = sPidLists.keyAt(i);
                        List<Integer> pidLists = sPidLists.get(sceneId);
                        if (pidLists != null) {
                            pidLists.remove(Integer.valueOf(pid));
                            if (pidLists.size() == 0 && (baseScene = getBaseScene(sceneId)) != null) {
                                baseScene.notifyUnRegister();
                            }
                        }
                    }
                }
            }
        }
    }
}
