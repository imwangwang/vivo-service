package com.vivo.services.autorecover;

import android.content.ComponentName;
import android.os.SystemClock;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.FtFeature;
import com.android.server.policy.InputExceptionReport;
import com.android.server.wm.ActivityRecord;
import com.vivo.common.utils.VLog;
import java.io.PrintWriter;
import vivo.app.configuration.ContentValuesList;

/* loaded from: classes.dex */
public class NoFocusWindowRecord extends InvalidWindowRecord {
    private static final String TAG_BACKGROUND_RECOVER_TIMEOUT = "background_recover_timeout";
    private static final String TAG_FORCE_BACKGROUND_RECOVER_ENABLED = "force_background_recover_enabled";
    private static final String TAG_FORCE_FOREGROUND_RECOVER_ENABLED = "force_foreground_recover_enabled";
    private static final String TAG_FOREGROUND_RECOVER_TIMEOUT = "foreground_recover_timeout";
    public ActivityRecord mActivityRecord;
    private final boolean mKeyguardShowing;
    private String mSuspect;
    private static final boolean DEFAULT_FORCE_BG_RECOVER_ENABLED = "true".equals(FtFeature.getFeatureAttribute("vivo.opt.atypicalhang", "no_focus_time_out_force_bg_recover", "false"));
    private static final boolean DEFAULT_FORCE_FG_RECOVER_ENABLED = "true".equals(FtFeature.getFeatureAttribute("vivo.opt.atypicalhang", "no_focus_time_out_force_fg_recover", "false"));
    private static int sBackgroundRecoverTimeout = 5000;
    private static int sForegroundRecoverTimeout = 101000;
    private static boolean sForceBgRecoverEnabled = DEFAULT_FORCE_BG_RECOVER_ENABLED;
    private static boolean sForceFgRecoverEnabled = DEFAULT_FORCE_FG_RECOVER_ENABLED;

    public NoFocusWindowRecord(SystemAutoRecoverService systemAutoRecoverService, int checkingSource, boolean isOpaque, ActivityRecord activityRecord, int displayId, boolean keyguardShowing, String suspect) {
        super(systemAutoRecoverService, checkingSource, isOpaque, null, displayId);
        this.mActivityRecord = activityRecord;
        this.mKeyguardShowing = keyguardShowing;
        this.mSuspect = suspect;
    }

    public static void setConfig(ContentValuesList list) {
        try {
            String tagValue = list.getValue(TAG_FORCE_BACKGROUND_RECOVER_ENABLED);
            boolean z = true;
            sForceBgRecoverEnabled = DEFAULT_FORCE_BG_RECOVER_ENABLED && (tagValue == null || Boolean.parseBoolean(tagValue));
            String tagValue2 = list.getValue(TAG_FORCE_FOREGROUND_RECOVER_ENABLED);
            if (!DEFAULT_FORCE_FG_RECOVER_ENABLED || (tagValue2 != null && !Boolean.parseBoolean(tagValue2))) {
                z = false;
            }
            sForceFgRecoverEnabled = z;
            String tagValue3 = list.getValue(TAG_BACKGROUND_RECOVER_TIMEOUT);
            sBackgroundRecoverTimeout = tagValue3 != null ? Integer.parseInt(tagValue3) : 5000;
            String tagValue4 = list.getValue(TAG_FOREGROUND_RECOVER_TIMEOUT);
            sForegroundRecoverTimeout = tagValue4 != null ? Integer.parseInt(tagValue4) : 10000;
        } catch (Exception e) {
            VLog.d(SystemAutoRecoverService.TAG, "NoFocusWindowRecord setConfig cause exception: " + e.fillInStackTrace());
        }
    }

