package com.vivo.services.qos.scene.list;

import android.content.Context;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.ArrayMap;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.qos.scene.BaseScene;
import com.vivo.services.qos.scene.SceneConstants;
import com.vivo.services.qos.util.DeviceUtils;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.time.Duration;
import java.util.Queue;
import java.util.concurrent.LinkedBlockingQueue;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NewActivityStartScene extends BaseScene {
    private boolean mFinishDrawing;
    private String mLastResumedActivity;
    private String mLastResumedPKG;
    private static final long SLIDING_RANGE_TIME = Duration.ofSeconds(150).toMillis();
    private static final Queue<Long> sRequestQueue = new LinkedBlockingQueue(150);
    private static final ArrayMap<String, Integer> sFromLauncherOrRecentCount = new ArrayMap<>();

    public NewActivityStartScene(int sceneId, String sceneName, Context context) {
        super(sceneId, sceneName, context);
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void active() {
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void inactive() {
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        pw.println("lastResumedPKG:" + this.mLastResumedPKG);
        pw.println("lastResumedActivity:" + this.mLastResumedActivity);
        pw.println("mFinishDrawing:" + this.mFinishDrawing);
        pw.println("fromLauncherOrRecentCount:" + sFromLauncherOrRecentCount.toString());
    }

    public void startFromLauncher(int uid, String packageName, boolean coldStart) {
        String str;
        VSlog.d(this.TAG, "startFromLauncher uid:" + uid + " packageName:" + packageName + " coldStart:" + coldStart + " lastResumedPKG:" + this.mLastResumedPKG);
        if (TextUtils.isEmpty(packageName) || packageName.equals(this.mLastResumedPKG)) {
            return;
        }
        Integer count = sFromLauncherOrRecentCount.getOrDefault(packageName, 0);
        sFromLauncherOrRecentCount.put(packageName, Integer.valueOf(count != null ? Integer.valueOf(count.intValue() + 1).intValue() : 1));
        if (coldStart) {
            str = SceneConstants.NEW_ACTIVITY_START_REASON_COLD_START;
        } else {
            str = SceneConstants.NEW_ACTIVITY_START_REASON_PACKAGE_SWITCH;
        }
        notifyActivityStart(0, str, packageName, "", true);
    }

    public void startFromRecentTasks(int uid, String packageName, boolean coldStart) {
        String str;
        VSlog.d(this.TAG, "startFromRecentTasks uid:" + uid + " packageName:" + packageName + " coldStart:" + coldStart + " lastResumedPKG:" + this.mLastResumedPKG);
        if (TextUtils.isEmpty(packageName) || packageName.equals(this.mLastResumedPKG)) {
            return;
        }
        Integer count = sFromLauncherOrRecentCount.getOrDefault(packageName, 0);
        sFromLauncherOrRecentCount.put(packageName, Integer.valueOf(count != null ? Integer.valueOf(count.intValue() + 1).intValue() : 1));
        if (coldStart) {
            str = SceneConstants.NEW_ACTIVITY_START_REASON_COLD_START;
        } else {
            str = SceneConstants.NEW_ACTIVITY_START_REASON_PACKAGE_SWITCH;
        }
        notifyActivityStart(1, str, packageName, "", true);
    }

    public void startFromUnKnown(String fromPackage, int uid, int pid, String packageName, String activity, boolean coldStart) {
        String str;
        VSlog.d(this.TAG, "startFromUnKnown fromPackage:" + fromPackage + " uid:" + uid + " pid:" + pid + " packageName:" + packageName + " activity:" + activity + " coldStart:" + coldStart + " lastResumedPKG:" + this.mLastResumedPKG + " lastResumedActivity:" + this.mLastResumedActivity);
        if (TextUtils.isEmpty(packageName) || uid < 1000 || TextUtils.isEmpty(activity)) {
            return;
        }
        Integer count = sFromLauncherOrRecentCount.getOrDefault(packageName, 0);
        if (count == null || count.intValue() <= 0) {
            sFromLauncherOrRecentCount.remove(packageName);
            if (packageName.equals(this.mLastResumedPKG) && coldStart) {
                return;
            }
            if (coldStart) {
                str = SceneConstants.NEW_ACTIVITY_START_REASON_COLD_START;
            } else if (isActivitySwitch(fromPackage, packageName)) {
                str = SceneConstants.NEW_ACTIVITY_START_REASON_ACTIVITY_SWITCH;
            } else {
                str = SceneConstants.NEW_ACTIVITY_START_REASON_PACKAGE_SWITCH;
            }
            notifyActivityStart(-1, str, packageName, activity, true);
            return;
        }
        VSlog.d(this.TAG, "startFromUnKnown skip. packageName:" + packageName + " count:" + count);
        this.mLastResumedPKG = packageName;
        Integer count2 = Integer.valueOf(count.intValue() - 1);
        if (count2.intValue() == 0) {
            sFromLauncherOrRecentCount.remove(packageName);
        } else {
            sFromLauncherOrRecentCount.put(packageName, count2);
        }
    }

    public void activityResume(int uid, int pid, String packageName, String activity) {
        VSlog.d(this.TAG, "activityResume uid:" + uid + " pid:" + pid + " packageName:" + packageName + " activity:" + activity + " lastResumedPKG:" + this.mLastResumedPKG + " lastResumedActivity:" + this.mLastResumedActivity);
        if (TextUtils.isEmpty(packageName) || uid < 1000 || TextUtils.isEmpty(activity)) {
            return;
        }
        this.mLastResumedPKG = packageName;
        this.mLastResumedActivity = activity;
    }

    public void finishDrawing(int uid, int pid, String pkgName) {
        VSlog.d(this.TAG, "finishDrawing uid:" + uid + " pid:" + pid + " pkgName:" + pkgName + " lastResumedPKG:" + this.mLastResumedPKG + " finishDrawing:" + this.mFinishDrawing);
        if (!TextUtils.isEmpty(pkgName) && pkgName.equals(this.mLastResumedPKG) && !this.mFinishDrawing) {
            this.mFinishDrawing = true;
        }
    }

    public void onSlideUpScene(int routeId, String target) {
        if (routeId == 2) {
            if (VBoostEventConstants.SLIDE_UP_SCENE_TARGET_LAUNCHER.equals(target) || VBoostEventConstants.SLIDE_UP_SCENE_TARGET_RECENT_TASKS.equals(target)) {
                String launcherName = DeviceUtils.isOverSea() ? "com.android.launcher3" : "com.bbk.launcher2";
                goToLauncherFromSlideUp(target, launcherName);
            }
        }
    }

    public void onLauncherIconAnimation(boolean begin, boolean isStartApp) {
        if (!isStartApp && begin) {
            String launcherName = DeviceUtils.isOverSea() ? "com.android.launcher3" : "com.bbk.launcher2";
            goToLauncherFromAppExit(launcherName);
        }
    }

    public void notifyRecentAnimationClose() {
        String launcherName = DeviceUtils.isOverSea() ? "com.android.launcher3" : "com.bbk.launcher2";
        VSlog.d(this.TAG, "goHome. notifyRecentAnimationClose launcherName:" + launcherName + " lastResumedPKG:" + this.mLastResumedPKG);
        if (launcherName.equals(this.mLastResumedPKG)) {
            return;
        }
        notifyActivityStart(-1, SceneConstants.NEW_ACTIVITY_START_REASON_PACKAGE_SWITCH, launcherName, "", false);
    }

    private void goToLauncherFromSlideUp(String target, String launcherName) {
        VSlog.d(this.TAG, "goToLauncherFromSlideUp target:" + target + " launcherName:" + launcherName + " lastResumedPKG:" + this.mLastResumedPKG);
        if (launcherName.equals(this.mLastResumedPKG)) {
            return;
        }
        notifyActivityStart(-1, SceneConstants.NEW_ACTIVITY_START_REASON_PACKAGE_SWITCH, launcherName, "", false);
    }

    private void goToLauncherFromAppExit(String launcherName) {
        VSlog.d(this.TAG, "goToLauncherFromAppExit launcherName:" + launcherName + " lastResumedPKG:" + this.mLastResumedPKG);
        if (launcherName.equals(this.mLastResumedPKG)) {
            return;
        }
        notifyActivityStart(-1, SceneConstants.NEW_ACTIVITY_START_REASON_PACKAGE_SWITCH, launcherName, "", false);
    }

    private boolean isActivitySwitch(String fromPackage, String pkgName) {
        if (TextUtils.isEmpty(fromPackage) && (("com.bbk.launcher2".equals(pkgName) || "com.android.launcher3".equals(pkgName)) && TextUtils.equals(pkgName, this.mLastResumedPKG))) {
            return true;
        }
        return TextUtils.equals(fromPackage, pkgName) && TextUtils.equals(pkgName, this.mLastResumedPKG);
    }

    private void notifyActivityStart(int type, String reason, String packageName, String activity, boolean add) {
        this.mLastResumedPKG = packageName;
        if (!SceneConstants.NEW_ACTIVITY_START_REASON_ACTIVITY_SWITCH.equals(reason)) {
            this.mFinishDrawing = false;
        } else if (!this.mFinishDrawing) {
            VSlog.w(this.TAG, "not finishDrawing type:" + type + " reason:" + reason + " packageName:" + packageName + " activity:" + activity);
            return;
        }
        if ("com.android.launcher3".equals(packageName) || "com.bbk.launcher2".equals(packageName)) {
            String str = packageName;
            VSlog.d(this.TAG, "skip packageName:" + str);
        } else {
            onSceneChangeNotify(-1, -1, true, -1, -1, -1, packageName, null, activity, type, reason, total(add));
        }
    }

    private int total(boolean add) {
        int size;
        synchronized (sRequestQueue) {
            long requestTime = SystemClock.elapsedRealtime();
            while (!sRequestQueue.isEmpty()) {
                Long beforeRequestTime = sRequestQueue.peek();
                if (beforeRequestTime != null) {
                    long gap = requestTime - beforeRequestTime.longValue();
                    if (gap <= SLIDING_RANGE_TIME && gap >= 0) {
                        break;
                    }
                    sRequestQueue.poll();
                } else {
                    sRequestQueue.poll();
                }
            }
            if (add) {
                try {
                    sRequestQueue.add(Long.valueOf(requestTime));
                } catch (Exception e) {
                }
            }
            size = sRequestQueue.size();
        }
        return size;
    }
}
