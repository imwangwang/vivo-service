package com.android.server.display.color.displayenhance;

import android.os.Handler;
import android.os.SystemClock;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.vivo.vcodetransbase.EventTransfer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DataReportNova {
    private static final int MILLILS_OF_DAY = 2000;
    public static final String MODULE_ID = "F601";
    public static final String REPORT_APP_DURATION_KEY = "duration";
    public static final String REPORT_APP_END_TEMP_KEY = "eboard";
    public static final String REPORT_APP_END_TIME_KEY = "et";
    public static final String REPORT_APP_END_TYPE_KEY = "end_type";
    public static final String REPORT_APP_NAME_KEY = "app_name";
    public static final String REPORT_APP_PKG_KEY = "app_pkg";
    public static final String REPORT_APP_START_TEMP_KEY = "sboard";
    public static final String REPORT_APP_START_TIME_KEY = "st";
    public static final String REPORT_MAIN_SWITCH_STATE_ID_KEY = "sw_st";
    public static final String REPORT_MEMC_DURATION = "F601|10001";
    public static final String REPORT_NR_DURATION = "F601|10003";
    public static final String REPORT_SDR2HDR_DURATION = "F601|10002";
    private static final String TAG = "DataReportNova";
    private Handler mHandler;
    private static final SimpleDateFormat mSdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    private static Date mDate = new Date();
    private String mPackageName = "";
    private long mMemcStartTime = 0;
    private long mSdr2hdrStartTime = 0;
    private long mNrStartTime = 0;
    private Object mLock = new Object();
    public Map<String, String> mMemcDataMap = new HashMap();
    public Map<String, String> mSdr2hdrDataMap = new HashMap();
    public Map<String, String> mNrDataMap = new HashMap();
    final Runnable mReportDataRunnable = new Runnable() { // from class: com.android.server.display.color.displayenhance.DataReportNova$$ExternalSyntheticLambda0
        @Override // java.lang.Runnable
        public final void run() {
            this.f$0.lambda$new$0();
        }
    };

    public DataReportNova(Handler handler) {
        this.mHandler = handler;
    }

    /* renamed from: reportData, reason: merged with bridge method [inline-methods] */
    public void lambda$new$0() {
        synchronized (this.mLock) {
            VSlog.d(TAG, "reportData: memc.size = " + this.mMemcDataMap.size() + ", sdr2hdr.size = " + this.mSdr2hdrDataMap.size() + ", nr.size = " + this.mNrDataMap.size());
            if (this.mMemcDataMap.size() >= 8) {
                EventTransfer.getInstance().singleEvent(MODULE_ID, REPORT_MEMC_DURATION, System.currentTimeMillis(), 0L, this.mMemcDataMap);
            }
            if (this.mSdr2hdrDataMap.size() >= 8) {
                EventTransfer.getInstance().singleEvent(MODULE_ID, REPORT_SDR2HDR_DURATION, System.currentTimeMillis(), 0L, this.mSdr2hdrDataMap);
            }
            if (this.mNrDataMap.size() >= 8) {
                EventTransfer.getInstance().singleEvent(MODULE_ID, REPORT_NR_DURATION, System.currentTimeMillis(), 0L, this.mNrDataMap);
            }
            VSlog.d(TAG, "reportData data, clear!");
            this.mMemcDataMap.clear();
            this.mSdr2hdrDataMap.clear();
            this.mNrDataMap.clear();
        }
    }

    public void beginCollectData(String pkgName, String appName, int memc, int sdr2hdr, int nr, int startTemp) {
        synchronized (this.mLock) {
            VSlog.d(TAG, "beginCollectData pkgName = " + pkgName + ", appName = " + appName + ", memc = " + memc + ", sdr2hdr = " + sdr2hdr + ", nr = " + nr + ", startTemp = " + startTemp);
            this.mMemcDataMap.clear();
            this.mSdr2hdrDataMap.clear();
            this.mNrDataMap.clear();
            this.mPackageName = pkgName;
            this.mMemcStartTime = -1L;
            this.mSdr2hdrStartTime = -1L;
            this.mNrStartTime = -1L;
            mDate.setTime(System.currentTimeMillis());
            String startDate = mSdf.format(mDate);
            if (memc > 0) {
                this.mMemcStartTime = SystemClock.elapsedRealtime();
                this.mMemcDataMap.put(REPORT_APP_PKG_KEY, this.mPackageName);
                this.mMemcDataMap.put("app_name", appName);
                this.mMemcDataMap.put(REPORT_APP_START_TIME_KEY, startDate);
                this.mMemcDataMap.put(REPORT_APP_START_TEMP_KEY, String.valueOf(startTemp));
            }
            if (sdr2hdr > 0) {
                this.mSdr2hdrStartTime = SystemClock.elapsedRealtime();
                this.mSdr2hdrDataMap.put(REPORT_APP_PKG_KEY, this.mPackageName);
                this.mSdr2hdrDataMap.put("app_name", appName);
                this.mSdr2hdrDataMap.put(REPORT_APP_START_TIME_KEY, startDate);
                this.mSdr2hdrDataMap.put(REPORT_APP_START_TEMP_KEY, String.valueOf(startTemp));
            }
            if (nr > 0) {
                this.mNrStartTime = SystemClock.elapsedRealtime();
                this.mNrDataMap.put(REPORT_APP_PKG_KEY, this.mPackageName);
                this.mNrDataMap.put("app_name", appName);
                this.mNrDataMap.put(REPORT_APP_START_TIME_KEY, startDate);
                this.mNrDataMap.put(REPORT_APP_START_TEMP_KEY, String.valueOf(startTemp));
            }
        }
    }

    public boolean endCollectData(String endType, int endTemp) {
        boolean result;
        synchronized (this.mLock) {
            long endTime = SystemClock.elapsedRealtime();
            mDate.setTime(System.currentTimeMillis());
            String endDate = mSdf.format(mDate);
            result = false;
            if (this.mMemcStartTime > 0 && endTime - this.mMemcStartTime > VivoNetEvolve.RETRY_INTERVAL_UNIT) {
                long duration = (long) Math.ceil((endTime - this.mMemcStartTime) / 1000);
                if (this.mMemcDataMap.containsKey("duration")) {
                    String time = this.mMemcDataMap.get("duration");
                    duration = Integer.parseInt(time) + duration;
                }
                this.mMemcDataMap.put("duration", String.valueOf(duration));
                this.mMemcDataMap.put(REPORT_APP_END_TYPE_KEY, endType);
                this.mMemcDataMap.put(REPORT_APP_END_TIME_KEY, endDate);
                this.mMemcDataMap.put(REPORT_APP_END_TEMP_KEY, String.valueOf(endTemp));
                this.mMemcStartTime = 0L;
                VSlog.d(TAG, "endCollectData memc duration = " + duration + ", endType = " + endType + ", endTemp = " + endTemp + ", endDate = " + endDate);
                result = true;
            }
            if (this.mSdr2hdrStartTime > 0 && endTime - this.mSdr2hdrStartTime > VivoNetEvolve.RETRY_INTERVAL_UNIT) {
                long duration2 = (long) Math.ceil((endTime - this.mSdr2hdrStartTime) / 1000);
                if (this.mSdr2hdrDataMap.containsKey("duration")) {
                    String time2 = this.mSdr2hdrDataMap.get("duration");
                    duration2 = Integer.parseInt(time2) + duration2;
                }
                this.mSdr2hdrDataMap.put("duration", String.valueOf(duration2));
                this.mSdr2hdrDataMap.put(REPORT_APP_END_TIME_KEY, endDate);
                this.mSdr2hdrDataMap.put(REPORT_APP_END_TEMP_KEY, String.valueOf(endTemp));
                this.mSdr2hdrStartTime = 0L;
                VSlog.d(TAG, "endCollectData sdr2hdr duration = " + duration2 + ", endType = " + endType + ", endTemp = " + endTemp + ", endDate = " + endDate);
                result = true;
            }
            if (this.mNrStartTime > 0 && endTime - this.mNrStartTime > VivoNetEvolve.RETRY_INTERVAL_UNIT) {
                long duration3 = (long) Math.ceil((endTime - this.mNrStartTime) / 1000);
                if (this.mNrDataMap.containsKey("duration")) {
                    String time3 = this.mNrDataMap.get("duration");
                    duration3 = Integer.parseInt(time3) + duration3;
                }
                this.mNrDataMap.put("duration", String.valueOf(duration3));
                this.mNrDataMap.put(REPORT_APP_END_TIME_KEY, endDate);
                this.mNrDataMap.put(REPORT_APP_END_TEMP_KEY, String.valueOf(endTemp));
                this.mNrStartTime = 0L;
                VSlog.d(TAG, "endCollectData nr duration = " + duration3 + ", endType = " + endType + ", endTemp = " + endTemp + ", endDate = " + endDate);
                result = true;
            }
        }
        return result;
    }

    public void postReportData() {
        this.mHandler.postDelayed(this.mReportDataRunnable, 0L);
    }
}
