package com.vivo.services.qos.test.list;

import android.content.ContentValues;
import android.content.Context;
import android.os.Bundle;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.Trace;
import android.text.TextUtils;
import android.util.ArrayMap;
import com.android.server.wm.VivoMultiWindowConfig;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.test.BaseTest;
import com.vivo.services.qos.util.DeviceUtils;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.vboost.VBoostConstants;
import com.vivo.services.vboost.VBoostInjectorImpl;
import java.io.BufferedReader;
import java.io.FileDescriptor;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.Iterator;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;
import vivo.app.epm.ExceptionPolicyManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AppLaunchTimeTest extends BaseTest implements ISceneListener {
    private static final AppLaunchInfo sInfo = new AppLaunchInfo();
    private static final AppLaunchConfig sConfig = new AppLaunchConfig();

    public AppLaunchTimeTest(Context context) {
        super(context);
    }

    @Override // com.vivo.services.qos.test.BaseTest
    protected void active() {
        SystemProperties.set(ISystemPropKey.EPM_TRACE_TYPE_STATUS, "64");
        QoSManager.getInstance().registerScene(1, this);
        QoSManager.getInstance().registerScene(3, this);
    }

    @Override // com.vivo.services.qos.test.BaseTest
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(1, this);
        QoSManager.getInstance().unRegisterScene(3, this);
        SystemProperties.set(ISystemPropKey.EPM_TRACE_TYPE_STATUS, "61564");
    }

    @Override // com.vivo.services.qos.test.BaseTest
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        int i;
        if (sceneId != 1) {
            i = type;
            if (sceneId == 3 && begin && "com.android.launcher3".equals(pkgName)) {
                notifyAppStartP0End();
            }
        } else {
            if (!begin && !TextUtils.isEmpty(processName) && !TextUtils.isEmpty(className)) {
                notifyActivityIdle(processName, className, type < 4 ? type : 1);
                return;
            }
            i = type;
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    public void notifyAppStart(String packageName) {
        if (!TextUtils.isEmpty(packageName)) {
            notifyAppLaunch(packageName, "", -1, true);
        }
    }

    public void notifyAppFirstFrameEnd() {
        final long nowTime = SystemClock.elapsedRealtimeNanos();
        this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.test.list.AppLaunchTimeTest$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                AppLaunchTimeTest.lambda$notifyAppFirstFrameEnd$0(nowTime);
            }
        });
    }

    static /* synthetic */ void lambda$notifyAppFirstFrameEnd$0(long nowTime) {
        synchronized (sInfo) {
            sInfo.appFirstFrameEnd(nowTime);
        }
    }

    public void notifyAppStartP0End() {
        final long nowTime = SystemClock.elapsedRealtimeNanos();
        this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.test.list.AppLaunchTimeTest$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                AppLaunchTimeTest.lambda$notifyAppStartP0End$1(nowTime);
            }
        });
    }

    static /* synthetic */ void lambda$notifyAppStartP0End$1(long nowTime) {
        synchronized (sInfo) {
            sInfo.appStartP0End(nowTime);
        }
    }

    public void notifyAppStartP0Start() {
        final long nowTime = SystemClock.elapsedRealtimeNanos();
        this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.test.list.AppLaunchTimeTest$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                AppLaunchTimeTest.lambda$notifyAppStartP0Start$2(nowTime);
            }
        });
    }

    static /* synthetic */ void lambda$notifyAppStartP0Start$2(long nowTime) {
        synchronized (sInfo) {
            sInfo.appStartP0Start(nowTime);
        }
    }

    private void notifyActivityIdle(String processName, String activityName, int startType) {
        notifyAppLaunch(processName, activityName, startType, false);
    }

    private void notifyAppLaunch(final String processName, final String activityName, final int startType, final boolean start) {
        if (!"com.bbk.launcher2".equals(processName) && !"com.android.launcher3".equals(processName) && !"com.google.android.permissioncontroller".equals(processName) && !"com.android.permissioncontroller".equals(processName)) {
            final long nowTime = SystemClock.elapsedRealtimeNanos();
            if (start && Trace.isTagEnabled(64L)) {
                Trace.asyncTraceBegin(64L, "LaunchingApp:" + processName, 0);
            }
            this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.test.list.AppLaunchTimeTest$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() throws Throwable {
                    this.f$0.lambda$notifyAppLaunch$3(processName, activityName, start, nowTime, startType);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyAppLaunch$3(String pkgName, String activity, boolean finalStart, long nowTime, int finalStartType) throws Throwable {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "notifyAppLaunch processName:" + pkgName + " activityName:" + (TextUtils.isEmpty(activity) ? "null" : activity) + " start:" + finalStart + " nowTime = " + nowTime);
        }
        int activityCount = -1;
        int type = 1;
        synchronized (sInfo) {
            if (finalStart) {
                sInfo.appStartBegin(pkgName, nowTime);
            } else {
                activityCount = sInfo.addActivityCount(pkgName, activity, finalStartType);
                type = sInfo.getStartType();
            }
        }
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "notifyAppLaunch processName:" + pkgName + " activityName:" + (TextUtils.isEmpty(activity) ? "null" : activity) + " activityCount:" + activityCount);
        }
        if (activityCount > 0) {
            int count = sConfig.getActivityCount(pkgName, type);
            if (QoSConfigManager.DEBUG) {
                VSlog.d(this.TAG, pkgName + "notifyAppLaunch activityCount:" + activityCount + " configCount:" + count);
            }
            if ((activityCount == 1 && count <= 1) || (activityCount > 1 && activityCount == count)) {
                notifyAppLaunchEnd(pkgName, activity, nowTime);
            }
        }
    }

    private void notifyAppLaunchEnd(String packageName, String activityName, long appStartEndTime) throws Throwable {
        int startType;
        long p0Time;
        long launchTime;
        synchronized (sInfo) {
            try {
                startType = sInfo.getStartType();
                p0Time = sInfo.getP0Time();
                launchTime = sInfo.getLaunchTime();
                sInfo.resetLaunchInfo();
            } catch (Throwable th) {
                th = th;
                while (true) {
                    try {
                        throw th;
                    } catch (Throwable th2) {
                        th = th2;
                    }
                }
            }
        }
        if (startType <= 0 || p0Time <= 0 || launchTime <= 0) {
            if (QoSConfigManager.DEBUG) {
                VSlog.d(this.TAG, packageName + "notifyAppLaunchEnd return! startType = " + startType + " p0Time = " + p0Time + " launchTime = " + launchTime);
                return;
            }
            return;
        }
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "notifyAppLaunchEnd p0Time:" + p0Time + " launchTime:" + launchTime + " startType:" + startType + " pkgName:" + packageName + " activityName:" + activityName);
        }
        int maxLaunchGap = sConfig.getMaxLaunchGap(packageName, startType);
        if (maxLaunchGap != -1 && maxLaunchGap <= TimeUnit.NANOSECONDS.toMillis(launchTime)) {
            VSlog.w(this.TAG, packageName + "maxLaunchGap:" + maxLaunchGap + "ms is less than launchTime:" + launchTime + "ns");
            return;
        }
        if (Trace.isTagEnabled(64L)) {
            Trace.asyncTraceEnd(64L, "LaunchingApp:" + packageName, 0);
        }
        sendAppLaunchTimeScene(p0Time, launchTime, startType, packageName, activityName);
        catTrace(p0Time, launchTime, startType, packageName, activityName);
    }

    private void sendAppLaunchTimeScene(long p0Time, long launchTime, int startType, String pkgName, String activityName) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "sendAppLaunchTimeScene p0Time:" + p0Time + " launchTime:" + launchTime + " startType:" + startType + " pkgName:" + pkgName + " activityName:" + activityName);
        }
        Bundle params = new Bundle();
        params.putLong("p0Time", p0Time);
        params.putLong("launchTime", launchTime);
        params.putInt(QoSConstants.BUNDLE_KEY_START_TYPE, startType);
        params.putString(VBoostConstants.BUNDLE_KEY_PKG_NAME, pkgName);
        params.putString("activityName", activityName);
        VBoostInjectorImpl.getInstance().notifySceneState(1000, params);
    }

    private void catTrace(long p0Time, long launchTime, int startType, String pkgName, String activityName) {
        int p0Gap = sConfig.getP0Gap(pkgName);
        int startGap = sConfig.getStartGap(pkgName, startType);
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "catTrace p0Gap:" + p0Gap + " startGap:" + startGap + " pkgName = " + pkgName + " activityName:" + activityName);
        }
        if ((p0Gap != -1 && p0Gap <= TimeUnit.NANOSECONDS.toMillis(p0Time)) || (startGap != -1 && startGap <= TimeUnit.NANOSECONDS.toMillis(launchTime))) {
            long now = SystemClock.elapsedRealtime();
            ContentValues cv = new ContentValues();
            cv.put("jank_type", (Integer) 20);
            cv.put("p0Time", Long.valueOf(p0Time));
            cv.put("launchTime", Long.valueOf(launchTime));
            cv.put(QoSConstants.BUNDLE_KEY_START_TYPE, Integer.valueOf(startType));
            cv.put(VBoostConstants.BUNDLE_KEY_PKG_NAME, pkgName);
            cv.put("activityName", activityName);
            ExceptionPolicyManager.getInstance().reportEvent(2001, now, cv);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static class AppLaunchInfo {
        private static final int APP_START_TYPE_COLD_START = 1;
        private static final int APP_START_TYPE_NONE = 0;
        private int activityCount;
        private long appStartEndTime;
        private long appStartTime;
        private String lastActivityName;
        private long p0EndTime;
        private long p0StartTime;
        private String packageName;
        private int startType;

        private AppLaunchInfo() {
            resetLaunchInfo();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void appStartBegin(String packageName, long appStartBeginTime) {
            if (TextUtils.isEmpty(packageName) || appStartBeginTime <= 0 || packageName.equals(this.packageName) || this.appStartTime > 0) {
                return;
            }
            resetLaunchInfo();
            this.packageName = packageName;
            this.appStartTime = appStartBeginTime;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void appFirstFrameEnd(long endTime) {
            if (this.appStartEndTime > 0 || endTime <= 0 || endTime < this.appStartTime) {
                VSlog.d("AppLaunchTimeTest", "notifyAppStartEnd error, appStartEndTime:" + this.appStartEndTime + " endTime = " + endTime + " appStartTime = " + this.appStartTime);
            } else {
                this.appStartEndTime = endTime;
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void appStartP0End(long p0EndTime) {
            if (p0EndTime <= 0) {
                return;
            }
            this.p0EndTime = p0EndTime;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void appStartP0Start(long p0StartTime) {
            if (p0StartTime <= 0) {
                return;
            }
            this.p0StartTime = p0StartTime;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public int addActivityCount(String packageName, String activityName, int startType) {
            if (!TextUtils.isEmpty(packageName) && packageName.equals(this.packageName) && !TextUtils.isEmpty(activityName) && !activityName.equals(this.lastActivityName)) {
                this.lastActivityName = activityName;
                int i = this.activityCount + 1;
                this.activityCount = i;
                if (i == 1) {
                    this.startType = startType != 0 ? startType : 1;
                }
                return this.activityCount;
            }
            return 0;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public long getLaunchTime() {
            if (QoSConfigManager.DEBUG) {
                VSlog.d("AppLaunchTimeTest", "getLaunchTime, appStartTime = " + this.appStartTime + " appStartEndTime = " + this.appStartEndTime);
            }
            if (this.appStartTime <= 0 || this.appStartEndTime <= this.appStartTime) {
                return 0L;
            }
            return this.appStartEndTime - this.appStartTime;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public long getP0Time() {
            if (this.p0StartTime <= 0 || this.p0EndTime <= this.p0StartTime) {
                return 0L;
            }
            return this.p0EndTime - this.p0StartTime;
        }

        private long getAppLaunchTimeAndRest(String packageName, long appStartEndTime) {
            long launchTime;
            if (TextUtils.isEmpty(packageName) || appStartEndTime <= 0 || appStartEndTime <= this.appStartTime || appStartEndTime <= this.p0EndTime) {
                launchTime = 0;
            } else {
                launchTime = appStartEndTime - this.appStartTime;
            }
            resetLaunchInfo();
            return launchTime;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public int getStartType() {
            return this.startType;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void resetLaunchInfo() {
            this.packageName = null;
            this.lastActivityName = null;
            this.startType = 0;
            this.activityCount = 0;
            this.appStartTime = 0L;
            this.p0EndTime = 0L;
            this.appStartEndTime = 0L;
        }
    }

    private static class AppLaunchConfig {
        private static final ArrayMap<String, int[]> sConfigMap = new ArrayMap<>();
        private JSONObject mJSONObject;

        private AppLaunchConfig() {
            try {
                String config = loadAssetFile();
                if (!TextUtils.isEmpty(config)) {
                    this.mJSONObject = new JSONObject(config);
                }
            } catch (Exception e) {
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public synchronized int getP0Gap(String pkgName) {
            return getConfig(pkgName, 0);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public synchronized int getStartGap(String pkgName, int startType) {
            return getConfig(pkgName, startType);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public synchronized int getActivityCount(String pkgName, int startType) {
            int index;
            if (startType == 1) {
                index = 4;
            } else {
                if (startType != 3) {
                    return -1;
                }
                index = 5;
            }
            return getConfig(pkgName, index);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public synchronized int getMaxLaunchGap(String pkgName, int startType) {
            int index;
            if (startType == 1) {
                index = 6;
            } else {
                if (startType != 3) {
                    return -1;
                }
                index = 7;
            }
            return getConfig(pkgName, index);
        }

        private int getConfig(String pkgName, int index) {
            JSONArray array;
            JSONObject pkgJson;
            JSONArray array2;
            if (QoSConfigManager.DEBUG) {
                VSlog.d("AppLaunchTimeTest", "getConfig pkgName:" + pkgName + " index:" + index + " mJSONObject = " + this.mJSONObject);
            }
            if (!TextUtils.isEmpty(pkgName) && index >= 0 && index <= 7) {
                synchronized (sConfigMap) {
                    int[] config = sConfigMap.get(pkgName);
                    if (config != null && config.length == 8) {
                        return config[index];
                    }
                    int[] config2 = new int[8];
                    for (int i = 0; i < 8; i++) {
                        config2[i] = -1;
                    }
                    sConfigMap.put(pkgName, config2);
                    if (this.mJSONObject != null) {
                        Iterator<String> iterator = this.mJSONObject.keys();
                        while (iterator.hasNext()) {
                            String packageName = iterator.next();
                            if (!TextUtils.isEmpty(packageName) && packageName.equals(pkgName) && (pkgJson = this.mJSONObject.optJSONObject(pkgName)) != null) {
                                Iterator<String> iterator2 = pkgJson.keys();
                                while (iterator2.hasNext()) {
                                    String lists = iterator2.next();
                                    if (!TextUtils.isEmpty(lists) && Arrays.asList(lists.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)).contains(DeviceUtils.getModel()) && (array2 = pkgJson.optJSONArray(lists)) != null && array2.length() == 8) {
                                        for (int i2 = 0; i2 < 8; i2++) {
                                            config2[i2] = array2.optInt(i2, -1);
                                        }
                                        return config2[index];
                                    }
                                }
                                JSONArray commonArray = pkgJson.optJSONArray("common");
                                if (commonArray != null && commonArray.length() == 8) {
                                    for (int i3 = 0; i3 < 8; i3++) {
                                        config2[i3] = commonArray.optInt(i3, -1);
                                    }
                                    return config2[index];
                                }
                            }
                        }
                        JSONObject defaultJson = this.mJSONObject.optJSONObject(VivoMultiWindowConfig.KEY_DEFAULT);
                        if (defaultJson != null) {
                            Iterator<String> iterator3 = defaultJson.keys();
                            while (iterator3.hasNext()) {
                                String lists2 = iterator3.next();
                                if (!TextUtils.isEmpty(lists2) && Arrays.asList(lists2.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)).contains(SystemProperties.get(DeviceUtils.getModel())) && (array = defaultJson.optJSONArray(lists2)) != null && array.length() == 8) {
                                    for (int i4 = 0; i4 < 8; i4++) {
                                        config2[i4] = array.optInt(i4, -1);
                                    }
                                    return config2[index];
                                }
                            }
                            JSONArray commonArray2 = defaultJson.optJSONArray("common");
                            if (commonArray2 != null && commonArray2.length() == 8) {
                                for (int i5 = 0; i5 < 8; i5++) {
                                    config2[i5] = commonArray2.optInt(i5, -1);
                                }
                                return config2[index];
                            }
                        }
                    }
                }
            }
            return -1;
        }

        private String loadAssetFile() throws IOException {
            try {
                BufferedReader bufferedReader = new BufferedReader(new FileReader("/data/bbkcore/QoSAppLaunchTestConfig.json"));
                try {
                    StringBuilder builder = new StringBuilder();
                    while (true) {
                        String line = bufferedReader.readLine();
                        if (line != null) {
                            builder.append(line);
                        } else {
                            String string = builder.toString();
                            bufferedReader.close();
                            return string;
                        }
                    }
                } finally {
                }
            } catch (Exception e) {
                return "";
            }
        }
    }
}
