package com.android.server.power;

import android.os.Handler;
import android.os.Message;
import android.util.ArrayMap;
import com.android.internal.os.BackgroundThread;
import com.android.server.LocalServices;
import com.vivo.services.autorecover.SystemAutoRecoverManagerInternal;
import com.vivo.services.nps.statistics.DeviceIdleStatsInfo;
import com.vivo.services.nps.statistics.FwNpsStatsInfo;
import com.vivo.services.nps.statistics.ScreenOnMetricsInfo;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class PowerDataReport {
    private static final int MSG_DOUBLE_TAP_SCREEN_ON_TIME = 6;
    private static final int MSG_POWER_KEY_SCREEN_ON_TIME = 5;
    private static final int MSG_USER_ACTIVITY_TIME_GAP = 7;
    private static final int REPORT_INTERVAL_TIME = 240000;
    private static final int REPORT_SCREENON_THRESHOLD = 5000;
    private static final int SAMPLE_INTERVAL = 5;
    private static final String TAG = "PowerDataReport";
    private Handler mPowerReportHandler;
    ScreenOnMetricsInfo mSoi;
    private static PowerDataReport sInstance = null;
    private static long mScreenOnLastReportTime = 0;
    private static long mTimeoutLastReportTime = 0;
    private ArrayMap<String, Integer> mDrawnTimeoutWindows = new ArrayMap<>();
    private long mStartTimeOfScrenOn = 0;
    private String mReasonOfScreenOn = null;
    private long mLastUserActivityTime = -1;
    private long mTimeOfReportThreshold = 10000;
    private int mReaonOfSleep = 1;
    private int mReasonOfTimeReachThreshold = 2;
    private boolean Debug = PowerManagerService.DEBUG_SPEW;

    private PowerDataReport() {
        initHandler();
    }

    public static synchronized PowerDataReport getInstance() {
        if (sInstance == null) {
            sInstance = new PowerDataReport();
        }
        return sInstance;
    }

    private void initHandler() {
        this.mPowerReportHandler = new Handler(BackgroundThread.getHandler().getLooper()) { // from class: com.android.server.power.PowerDataReport.1
            @Override // android.os.Handler
            public void handleMessage(Message msg) {
                super.handleMessage(msg);
                switch (msg.what) {
                    case 5:
                        try {
                            PowerDataReport.this.reportEventToVcode("F632", "F632|10001", "TimeOfScreenOnFromPowerKey", Long.valueOf(((Long) msg.obj).longValue()));
                            break;
                        } catch (Exception ex) {
                            VSlog.e(PowerDataReport.TAG, "failed send to vcode");
                            ex.printStackTrace();
                        }
                    case 6:
                        try {
                            PowerDataReport.this.reportEventToVcode("F632", "F632|10002", "TimeOfScreenOnFromDoubleTap", Long.valueOf(((Long) msg.obj).longValue()));
                            break;
                        } catch (Exception ex2) {
                            VSlog.e(PowerDataReport.TAG, "failed send to vcode");
                            ex2.printStackTrace();
                            return;
                        }
                    case 7:
                        try {
                            PowerDataReport.this.reportTimeoutEventToVcode("F632", "F632|10003", "time", msg.obj.toString(), "type", msg.arg1);
                            break;
                        } catch (Exception ex3) {
                            VSlog.e(PowerDataReport.TAG, "failed send to vcode");
                            ex3.printStackTrace();
                            return;
                        }
                }
            }
        };
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:28:0x00a1  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void sendPowerReport() {
        /*
            r9 = this;
            long r0 = android.os.SystemClock.uptimeMillis()
            long r2 = r9.mStartTimeOfScrenOn
            long r2 = r0 - r2
            r4 = 5000(0x1388, double:2.4703E-320)
            int r4 = (r2 > r4 ? 1 : (r2 == r4 ? 0 : -1))
            if (r4 > 0) goto Lcc
            r4 = 0
            int r6 = (r2 > r4 ? 1 : (r2 == r4 ? 0 : -1))
            if (r6 <= 0) goto Lcc
            long r6 = r9.mStartTimeOfScrenOn
            int r6 = (r6 > r4 ? 1 : (r6 == r4 ? 0 : -1))
            if (r6 == 0) goto Lcc
            java.lang.String r6 = r9.mReasonOfScreenOn
            if (r6 != 0) goto L20
            goto Lcc
        L20:
            r9.setSpendTime(r2)
            java.lang.StringBuilder r6 = new java.lang.StringBuilder
            r6.<init>()
            java.lang.String r7 = "Time took:"
            java.lang.StringBuilder r6 = r6.append(r7)
            java.lang.StringBuilder r6 = r6.append(r2)
            java.lang.String r7 = ", endTime:"
            java.lang.StringBuilder r6 = r6.append(r7)
            java.lang.StringBuilder r6 = r6.append(r0)
            java.lang.String r7 = ", startTime:"
            java.lang.StringBuilder r6 = r6.append(r7)
            long r7 = r9.mStartTimeOfScrenOn
            java.lang.StringBuilder r6 = r6.append(r7)
            java.lang.String r7 = ", mReasonOfScreenOn:"
            java.lang.StringBuilder r6 = r6.append(r7)
            java.lang.String r7 = r9.mReasonOfScreenOn
            java.lang.StringBuilder r6 = r6.append(r7)
            java.lang.String r7 = ", info:"
            java.lang.StringBuilder r6 = r6.append(r7)
            com.vivo.services.nps.statistics.ScreenOnMetricsInfo r7 = r9.mSoi
            java.lang.StringBuilder r6 = r6.append(r7)
            java.lang.String r6 = r6.toString()
            java.lang.String r7 = "PowerDataReport"
            vivo.util.VSlog.i(r7, r6)
            boolean r6 = r9.shouldSample()
            if (r6 != 0) goto L70
            return
        L70:
            long r6 = com.android.server.power.PowerDataReport.mScreenOnLastReportTime
            int r4 = (r6 > r4 ? 1 : (r6 == r4 ? 0 : -1))
            if (r4 == 0) goto L82
            long r4 = com.android.server.power.PowerDataReport.mScreenOnLastReportTime
            long r4 = r0 - r4
            r6 = 240000(0x3a980, double:1.18576E-318)
            int r4 = (r4 > r6 ? 1 : (r4 == r6 ? 0 : -1))
            if (r4 >= 0) goto L82
            return
        L82:
            r4 = 0
            java.lang.String r5 = r9.mReasonOfScreenOn
            int r6 = r5.hashCode()
            switch(r6) {
                case 923182906: goto L97;
                case 1197805042: goto L8d;
                default: goto L8c;
            }
        L8c:
            goto La1
        L8d:
            java.lang.String r6 = "DoubleTap"
            boolean r5 = r5.equals(r6)
            if (r5 == 0) goto L8c
            r5 = 1
            goto La2
        L97:
            java.lang.String r6 = "PowerKey"
            boolean r5 = r5.equals(r6)
            if (r5 == 0) goto L8c
            r5 = 0
            goto La2
        La1:
            r5 = -1
        La2:
            switch(r5) {
                case 0: goto Lb4;
                case 1: goto La6;
                default: goto La5;
            }
        La5:
            goto Lc2
        La6:
            android.os.Handler r5 = r9.mPowerReportHandler
            r6 = 6
            android.os.Message r4 = r5.obtainMessage(r6)
            java.lang.Long r5 = java.lang.Long.valueOf(r2)
            r4.obj = r5
            goto Lc2
        Lb4:
            android.os.Handler r5 = r9.mPowerReportHandler
            r6 = 5
            android.os.Message r4 = r5.obtainMessage(r6)
            java.lang.Long r5 = java.lang.Long.valueOf(r2)
            r4.obj = r5
        Lc2:
            if (r4 == 0) goto Lcb
            android.os.Handler r5 = r9.mPowerReportHandler
            r5.sendMessage(r4)
            com.android.server.power.PowerDataReport.mScreenOnLastReportTime = r0
        Lcb:
            return
        Lcc:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.power.PowerDataReport.sendPowerReport():void");
    }

    public void reportEventToVcode(String mode_id, String event_id, String reason, Long time) {
        if (this.mSoi == null) {
            return;
        }
        VSlog.d(TAG, "The reason of Waking up is " + reason + ", spend time " + time);
        HashMap<String, String> params = new HashMap<>(3);
        params.put("uuid", UUID.randomUUID().toString());
        params.put(reason, time.toString());
        EventTransfer.getInstance().singleEvent(mode_id, event_id, System.currentTimeMillis(), 0L, params);
        scheduleFwNpsInfo(this.mSoi);
    }

    public void reportTimeoutEventToVcode(String mode_id, String event_id, String param1, String result1, String param2, int result2) {
        if (this.Debug) {
            VSlog.d(TAG, "The TimeoutEvent: " + param1 + " = " + result1 + ", " + param2 + " = " + String.valueOf(result2));
        }
        HashMap<String, String> params = new HashMap<>();
        params.put("uuid", UUID.randomUUID().toString());
        params.put(param1, result1);
        params.put(param2, String.valueOf(result2));
        EventTransfer.getInstance().singleEvent(mode_id, event_id, System.currentTimeMillis(), 0L, params);
    }

    public void clearReasonOfScreenOn() {
        if (this.Debug) {
            VSlog.i(TAG, "clearReasonOfScreenOn called");
        }
        this.mReasonOfScreenOn = null;
    }

    public void setStartTimeOfScreenOn(long startTimeOfScrenOn) {
        this.mStartTimeOfScrenOn = startTimeOfScrenOn;
        if (this.mSoi != null) {
            this.mSoi.setStartTimeOfScreenOn(startTimeOfScrenOn);
        }
    }

    public void setReasonOfScreenOn(String reasonOfScreenOn) {
        if (this.Debug) {
            VSlog.i(TAG, "setReasonOfScreenOn:" + reasonOfScreenOn);
        }
        this.mReasonOfScreenOn = reasonOfScreenOn;
        if (this.mSoi != null) {
            this.mSoi.setReason(reasonOfScreenOn);
        }
    }

    public String getReasonOfScreenOn() {
        return this.mReasonOfScreenOn;
    }

    public void setLastUserActivityTime(long userActivityTime) {
        this.mLastUserActivityTime = userActivityTime;
    }

    public void sendUserActivityTime(long userActivityTime, String reason) {
        if (mTimeoutLastReportTime == 0 || userActivityTime - mTimeoutLastReportTime >= 240000) {
            if (userActivityTime > this.mLastUserActivityTime && this.mLastUserActivityTime > 0) {
                Message msg = null;
                if (reason.equals("event_sleep")) {
                    msg = this.mPowerReportHandler.obtainMessage(7);
                    msg.obj = Long.valueOf(userActivityTime - this.mLastUserActivityTime);
                    msg.arg1 = this.mReaonOfSleep;
                } else if (userActivityTime - this.mLastUserActivityTime > this.mTimeOfReportThreshold) {
                    msg = this.mPowerReportHandler.obtainMessage(7);
                    msg.obj = Long.valueOf(userActivityTime - this.mLastUserActivityTime);
                    msg.arg1 = this.mReasonOfTimeReachThreshold;
                } else if (this.Debug) {
                    VSlog.d(TAG, "User operation time gap is less than 10s, so not need report");
                }
                if (msg != null) {
                    this.mPowerReportHandler.sendMessage(msg);
                    mTimeoutLastReportTime = userActivityTime;
                    return;
                }
                return;
            }
            VSlog.e(TAG, "The current time is less than the last time, so failed");
        }
    }

    private void scheduleFwNpsInfo(FwNpsStatsInfo fwNpsStatsInfo) {
        try {
            VSlog.i(TAG, "scheduleFwNpsInfo:" + fwNpsStatsInfo);
            SystemAutoRecoverManagerInternal srm = (SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class);
            if (srm == null) {
                VSlog.i(TAG, "Can't get SystemAutoRecoverService, just return");
            } else {
                srm.scheduleFwNpsInfo(fwNpsStatsInfo);
                this.mSoi = null;
            }
        } catch (Exception e) {
            VSlog.e(TAG, "scheduleFwNpsInfo failed", e);
        }
    }

    public void initSoi() {
        this.mSoi = new ScreenOnMetricsInfo();
    }

    public void setStepTime(int stage, long time) {
        if (this.mReasonOfScreenOn == null || this.mSoi == null) {
            return;
        }
        this.mSoi.setStepTime(stage, time);
    }

    public void setSpendTime(long time) {
        if (this.mReasonOfScreenOn == null || this.mSoi == null) {
            return;
        }
        this.mSoi.setSpendTime(time);
    }

    private boolean shouldSample() {
        int nextNum = ThreadLocalRandom.current().nextInt(5);
        return nextNum == 0;
    }

    public void reportPowerSaveWhitelistApps(String callingPkgName, int add, String method, ArrayList<String> pkgNames, ArrayList<String> currentPowerSaveWhitelistUserApps, ArrayList<String> currentPowerSaveWhitelistSystemApps) {
        DeviceIdleStatsInfo deviceIdleStatsInfo = new DeviceIdleStatsInfo();
        deviceIdleStatsInfo.updatePowerSaveWhitelistApps(callingPkgName, add, method, pkgNames, currentPowerSaveWhitelistUserApps, currentPowerSaveWhitelistSystemApps);
        deviceIdleStatsInfo.report();
    }
}