    public static void forceEnabled(boolean enabled) {
        sForceBgRecoverEnabled = enabled;
        sForceFgRecoverEnabled = enabled;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:11:0x001e  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static void forceEnabled(java.lang.String r1, boolean r2) {
        /*
            int r0 = r1.hashCode()
            switch(r0) {
                case -293400624: goto L13;
                case 492653396: goto L8;
                default: goto L7;
            }
        L7:
            goto L1e
        L8:
            java.lang.String r0 = "nofocus-force-bg-recover"
            boolean r0 = r1.equals(r0)
            if (r0 == 0) goto L7
            r0 = 0
            goto L1f
        L13:
            java.lang.String r0 = "nofocus-force-fg-recover"
            boolean r0 = r1.equals(r0)
            if (r0 == 0) goto L7
            r0 = 1
            goto L1f
        L1e:
            r0 = -1
        L1f:
            switch(r0) {
                case 0: goto L26;
                case 1: goto L23;
                default: goto L22;
            }
        L22:
            goto L29
        L23:
            com.vivo.services.autorecover.NoFocusWindowRecord.sForceFgRecoverEnabled = r2
            goto L29
        L26:
            com.vivo.services.autorecover.NoFocusWindowRecord.sForceBgRecoverEnabled = r2
        L29:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.autorecover.NoFocusWindowRecord.forceEnabled(java.lang.String, boolean):void");
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:11:0x001e  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static void setParam(java.lang.String r1, java.lang.String r2) {
        /*
            int r0 = r1.hashCode()
            switch(r0) {
                case -293400624: goto L13;
                case 492653396: goto L8;
                default: goto L7;
            }
        L7:
            goto L1e
        L8:
            java.lang.String r0 = "nofocus-force-bg-recover"
            boolean r0 = r1.equals(r0)
            if (r0 == 0) goto L7
            r0 = 0
            goto L1f
        L13:
            java.lang.String r0 = "nofocus-force-fg-recover"
            boolean r0 = r1.equals(r0)
            if (r0 == 0) goto L7
            r0 = 1
            goto L1f
        L1e:
            r0 = -1
        L1f:
            switch(r0) {
                case 0: goto L2e;
                case 1: goto L23;
                default: goto L22;
            }
        L22:
            goto L39
        L23:
            java.lang.Integer r0 = java.lang.Integer.valueOf(r2)
            int r0 = r0.intValue()
            com.vivo.services.autorecover.NoFocusWindowRecord.sForegroundRecoverTimeout = r0
            goto L39
        L2e:
            java.lang.Integer r0 = java.lang.Integer.valueOf(r2)
            int r0 = r0.intValue()
            com.vivo.services.autorecover.NoFocusWindowRecord.sBackgroundRecoverTimeout = r0
        L39:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.autorecover.NoFocusWindowRecord.setParam(java.lang.String, java.lang.String):void");
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public boolean checkingEnabled() {
        return true;
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public boolean isExceptionOccurred() {
        ColorSpaceStatus colorSpaceStatus = checkWindowColorSpace();
        if (colorSpaceStatus != null && colorSpaceStatus.mColorSpaceResult == 1) {
            this.mReason = 6;
        }
        return true;
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public void createException() {
        if (this.mActivityRecord != null) {
            if (this.mExceptionInfo == null) {
                this.mExceptionInfo = new ExceptionInfo();
            }
            appendCommonExceptionInfo(this.mExceptionInfo);
        }
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public boolean shouldRecoverImmediately() {
        return !debuggingOrTesting() && this.mService.isPunishEnabled() && this.mReason == 6 && this.mActivityRecord != null && this.mService.inConfigList(getReason(), this.mActivityRecord.getActivityComponent().getPackageName(), this.mActivityRecord.getActivityComponent().getClassName());
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public void recover(boolean background) {
        if (!TextUtils.isEmpty(this.mSuspect)) {
            VLog.w(SystemAutoRecoverService.TAG, "There is an suspect: " + this.mSuspect + ", don't kill launcher now");
            return;
        }
        if (this.mActivityRecord != null) {
            String packageName = this.mActivityRecord.getActivityComponent().getPackageName();
            this.mService.forceStopPackage(packageName, UserHandle.getUserId(this.mActivityRecord.getUidForPublic()), getReason());
            String recoveredReason = InvalidWindowRecord.recoverWayToString(background ? 4 : 8, "FORCE_STOP");
            this.mExceptionInfo.setRecoveredTime(SystemClock.elapsedRealtime());
            this.mExceptionInfo.setRecoveredReason(recoveredReason);
            if (!background) {
                this.mService.noteForegroundKilled(packageName);
            }
        }
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public void reportPendingException(boolean recovered) {
        if (this.mActivityRecord != null) {
            if (this.mReason == 6) {
                super.reportPendingException(recovered);
            } else {
                InputExceptionReport.getInstance().reportEventToEpm(this.mActivityRecord.getActivityComponent().toShortString(), 8, this.mActivityRecord.getActivityComponent().getPackageName(), getReason(), "1", "1", getMonkeyStatus());
            }
        }
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public String getReason() {
        String reason = super.getReason();
        if (this.mKeyguardShowing) {
            reason = reason + "  KEYGUARD_SHOWING_IS_SYSTEMUI_ERROR";
        }
        if (!TextUtils.isEmpty(this.mSuspect)) {
            return reason + "  SUSPECT_APP:" + this.mSuspect;
        }
        return reason;
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public int recoverWay() {
        return 31;
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public boolean canRecover(boolean force, boolean background, int recoverWay, long now) {
        if (this.mExceptionInfo != null && this.mExceptionInfo.isRecovered()) {
            return false;
        }
        long duration = now - this.mExceptionInfo.getOccurredElapsedTime();
        if ((recoverWay() & recoverWay) != 0) {
            if (!force) {
                return true;
            }
            VLog.d(SystemAutoRecoverService.TAG, "try to recover exception background = " + background + " recoverway = " + recoverWayToString(recoverWay, null) + " duration = " + duration);
            if (debuggingOrTesting()) {
                return false;
            }
            if (background) {
                if (sForceBgRecoverEnabled && duration > sBackgroundRecoverTimeout) {
                    return true;
                }
            } else if (sForceFgRecoverEnabled && duration > sForegroundRecoverTimeout) {
                if (!this.mService.isForegoundKilledTooFrequently(getExceptionPackage())) {
                    return true;
                }
                VLog.d(SystemAutoRecoverService.TAG, getExceptionPackage() + " was killed in last 10 minutes, ignored!");
                return false;
            }
        }
        return false;
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    protected int getExceptionReportDelayMills() {
        return sForegroundRecoverTimeout;
    }

    public static void dump(String prefix, PrintWriter pw) {
        pw.println(prefix + "NoFocusWindowConfig");
        String prefix2 = prefix + "    ";
        pw.println(prefix2 + "sForceBackgroundRecoverEnabled = " + sForceBgRecoverEnabled);
        pw.println(prefix2 + "sForceForegroundRecoverEnabled = " + sForceFgRecoverEnabled);
        pw.println(prefix2 + "sBackgroundRecoverTimeout = " + sBackgroundRecoverTimeout);
        pw.println(prefix2 + "sForegroundRecoverTimeout = " + sForegroundRecoverTimeout);
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public String getExceptionSource() {
        ComponentName componentName = this.mActivityRecord.getActivityComponent();
        return componentName.getPackageName() + "/" + componentName.getClassName();
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public String getExceptionPackage() {
        return this.mActivityRecord.getActivityComponent().getPackageName();
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public int getExceptionPid() {
        return this.mActivityRecord.getPidForPublic();
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public int getExceptionUid() {
        return this.mActivityRecord.getUidForPublic();
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public void tryToRecover() {
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    protected void appendDropBoxContent(StringBuilder sb) {
        this.mService.appendCurrentCpuState(sb);
        appendStackTrace(sb);
    }
}
