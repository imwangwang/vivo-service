package java.com.vivo.services.qos.policy.list;

import android.content.Context;
import android.hardware.power.IPower;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Process;
import android.os.ServiceManager;
import android.provider.Settings;
import android.util.ArrayMap;
import android.util.SparseArray;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.util.ProcessUtils;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class UnisocPolicy extends BasePolicy implements ISceneListener {
    private static final String APP_START_SCENE_EXIT_REASON_ACTIVITY_IDLE = "activity idle";
    private static final String APP_START_SCENE_EXIT_REASON_DELAY_IDLE = "delay from idle timeout";
    private static final String APP_START_SCENE_EXIT_REASON_TIMEOUT = "timeout";
    public static final int SCHED_GROUP_TOP_APP = 3;
    public static final int THREAD_GROUP_VIP_APP = 9;
    private static final String VIP_SCHED_TYPE_ANIMATOR = "animator";
    private static final String VIP_SCHED_TYPE_AUDIO = "audio";
    private static final String VIP_SCHED_TYPE_CAMERA = "camera";
    private static final String VIP_SEHED_TYPE_UI = "ui";
    private static final SparseArray<AppInfo> mAppMap = new SparseArray<>(50);
    private static final ArrayMap<String, Integer> processStartDelayMap = new ArrayMap<>();
    private int mDisableVipSched;
    private int mEnableVipSched;
    private int mGspCoreTid;
    private final Object mLock;
    private IPower mService;
    private Method mSetUclamp;
    private Method mSetVipTaskLevel;
    private Object mVendorPnpService;
    private Object mVendorService;

    static {
        processStartDelayMap.put("com.tencent.mm:appbrand0", 3000);
        processStartDelayMap.put("com.tencent.mm:appbrand1", 3000);
        processStartDelayMap.put("com.tencent.mm:push", 3000);
        processStartDelayMap.put("com.sina.weibo:remote", 3000);
        processStartDelayMap.put("com.sina.weibo:pushservice", 3000);
        processStartDelayMap.put("com.tencent.mobileqq:MSF", 3000);
        processStartDelayMap.put("com.baidu.BaiduMap:MapVoiceProcess", 1000);
        processStartDelayMap.put("com.baidu.BaiduMap:bdservice_v1", 1000);
        processStartDelayMap.put("com.sankuai.meituan:miniApp0", 2000);
        processStartDelayMap.put("tv.danmaku.bili:download", 2000);
        processStartDelayMap.put("tv.danmaku.bili:pushservice", 2000);
        processStartDelayMap.put("tv.danmaku.bili:ijkservice", 2000);
        processStartDelayMap.put("com.jingdong.app.mall:jdpush", 4000);
        processStartDelayMap.put("com.ss.android.article.news:push", 3000);
        processStartDelayMap.put("com.ss.android.article.news:minigame0", 3000);
    }

    public UnisocPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mLock = new Object();
        this.mService = null;
        this.mVendorService = null;
        this.mSetVipTaskLevel = null;
        this.mVendorPnpService = null;
        this.mSetUclamp = null;
        this.mEnableVipSched = 1;
        this.mDisableVipSched = 0;
        this.mGspCoreTid = -1;
        initRefreshRateMode(context);
    }

    private Method initVendorPower() throws NoSuchMethodException, ClassNotFoundException, SecurityException {
        try {
            this.mService = IPower.Stub.asInterface(ServiceManager.waitForDeclaredService("android.hardware.power.IPower/default"));
            Class<?> vendorPower = Class.forName("vendor.unisoc.hardware.power.IVendorPower$Stub");
            Method asInterface = vendorPower.getMethod("asInterface", IBinder.class);
            this.mVendorService = asInterface.invoke(vendorPower, this.mService.asBinder().getExtension());
            Class[] param = {String.class, String.class, Integer.TYPE, Integer.TYPE};
            this.mSetVipTaskLevel = vendorPower.getMethod("setVipTaskLevel", param);
            return this.mSetVipTaskLevel;
        } catch (Exception e) {
            VSlog.e(this.TAG, "initVendorPower error:" + e);
            return null;
        }
    }

    private void initUnionPnP() throws NoSuchMethodException, ClassNotFoundException, SecurityException {
        try {
            IBinder mPnpService = ServiceManager.waitForDeclaredService("vendor.sprd.hardware.unipnp.IUnionPnP/default");
            Class<?> vendorPnp = Class.forName("vendor.sprd.hardware.unipnp.IUnionPnP$Stub");
            Method asPnpInterface = vendorPnp.getMethod("asInterface", IBinder.class);
            this.mVendorPnpService = asPnpInterface.invoke(null, mPnpService);
            Class[] param = {Integer.TYPE, Integer.TYPE, Integer.TYPE};
            this.mSetUclamp = vendorPnp.getMethod("setUclamp", param);
        } catch (Exception e) {
            VSlog.e(this.TAG, "initUnionPnP error:" + e);
        }
    }

    private void initRefreshRateMode(Context context) {
        int mode = Settings.Global.getInt(context.getContentResolver(), "vivo_screen_refresh_rate_mode", 1);
        refreshRateModeChange(mode);
    }

    private Method getSetVipTaskLevel() {
        if (this.mSetVipTaskLevel == null) {
            this.mSetVipTaskLevel = initVendorPower();
        }
        return this.mSetVipTaskLevel;
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSInjectorImpl.getInstance().registerScene(1, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSInjectorImpl.getInstance().unRegisterScene(1, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        if (sceneId == 1) {
            handleAppStartChanged(pid, reason, pkgName, uid);
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    public void refreshRateModeChange(int refreshRateMode) {
        if (this.mGspCoreTid <= 0 || !"gsp-core[0]".equals(ProcessUtils.getCommString(this.mGspCoreTid))) {
            this.mGspCoreTid = ProcessUtils.getPidForComm("gsp-core[0]");
        }
        VSlog.e(this.TAG, "refreshRateModeChange :" + refreshRateMode + " tid=" + this.mGspCoreTid);
        if (this.mVendorPnpService == null) {
            initUnionPnP();
        }
        try {
            if (refreshRateMode >= 90) {
                this.mSetUclamp.invoke(this.mVendorPnpService, 500, 1024, Integer.valueOf(this.mGspCoreTid));
            } else {
                this.mSetUclamp.invoke(this.mVendorPnpService, 0, 1024, Integer.valueOf(this.mGspCoreTid));
            }
        } catch (Exception e) {
            VSlog.e(this.TAG, "refreshRateModeChange error:" + e);
        }
    }

    private void handleAppStartChanged(int pid, String reason, String pkgName, int uid) {
        if (rejectSomeApp(pkgName)) {
            return;
        }
        if ("activity idle".equals(reason) || "delay from idle timeout".equals(reason) || "timeout".equals(reason)) {
            synchronized (this.mLock) {
                AppInfo appInfo = updateAppMap(pid, 0, reason, pkgName, uid);
                if (appInfo == null) {
                    VSlog.d(this.TAG, "appInfo is null!");
                    return;
                }
                VSlog.d(this.TAG, "appInfo.isTop:" + appInfo.isTop + ",appInfo.tid:" + appInfo.tid + ",reason:" + reason);
                if (appInfo.isTop && appInfo.tid == 0) {
                    setRenderThreadTask(appInfo);
                }
            }
        }
    }

    private boolean rejectSomeApp(String pkgName) {
        return "com.google.android.permissioncontroller".equals(pkgName) || "com.android.permissioncontroller".equals(pkgName);
    }

    private void setRenderThreadTask(AppInfo appInfo) throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
        ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(appInfo.pid);
        if (processInfo != null) {
            int renderThreadTid = processInfo.mParent.getRenderThreadTid();
            appInfo.setTid(renderThreadTid);
            VSlog.d(this.TAG, "renderThreadTid:" + renderThreadTid + ",pid:" + appInfo.pid);
            if (renderThreadTid == 0) {
                return;
            }
            try {
                this.mSetVipTaskLevel.invoke(this.mVendorService, this.TAG, VIP_SEHED_TYPE_UI, Integer.valueOf(renderThreadTid), Integer.valueOf(this.mEnableVipSched));
                Process.setThreadGroup(renderThreadTid, 9);
            } catch (Exception e) {
                VSlog.e(this.TAG, "setRenderThreadTask error:" + e);
            }
        }
    }

    private void setThreadLevel(int tid, int enable) throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
        this.mSetVipTaskLevel = getSetVipTaskLevel();
        try {
            this.mSetVipTaskLevel.invoke(this.mVendorService, this.TAG, VIP_SEHED_TYPE_UI, Integer.valueOf(tid), Integer.valueOf(enable));
        } catch (Exception e) {
            VSlog.e(this.TAG, "setThreadLevel error:" + e);
        }
    }

    public void setGroup(int pid, int group, int oldGroup, String reason, int uid, String pkgName, boolean visible) {
        VSlog.d(this.TAG, "setGroup pid:" + pid + ",uid:" + uid + ",group:" + group + ",oldGroup:" + oldGroup + ",visible:" + visible + ",pkgName:" + pkgName + ",mAppMap:" + mAppMap.size());
        if (rejectSomeApp(pkgName)) {
            return;
        }
        if (group == 7 && oldGroup != 7) {
            AppInfo appInfo = updateAppMap(pid, 0, reason, pkgName, uid);
            if (appInfo != null) {
                appInfo.setIsTop(true);
                setThreadLevel(pid, this.mEnableVipSched);
                Process.setThreadGroup(pid, 9);
                setRenderThreadTask(appInfo);
                return;
            }
            return;
        }
        if (group != 7 && oldGroup == 7) {
            synchronized (this.mLock) {
                AppInfo appInfo2 = mAppMap.get(pid);
                if (appInfo2 != null) {
                    setThreadLevel(pid, this.mDisableVipSched);
                    if (appInfo2.tid != 0) {
                        setThreadLevel(appInfo2.tid, this.mDisableVipSched);
                    }
                    if (!"com.android.systemui".equals(pkgName) && !"com.android.launcher3".equals(pkgName)) {
                        appInfo2.recycle();
                        mAppMap.remove(pid);
                    }
                    appInfo2.setIsTop(false);
                }
            }
        }
    }

    private AppInfo updateAppMap(int pid, int type, String reason, String pkgName, int uid) {
        synchronized (this.mLock) {
            if (pid == 0) {
                return null;
            }
            AppInfo appInfo = mAppMap.get(pid);
            if (appInfo == null) {
                appInfo = AppInfo.obtain();
            }
            appInfo.updateInfo(uid, pid, type, pkgName, reason);
            mAppMap.put(pid, appInfo);
            return appInfo;
        }
    }

    public void handleProcessDied(int pid) {
        synchronized (this.mLock) {
            AppInfo appInfo = mAppMap.get(pid);
            if (appInfo != null) {
                VSlog.d(this.TAG, "handleProcessDied pid:" + appInfo.toString());
                mAppMap.remove(pid);
            }
        }
    }

    public static int ifNeedDelayedStart(String processName) {
        return processStartDelayMap.getOrDefault(processName, 0).intValue();
    }

    private static class AppInfo {
        private static final int MAX_POOL_SIZE = 10;
        private static AppInfo sPool;
        private static int spoolSize;
        private boolean isTop;
        private AppInfo next;
        private int pid;
        private String pkgName;
        private String reason;
        private int tid;
        private int type;
        private int uid;

        private AppInfo() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void setTid(int id) {
            this.tid = id;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void setIsTop(boolean top) {
            this.isTop = top;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void updateInfo(int uid, int pid, int type, String pkgName, String reason) {
            this.uid = uid;
            if (pid != 0) {
                this.pid = pid;
            }
            this.pkgName = pkgName;
            this.type = type;
            this.reason = reason;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public static AppInfo obtain() {
            if (sPool != null) {
                AppInfo info = sPool;
                sPool = info.next;
                info.next = null;
                spoolSize--;
                return info;
            }
            return new AppInfo();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void recycle() {
            if (spoolSize < 10) {
                this.next = sPool;
                sPool = this;
                spoolSize++;
            }
        }

        public String toString() {
            return "uid:" + this.uid + ",pid:" + this.pid + ",tid:" + this.tid + ",pkgName:" + this.pkgName + ",type:" + this.type + ",reason:" + this.reason + ",isTop:" + this.isTop + ",spoolSize:" + spoolSize;
        }
    }
}
