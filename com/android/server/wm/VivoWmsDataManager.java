package com.android.server.wm;

import android.content.ComponentName;
import android.os.Handler;
import android.os.Looper;
import android.util.ArraySet;
import com.android.server.LocalServices;
import com.android.server.wm.VivoWmsConfigManager;
import com.vivo.services.autorecover.SystemAutoRecoverManagerInternal;
import com.vivo.services.nps.statistics.DisplayRotationExceptionInfo;
import com.vivo.services.nps.statistics.FwNpsMetricsInfo;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Random;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class VivoWmsDataManager {
    private static final String TAG = "WmsDataManager";
    private static VivoWmsDataManager mInstance = null;
    private final Object mLock = new Object();
    private final ArraySet<DisplayRotationDataRecord> mRotationDataList = new ArraySet<>();
    private final ArrayList<String> mRotationAppStringList = new ArrayList<>();
    private final ArrayList<FwNpsMetricsInfo> mRotaionMetrics = new ArrayList<>();
    private final Looper mMainLooper = VivoWmsConfigManager.WmsConfigThread.getHandler().getLooper();
    private Handler mHandler = new Handler(this.mMainLooper);

    public static synchronized VivoWmsDataManager getInstance() {
        VivoWmsDataManager vivoWmsDataManager;
        synchronized (VivoWmsDataManager.class) {
            if (mInstance == null) {
                mInstance = new VivoWmsDataManager();
            }
            vivoWmsDataManager = mInstance;
        }
        return vivoWmsDataManager;
        return vivoWmsDataManager;
    }

    private VivoWmsDataManager() {
    }

    private static class WmsDataRecord {
        String packageName;
        long time;

        WmsDataRecord(long _time, String _packageName) {
            this.time = _time;
            this.packageName = _packageName;
        }
    }

    private void dispatch(Runnable runnable) {
        if (this.mMainLooper.isCurrentThread()) {
            runnable.run();
        } else {
            this.mHandler.post(runnable);
        }
    }

    private class DisplayRotationDataRecord extends WmsDataRecord {
        long mRotationTimeSpent;
        ComponentName sComponent;
        String sFreezeReason;
        String sRotationChanged;

        DisplayRotationDataRecord(long time, String packageName, String freezeReason, ComponentName component, String rotationChanged, long rotationTimeSpent) {
            super(time, packageName);
            this.sFreezeReason = freezeReason;
            this.sComponent = component;
            this.sRotationChanged = rotationChanged;
            this.mRotationTimeSpent = rotationTimeSpent;
        }

        public long getTime() {
            return this.time;
        }

        public String getPackageName() {
            return this.packageName;
        }

        public String getFreezeReason() {
            return this.sFreezeReason;
        }

        public ComponentName getComponent() {
            return this.sComponent;
        }

        public String getRotationChanged() {
            return this.sRotationChanged;
        }

        public long getRotationTimeSpentTime() {
            return this.mRotationTimeSpent;
        }

        public String toString() {
            return "packageName=" + this.packageName + ",component=" + this.sComponent.flattenToShortString() + ",time=" + new SimpleDateFormat("HH:mm:ss.SSS").format(Long.valueOf(this.time)) + ",freezeReason=" + this.sFreezeReason + ",rotationChanged=" + this.sRotationChanged + ",rotationTimeSpent=" + this.mRotationTimeSpent + " ";
        }
    }

    public void addDisplayRotationInfoToHistory(final long time, final String packageName, final String freezeReason, final ComponentName component, final String rotationChanged, final long rotationTimeSpent) {
        dispatch(new Runnable() { // from class: com.android.server.wm.VivoWmsDataManager$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$addDisplayRotationInfoToHistory$0(packageName, time, freezeReason, component, rotationChanged, rotationTimeSpent);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addDisplayRotationInfoToHistory$0(String packageName, long time, String freezeReason, ComponentName component, String rotationChanged, long rotationTimeSpent) {
        synchronized (this.mLock) {
            if (!this.mRotationAppStringList.contains(packageName)) {
                this.mRotationAppStringList.add(packageName);
            }
            DisplayRotationDataRecord record = new DisplayRotationDataRecord(time, packageName, freezeReason, component, rotationChanged, rotationTimeSpent);
            this.mRotationDataList.add(record);
        }
    }

    public void reportRotationDataToNPS() {
        dispatch(new Runnable() { // from class: com.android.server.wm.VivoWmsDataManager$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$reportRotationDataToNPS$1();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$reportRotationDataToNPS$1() {
        synchronized (this.mLock) {
            if (!this.mRotationDataList.isEmpty() && !this.mRotationAppStringList.isEmpty()) {
                ArrayList<DisplayRotationDataRecord> tmpAppDataList = new ArrayList<>();
                for (int i = 0; i < this.mRotationAppStringList.size(); i++) {
                    for (int j = 0; j < this.mRotationDataList.size(); j++) {
                        DisplayRotationDataRecord info = this.mRotationDataList.valueAt(j);
                        if (this.mRotationAppStringList.get(i).equals(info.getPackageName())) {
                            tmpAppDataList.add(info);
                        }
                    }
                    int randomValue = new Random().nextInt(tmpAppDataList.size());
                    DisplayRotationDataRecord record = tmpAppDataList.get(randomValue);
                    DisplayRotationExceptionInfo exceptionInfo = new DisplayRotationExceptionInfo();
                    exceptionInfo.setOccurredTime(record.getTime());
                    exceptionInfo.setActualTimeSpent(record.getRotationTimeSpentTime());
                    exceptionInfo.setExceptionTopRunningActivity(record.getComponent().flattenToShortString());
                    exceptionInfo.setTopPackageName(record.getPackageName());
                    exceptionInfo.setLongFreezeReason(record.getFreezeReason());
                    exceptionInfo.setRotationChanged(record.getRotationChanged());
                    exceptionInfo.setReason(DisplayRotationExceptionInfo.ROTATE_DATA_DAILY);
                    this.mRotaionMetrics.add(exceptionInfo);
                    tmpAppDataList.clear();
                }
            }
            if (!this.mRotaionMetrics.isEmpty()) {
                try {
                    ((SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class)).scheduleFwNpsMetrics(this.mRotaionMetrics);
                } catch (Exception e) {
                    VSlog.d(TAG, "scheduleFwNpsInfo cause exception: " + e);
                }
                this.mRotationAppStringList.clear();
                this.mRotationDataList.clear();
                this.mRotaionMetrics.clear();
            } else {
                this.mRotationAppStringList.clear();
                this.mRotationDataList.clear();
                this.mRotaionMetrics.clear();
            }
        }
    }

    void dumpWmsDataHistory(PrintWriter pw) {
        pw.println("");
        pw.println("************************* WMS DATA HISTORY *************************");
        synchronized (this.mLock) {
            if (!this.mRotationDataList.isEmpty()) {
                pw.println("");
                pw.println("---------- Part Rotation ----------");
                for (int i = 0; i < this.mRotationDataList.size(); i++) {
                    DisplayRotationDataRecord info = this.mRotationDataList.valueAt(i);
                    pw.println("Data #" + (i + 1) + ": " + info);
                }
            }
        }
    }
}
