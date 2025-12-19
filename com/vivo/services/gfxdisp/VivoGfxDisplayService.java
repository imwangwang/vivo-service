package com.vivo.services.gfxdisp;

import android.app.ActivityManager;
import android.app.ActivityManagerInternal;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.os.FtBuild;
import android.os.Handler;
import android.os.Message;
import android.os.Parcel;
import android.os.SystemProperties;
import android.util.DisplayMetrics;
import android.util.SparseArray;
import android.view.WindowManagerGlobal;
import com.android.internal.util.function.TriConsumer;
import com.android.internal.util.function.pooled.PooledLambda;
import com.android.server.LocalServices;
import com.android.server.ServiceThread;
import java.util.HashMap;
import vivo.app.gfxdisp.IVivoGfxDisplayService;
import vivo.app.gfxdisp.VivoGfxDisplayManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoGfxDisplayService extends IVivoGfxDisplayService.Stub {
    private static final int DDC_DPI_ERROR = -1;
    private static final int DDC_REASON_GAME_APP = 0;
    private static final int DDC_REASON_NORMAL_APP = 1;
    public static final boolean SUPPORT_SUPERAPP_MULTIDISPLAY;
    public static final String TAG = "VivoGfxDisplayService";
    public static final HashMap<String, Integer> mScaledAppDensity;
    public static final HashMap<String, Float> mScaledAppPkg;
    public static final int sGameAppDisplayId = 0;
    public static final int sSuperAppDisplayId = 1;
    private final Context mContext;
    final Handler mH;
    private PackageManager mPackageManager;
    public static final boolean DEBUG = VivoGfxDisplayManager.DEBUG;
    public static float mCurDensity = 640.0f;
    private static VivoGfxDisplayService sInstance = null;
    public static SparseArray<UidCot> mResList = new SparseArray<>();
    private static HashMap<String, UidCot> mLocalFoldAdaptiveAppInfoList = new HashMap<>();
    ActivityManagerInternal mAmInternal = (ActivityManagerInternal) LocalServices.getService(ActivityManagerInternal.class);
    public final ServiceThread mHandlerThread = new ServiceThread(TAG, -2, false);

    /* JADX WARN: Removed duplicated region for block: B:7:0x0031  */
    static {
        /*
            boolean r0 = vivo.app.gfxdisp.VivoGfxDisplayManager.DEBUG
            com.vivo.services.gfxdisp.VivoGfxDisplayService.DEBUG = r0
            r0 = 1142947840(0x44200000, float:640.0)
            com.vivo.services.gfxdisp.VivoGfxDisplayService.mCurDensity = r0
            r0 = 0
            com.vivo.services.gfxdisp.VivoGfxDisplayService.sInstance = r0
            android.util.SparseArray r0 = new android.util.SparseArray
            r0.<init>()
            com.vivo.services.gfxdisp.VivoGfxDisplayService.mResList = r0
            java.util.HashMap r0 = new java.util.HashMap
            r0.<init>()
            com.vivo.services.gfxdisp.VivoGfxDisplayService.mLocalFoldAdaptiveAppInfoList = r0
            java.lang.String r0 = "flip"
            java.lang.String r1 = android.util.FtDeviceInfo.getDeviceType()
            boolean r0 = r0.equals(r1)
            if (r0 == 0) goto L31
            java.lang.String r0 = "persist.sys.support.superapp"
            r1 = 1
            boolean r0 = android.os.SystemProperties.getBoolean(r0, r1)
            if (r0 == 0) goto L31
            goto L32
        L31:
            r1 = 0
        L32:
            com.vivo.services.gfxdisp.VivoGfxDisplayService.SUPPORT_SUPERAPP_MULTIDISPLAY = r1
            java.util.HashMap r0 = new java.util.HashMap
            r0.<init>()
            com.vivo.services.gfxdisp.VivoGfxDisplayService.mScaledAppPkg = r0
            java.util.HashMap r0 = new java.util.HashMap
            r0.<init>()
            com.vivo.services.gfxdisp.VivoGfxDisplayService.mScaledAppDensity = r0
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.gfxdisp.VivoGfxDisplayService.<clinit>():void");
    }

    public static VivoGfxDisplayService getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new VivoGfxDisplayService(context);
        }
        return sInstance;
    }

    private VivoGfxDisplayService(final Context context) {
        this.mContext = context;
        this.mHandlerThread.start();
        this.mH = new Handler(this.mHandlerThread.getLooper());
        this.mH.post(new Runnable() { // from class: com.vivo.services.gfxdisp.VivoGfxDisplayService$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$new$0(context);
            }
        });
    }

    public static final class UidCot {
        public int density;
        public int uid;
        public SparseArray<Integer> displayDensityArray = new SparseArray<>();
        public String pkg = null;
        public boolean isSupportGameApp = false;
        public boolean isSupportSuperApp = false;
        public int appDensity = 0;
        public int reason = 0;

        public String toString() {
            return "UidCot{uid=" + this.uid + ", density=" + this.density + ", displayDensityArray=" + this.displayDensityArray + ", pkg=" + this.pkg + ", isSupportSuperApp=" + this.isSupportSuperApp + ", isSupportGameApp=" + this.isSupportGameApp + ", appDensity=" + this.appDensity + '}';
        }
    }

    public void updateDDCList(Parcel data) {
        updateDDCList(0, data);
    }

    public boolean getDDCList(Parcel reply) {
        return getDDCList(0, reply);
    }

    public void updateDDCList(int reason, Parcel data) {
        if (data == null) {
            return;
        }
        try {
            if (data.readInt() <= 0) {
                synchronized (mResList) {
                    if (mResList.size() != 0) {
                        updateResListConfigLocked(null, false);
                    }
                }
                VSlog.v(TAG, "stop update");
            } else {
                updateList(reason, data);
            }
            if (DEBUG) {
                testData();
            }
        } catch (Exception e) {
            VSlog.e(TAG, "updateDDCList error:", e);
        }
    }

    public boolean getDDCList(int reason, Parcel reply) {
        int N;
        SparseArray<UidCot> resList = null;
        try {
            try {
                resList = filtDDCList(reason);
                N = resList.size();
                VSlog.d(TAG, "getDDCList size = " + N + ", reason = " + reason);
            } catch (Exception e) {
                VSlog.e(TAG, "getDDCList error:", e);
                if (0 != 0) {
                }
            }
            if (N < 1) {
                reply.writeInt(0);
                if (resList != null) {
                    resList.clear();
                }
                return false;
            }
            reply.writeInt(N);
            for (int i = 0; i < N; i++) {
                UidCot u = resList.valueAt(i);
                reply.writeInt(u.uid);
                reply.writeInt(u.density);
                reply.writeString(u.pkg);
            }
            if (resList != null) {
                resList.clear();
            }
            return true;
        } catch (Throwable th) {
            if (0 != 0) {
                resList.clear();
            }
            throw th;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:28:0x0069  */
    /* JADX WARN: Removed duplicated region for block: B:29:0x006b  */
    /* JADX WARN: Removed duplicated region for block: B:32:0x0071 A[PHI: r0
      0x0071: PHI (r0v3 'resList' android.util.SparseArray<com.vivo.services.gfxdisp.VivoGfxDisplayService$UidCot>) = 
      (r0v0 'resList' android.util.SparseArray<com.vivo.services.gfxdisp.VivoGfxDisplayService$UidCot>)
      (r0v5 'resList' android.util.SparseArray<com.vivo.services.gfxdisp.VivoGfxDisplayService$UidCot>)
     binds: [B:34:0x007f, B:31:0x006f] A[DONT_GENERATE, DONT_INLINE]] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean isInDdcList(java.lang.String r9, android.os.Parcel r10) {
        /*
            r8 = this;
            r0 = 0
            r1 = 0
            r2 = 1
            if (r9 == 0) goto L67
            float r3 = getCurrentDensity()     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            java.lang.String r4 = "VivoGfxDisplayService"
            java.lang.StringBuilder r5 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            r5.<init>()     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            java.lang.String r6 = "isInDdcList pkgName = "
            java.lang.StringBuilder r5 = r5.append(r6)     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            java.lang.StringBuilder r5 = r5.append(r9)     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            java.lang.String r6 = ", currentDensity = "
            java.lang.StringBuilder r5 = r5.append(r6)     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            java.lang.StringBuilder r5 = r5.append(r3)     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            java.lang.String r5 = r5.toString()     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            vivo.util.VSlog.d(r4, r5)     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            android.util.SparseArray<com.vivo.services.gfxdisp.VivoGfxDisplayService$UidCot> r4 = com.vivo.services.gfxdisp.VivoGfxDisplayService.mResList     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            monitor-enter(r4)     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            android.util.SparseArray<com.vivo.services.gfxdisp.VivoGfxDisplayService$UidCot> r5 = com.vivo.services.gfxdisp.VivoGfxDisplayService.mResList     // Catch: java.lang.Throwable -> L60
            android.util.SparseArray r5 = r5.clone()     // Catch: java.lang.Throwable -> L60
            r0 = r5
            monitor-exit(r4)     // Catch: java.lang.Throwable -> L60
            int r4 = r0.size()     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            r5 = 0
        L3c:
            if (r5 >= r4) goto L67
            java.lang.Object r6 = r0.valueAt(r5)     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            com.vivo.services.gfxdisp.VivoGfxDisplayService$UidCot r6 = (com.vivo.services.gfxdisp.VivoGfxDisplayService.UidCot) r6     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            java.lang.String r7 = r6.pkg     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            boolean r7 = r9.equals(r7)     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            if (r7 == 0) goto L5d
            int r7 = r6.density     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            if (r7 <= 0) goto L5d
            int r7 = r6.density     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            float r7 = (float) r7     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            int r7 = (r7 > r3 ? 1 : (r7 == r3 ? 0 : -1))
            if (r7 >= 0) goto L5d
            boolean r7 = r6.isSupportGameApp     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            if (r7 == 0) goto L5d
            r1 = 1
            goto L67
        L5d:
            int r5 = r5 + 1
            goto L3c
        L60:
            r5 = move-exception
            monitor-exit(r4)     // Catch: java.lang.Throwable -> L60
            throw r5     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
        L63:
            r1 = move-exception
            goto L83
        L65:
            r1 = move-exception
            goto L76
        L67:
            if (r1 == 0) goto L6b
            r3 = r2
            goto L6c
        L6b:
            r3 = 0
        L6c:
            r10.writeInt(r3)     // Catch: java.lang.Throwable -> L63 java.lang.Exception -> L65
            if (r0 == 0) goto L82
        L71:
            r0.clear()
            r0 = 0
            goto L82
        L76:
            java.lang.String r3 = "VivoGfxDisplayService"
            java.lang.String r4 = "isInDdcList error:"
            vivo.util.VSlog.e(r3, r4, r1)     // Catch: java.lang.Throwable -> L63
            if (r0 == 0) goto L82
            goto L71
        L82:
            return r2
        L83:
            if (r0 == 0) goto L89
            r0.clear()
            r0 = 0
        L89:
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.gfxdisp.VivoGfxDisplayService.isInDdcList(java.lang.String, android.os.Parcel):boolean");
    }

    public void killBackgroundApps(Parcel reply) {
        try {
            VSlog.d(TAG, "killBackgroundApps");
            if ("vos".equals(FtBuild.getOsName())) {
                Message msgKill = PooledLambda.obtainMessage(new TriConsumer() { // from class: com.vivo.services.gfxdisp.VivoGfxDisplayService$$ExternalSyntheticLambda1
                    public final void accept(Object obj, Object obj2, Object obj3) {
                        ((ActivityManagerInternal) obj).killAllBackgroundProcessesExcept(((Integer) obj2).intValue(), ((Integer) obj3).intValue());
                    }
                }, this.mAmInternal, Integer.MAX_VALUE, 6);
                VSlog.d(TAG, "killAllBackgroundProcessesExcept kill background app!");
                this.mH.sendMessage(msgKill);
            } else {
                Message message = PooledLambda.obtainMessage(new TriConsumer() { // from class: com.vivo.services.gfxdisp.VivoGfxDisplayService$$ExternalSyntheticLambda2
                    public final void accept(Object obj, Object obj2, Object obj3) {
                        ((ActivityManagerInternal) obj).startUpSlideKillBackgroundApp(((Integer) obj2).intValue(), ((Boolean) obj3).booleanValue());
                    }
                }, this.mAmInternal, 0, true);
                this.mH.sendMessage(message);
            }
            reply.writeInt(1);
        } catch (Exception e) {
            VSlog.e(TAG, "killBackgroundApps error:", e);
        }
    }

    private SparseArray<UidCot> filtDDCList(int reason) {
        SparseArray<UidCot> resList;
        synchronized (mResList) {
            resList = mResList.clone();
        }
        int N = resList.size();
        for (int i = N - 1; i >= 0; i--) {
            UidCot u = resList.valueAt(i);
            if (u.reason != reason || u.density < 0 || !u.isSupportGameApp) {
                resList.remove(u.uid);
            }
        }
        return resList;
    }

    private void updateList(int reason, Parcel data) {
        SparseArray<UidCot> resList = new SparseArray<>();
        try {
            int NU = data.readInt();
            for (int i = 0; i < NU; i++) {
                UidCot u = new UidCot();
                u.uid = data.readInt();
                u.density = data.readInt();
                u.pkg = data.readString();
                u.displayDensityArray = new SparseArray<>();
                u.isSupportGameApp = true;
                u.displayDensityArray.put(0, Integer.valueOf(u.density));
                VSlog.v(TAG, "gcq doGetList reply.read u.uid = " + u.uid + " ,u.density=" + u.density);
                if (reason == 0) {
                    u.reason = 0;
                } else {
                    u.reason = data.readInt();
                }
                resList.put(u.uid, u);
            }
            synchronized (mResList) {
                updateResListConfigLocked(resList, false);
                int resListSize = resList.size();
                for (int i2 = 0; i2 < resListSize; i2++) {
                    if (mResList.contains(resList.keyAt(i2))) {
                        UidCot uidCot = mResList.get(resList.keyAt(i2));
                        VSlog.v(TAG, "gcq doGetList mResList.contains begin uid= " + resList.keyAt(i2) + " ,resList.valueAt(i)=" + resList.valueAt(i2) + " ,mResList.get uidCot=" + uidCot);
                        SparseArray<Integer> displayIdDensityArray = resList.valueAt(i2).displayDensityArray;
                        int arraySize = displayIdDensityArray.size();
                        for (int arrayIndex = 0; arrayIndex < arraySize; arrayIndex++) {
                            uidCot.displayDensityArray.put(displayIdDensityArray.keyAt(arrayIndex), displayIdDensityArray.valueAt(arrayIndex));
                        }
                        uidCot.isSupportGameApp = true;
                        VSlog.v(TAG, "gcq doGetList mResList.contains end uid= " + resList.keyAt(i2) + " ,uidCot=" + uidCot);
                    } else {
                        VSlog.v(TAG, "gcq doGetList mResList.put key uid= " + resList.keyAt(i2) + " ,resList.valueAt(i)=" + resList.valueAt(i2));
                        mResList.put(resList.keyAt(i2), resList.valueAt(i2));
                    }
                }
            }
            VSlog.v(TAG, "updateList update");
        } catch (Exception e) {
            VSlog.e(TAG, "updateList error:", e);
        }
    }

    public static float getCurrentDensity() {
        Context context;
        Resources res;
        if (sInstance != null && (context = sInstance.mContext) != null && (res = context.getResources()) != null) {
            mCurDensity = res.getDisplayMetrics().densityDpi * 1.0f;
            try {
                mCurDensity = WindowManagerGlobal.getWindowManagerService().getInitialDisplayDensity(context.getDisplayId()) * 1.0f;
            } catch (Exception e) {
                VSlog.e(TAG, "DDC, getInitialDisplayDensity failed : " + e);
            }
        }
        VSlog.v(TAG, "DDC, getCurrentDensity: " + mCurDensity);
        return mCurDensity;
    }

    public static UidCot findScaledApp(int uid) {
        UidCot uidCot;
        synchronized (mResList) {
            uidCot = mResList.get(uid);
        }
        return uidCot;
    }

    private void testData() {
        UidCot u = new UidCot();
        u.uid = SystemProperties.getInt("persist.sys.ddcdebug.uid", 0);
        u.density = SystemProperties.getInt("persist.sys.ddcdebug.density", 320);
        u.pkg = null;
        synchronized (mResList) {
            if (mResList != null && u.uid != 0) {
                mResList.put(u.uid, u);
            }
        }
        VSlog.v(TAG, "testData update");
    }

    public void onLocalFoldAdaptiveAppInfoListUpdate(HashMap<String, UidCot> list) {
        synchronized (mLocalFoldAdaptiveAppInfoList) {
            mLocalFoldAdaptiveAppInfoList = list;
            updateSupperAppList();
            for (String key : mLocalFoldAdaptiveAppInfoList.keySet()) {
                VSlog.v(TAG, "wchh key  key" + key + " value = " + mLocalFoldAdaptiveAppInfoList.get(key));
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: registerPkgBroadcast, reason: merged with bridge method [inline-methods] */
    public void lambda$new$0(Context context) {
        if (SUPPORT_SUPERAPP_MULTIDISPLAY) {
            VSlog.v(TAG, "registerPkgBroadcast!");
            IntentFilter filter = new IntentFilter();
            filter.addAction("android.intent.action.PACKAGE_REMOVED");
            filter.addAction("android.intent.action.PACKAGE_ADDED");
            filter.addAction("android.intent.action.PACKAGE_REPLACED");
            filter.addDataScheme("package");
            context.registerReceiver(new PackageBroadcastReceiver(), filter, 2);
        }
    }

    private class PackageBroadcastReceiver extends BroadcastReceiver {
        private PackageBroadcastReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            VSlog.v(VivoGfxDisplayService.TAG, "wchh onReceive  intent" + intent);
            if (intent != null) {
                String action = intent.getAction();
                if (action.equals("android.intent.action.PACKAGE_ADDED") || action.equals("android.intent.action.PACKAGE_REPLACED") || action.equals("android.intent.action.PACKAGE_REMOVED")) {
                    String pkgName = intent.getData().getSchemeSpecificPart();
                    VSlog.v(VivoGfxDisplayService.TAG, "wchh onReceive  intent" + pkgName + " action = " + action);
                    VivoGfxDisplayService.this.updateSupperAppList();
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSupperAppList() {
        if (!SUPPORT_SUPERAPP_MULTIDISPLAY) {
            VSlog.v(TAG, "updateSupperAppList return !SUPPORT_SUPERAPP_MULTIDISPLAY");
            return;
        }
        SparseArray<UidCot> resList = new SparseArray<>();
        VSlog.v(TAG, "wchh updateSupperAppList  size" + mLocalFoldAdaptiveAppInfoList.size());
        synchronized (mLocalFoldAdaptiveAppInfoList) {
            for (String key : mLocalFoldAdaptiveAppInfoList.keySet()) {
                UidCot data = mLocalFoldAdaptiveAppInfoList.get(key);
                try {
                    if (this.mPackageManager == null) {
                        this.mPackageManager = this.mContext.getPackageManager();
                    }
                    int uid = this.mPackageManager.getPackageUidAsUser(key, ActivityManager.getCurrentUser());
                    data.uid = uid;
                    data.pkg = key;
                    data.isSupportSuperApp = true;
                    resList.put(uid, data);
                    boolean hasdoubleApp = this.mPackageManager.isHasDoubleApp(key);
                    if (hasdoubleApp) {
                        int uid_999 = this.mPackageManager.getPackageUidAsUser(key, 999);
                        UidCot data_999 = mLocalFoldAdaptiveAppInfoList.get(key);
                        data_999.uid = uid;
                        data_999.isSupportSuperApp = true;
                        resList.put(uid_999, data);
                        VSlog.v(TAG, "updateSupperAppList  key" + key + " data_999 = " + data_999 + " uid_999 = " + uid_999);
                    }
                    VSlog.v(TAG, "updateSupperAppList  key" + key + " data = " + data + " uid = " + uid + " hasdoubleApp = " + hasdoubleApp);
                } catch (Exception e) {
                }
            }
        }
        synchronized (mResList) {
            updateResListConfigLocked(resList, true);
            int resListSize = resList.size();
            for (int i = 0; i < resListSize; i++) {
                if (mResList.contains(resList.keyAt(i))) {
                    UidCot uidCot = mResList.get(resList.keyAt(i));
                    SparseArray<Integer> displayIdDensityArray = resList.valueAt(i).displayDensityArray;
                    int arraySize = displayIdDensityArray.size();
                    for (int arrayIndex = 0; arrayIndex < arraySize; arrayIndex++) {
                        uidCot.displayDensityArray.put(displayIdDensityArray.keyAt(arrayIndex), displayIdDensityArray.valueAt(arrayIndex));
                    }
                    uidCot.isSupportSuperApp = true;
                    uidCot.appDensity = resList.valueAt(i).appDensity;
                    VSlog.v(TAG, "gcq updateSupperAppList mResList.contains end uid= " + resList.keyAt(i) + " ,uidCot=" + uidCot);
                } else {
                    VSlog.v(TAG, "gcq updateSupperAppList mResList.put key uid= " + resList.keyAt(i) + " ,resList.valueAt(i)=" + resList.valueAt(i));
                    mResList.put(resList.keyAt(i), resList.valueAt(i));
                }
            }
        }
    }

    private void updateResListConfigLocked(SparseArray<UidCot> resList, boolean isSuperApp) {
        int mResListSize = mResList.size();
        SparseArray<UidCot> tmpList = new SparseArray<>();
        if (!isSuperApp) {
            if (resList == null || resList.size() == 0) {
                VSlog.d(TAG, "updateResListConfig !isSuperApp resList is null mResList.size= " + mResListSize);
                for (int index = 0; index < mResListSize; index++) {
                    int uid = mResList.keyAt(index);
                    UidCot uidCot = mResList.valueAt(index);
                    if (uidCot.isSupportSuperApp) {
                        uidCot.isSupportGameApp = false;
                        uidCot.displayDensityArray.remove(0);
                        uidCot.density = DisplayMetrics.DENSITY_DEVICE_STABLE;
                        VSlog.v(TAG, "gcq updateResListConfig !isSuperApp isSupportSuperApp uid= " + uid + " ,uidCot=" + uidCot);
                        tmpList.put(uid, uidCot);
                    }
                }
                mResList = tmpList;
                return;
            }
            int listSize = resList.size();
            VSlog.v(TAG, "gcq updateSupperAppList !isSuperApp mResList.size= " + mResListSize + " ,listSize=" + listSize);
            for (int i = 0; i < listSize; i++) {
                for (int index2 = 0; index2 < mResListSize; index2++) {
                    int uid2 = mResList.keyAt(index2);
                    UidCot uidCot2 = mResList.valueAt(index2);
                    if (uid2 == resList.keyAt(i)) {
                        uidCot2.isSupportGameApp = true;
                        uidCot2.density = resList.valueAt(i).density;
                        VSlog.v(TAG, "gcq updateResListConfig !isSuperApp uid equal uid= " + uid2 + " ,uidCot=" + uidCot2);
                        tmpList.put(uid2, uidCot2);
                    } else if (uidCot2.isSupportSuperApp) {
                        uidCot2.isSupportGameApp = false;
                        uidCot2.displayDensityArray.remove(0);
                        uidCot2.density = DisplayMetrics.DENSITY_DEVICE_STABLE;
                        tmpList.put(uid2, uidCot2);
                    }
                }
            }
            mResList = tmpList;
            VSlog.v(TAG, "gcq updateSupperAppList !isSuperApp mResList.size= " + mResList.size());
            return;
        }
        if (resList == null || resList.size() == 0) {
            VSlog.d(TAG, "updateResListConfig isSuperApp resList is null mResList.size= " + mResListSize);
            for (int index3 = 0; index3 < mResListSize; index3++) {
                int uid3 = mResList.keyAt(index3);
                UidCot uidCot3 = mResList.valueAt(index3);
                if (uidCot3.isSupportGameApp) {
                    uidCot3.isSupportSuperApp = false;
                    uidCot3.appDensity = 0;
                    uidCot3.displayDensityArray.remove(1);
                    tmpList.put(uid3, uidCot3);
                }
            }
            mResList = tmpList;
            VSlog.v(TAG, "gcq updateSupperAppList isSuperApp mResList.size= " + mResList.size());
            return;
        }
        int listSize2 = resList.size();
        VSlog.v(TAG, "gcq updateSupperAppList isSuperApp mResList.size= " + mResListSize + " ,listSize=" + listSize2);
        for (int i2 = 0; i2 < listSize2; i2++) {
            for (int index4 = 0; index4 < mResListSize; index4++) {
                int uid4 = mResList.keyAt(index4);
                UidCot uidCot4 = mResList.valueAt(index4);
                if (uid4 == resList.keyAt(i2)) {
                    uidCot4.isSupportSuperApp = true;
                    uidCot4.appDensity = resList.valueAt(i2).appDensity;
                    tmpList.put(uid4, uidCot4);
                } else if (uidCot4.isSupportGameApp) {
                    uidCot4.isSupportSuperApp = false;
                    uidCot4.appDensity = 0;
                    uidCot4.displayDensityArray.remove(1);
                    tmpList.put(uid4, uidCot4);
                }
            }
        }
        mResList = tmpList;
        VSlog.v(TAG, "gcq updateSupperAppList isSuperApp mResList.size= " + mResList.size());
    }
}
