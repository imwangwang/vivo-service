package com.android.server.networktime;

import android.app.AlarmManager;
import android.app.AppGlobals;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.IPackageManager;
import android.content.pm.UserInfo;
import android.net.Network;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.text.format.Time;
import android.timezone.CountryTimeZones;
import android.timezone.TimeZoneFinder;
import android.util.NtpTrustedTime;
import com.android.internal.widget.LockPatternUtils;
import com.android.server.timedetector.NetworkTimeUpdateService;
import com.vivo.common.utils.VLog;
import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;

/* loaded from: classes.dex */
public class VivoNetworkTimeUpdateServiceImpl implements IVivoNetworkTimeUpdateService {
    private static final String DECRYPT_STATE = "trigger_restart_framework";
    private static final String RESTORE_SCREEN_LOCK_ONCE = "persist.vivo.lockscreen.disable.reset";
    private static final int RTC_DEFAULT_YEAR_1 = 2009;
    private static final int RTC_DEFAULT_YEAR_2 = 2010;
    private static final String TAG = "VivoNetworkTimeUpdateServiceImpl";
    private static final int UNIX_YEAR = 1970;
    private AlarmManager alarmManager;
    private final boolean isRestoreScreenLockOnce = SystemProperties.getBoolean(RESTORE_SCREEN_LOCK_ONCE, true);
    private Context mContext;
    private final LockPatternUtils mLockPatternUtils;
    private NetworkTimeUpdateService networktimeUpdateService;
    private NtpTrustedTime ntpTrustedTime;
    private TimeZoneFinder timeZoneFinder;

    public VivoNetworkTimeUpdateServiceImpl(NetworkTimeUpdateService networktimeUpService, NtpTrustedTime ntpTime, AlarmManager alarmMgr, Context context) {
        this.networktimeUpdateService = networktimeUpService;
        this.ntpTrustedTime = ntpTime;
        this.alarmManager = alarmMgr;
        this.mContext = context;
        this.mLockPatternUtils = new LockPatternUtils(context);
    }

    public void initDefaultTime() {
        boolean isRtcReset = false;
        boolean isFirstBoot = false;
        try {
            boolean z = true;
            int year = Calendar.getInstance().get(1);
            if (year != UNIX_YEAR && year != 2009 && year != RTC_DEFAULT_YEAR_2) {
                z = false;
            }
            isRtcReset = z;
            IPackageManager pm = AppGlobals.getPackageManager();
            isFirstBoot = pm.isFirstBoot();
            VLog.i(TAG, "isRtcReset: " + isRtcReset + " isFirstBoot: " + isFirstBoot);
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (isFirstBoot || isRtcReset) {
            this.timeZoneFinder = TimeZoneFinder.getInstance();
            setDefaultTime();
        }
        setSecureNtp();
        initRestoreScreenLockOnce();
        resetFakePowerModeIfBooted();
    }

    private void resetFakePowerModeIfBooted() {
        VLog.d(TAG, "resetFakePowerModeIfBooted");
        UserManager userManager = (UserManager) this.mContext.getSystemService(UserManager.class);
        if (userManager != null) {
            for (UserInfo ui : userManager.getUsers()) {
                int userId = ui.id;
                Settings.Secure.putStringForUser(this.mContext.getContentResolver(), "vivo_fake_powermode", "false", userId);
            }
        }
    }

    private void initRestoreScreenLockOnce() {
        if (this.isRestoreScreenLockOnce) {
            VLog.i(TAG, "isRestoreScreenLockOnce: " + this.isRestoreScreenLockOnce);
            try {
                this.mLockPatternUtils.setLockScreenDisabled(false, 0);
                SystemProperties.set(RESTORE_SCREEN_LOCK_ONCE, "false");
            } catch (Exception e) {
                VLog.e(TAG, "turn on lock screen failed!", e);
            }
        }
    }

    private void setDefaultTime() {
        CountryTimeZones countryTimeZones = this.timeZoneFinder.lookupCountryTimeZones(getCountryCode().toLowerCase());
        if (countryTimeZones == null) {
            VLog.i(TAG, "CountryTimeZones is empty, just set Asia/Shanghai");
            setTime("Asia/Shanghai");
        } else {
            setTime(countryTimeZones.getDefaultTimeZoneId());
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:17:0x0058  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private java.lang.String getCountryCode() {
        /*
            r5 = this;
            java.lang.String r0 = "ro.product.customize.bbk"
            java.lang.String r1 = ""
            java.lang.String r0 = android.os.SystemProperties.get(r0, r1)
            java.lang.String r0 = r0.toUpperCase()
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            java.lang.String r2 = "originCode == "
            java.lang.StringBuilder r1 = r1.append(r2)
            java.lang.StringBuilder r1 = r1.append(r0)
            java.lang.String r1 = r1.toString()
            java.lang.String r2 = "VivoNetworkTimeUpdateServiceImpl"
            com.vivo.common.utils.VLog.i(r2, r1)
            java.lang.String r1 = ""
            int r3 = r0.hashCode()
            switch(r3) {
                case 64717: goto L4e;
                case 68513: goto L44;
                case 68792: goto L3a;
                case 76174: goto L30;
                default: goto L2f;
            }
        L2f:
            goto L58
        L30:
            java.lang.String r3 = "MDE"
            boolean r3 = r0.equals(r3)
            if (r3 == 0) goto L2f
            r3 = 1
            goto L59
        L3a:
            java.lang.String r3 = "ENA"
            boolean r3 = r0.equals(r3)
            if (r3 == 0) goto L2f
            r3 = 3
            goto L59
        L44:
            java.lang.String r3 = "EEA"
            boolean r3 = r0.equals(r3)
            if (r3 == 0) goto L2f
            r3 = 0
            goto L59
        L4e:
            java.lang.String r3 = "AFR"
            boolean r3 = r0.equals(r3)
            if (r3 == 0) goto L2f
            r3 = 2
            goto L59
        L58:
            r3 = -1
        L59:
            switch(r3) {
                case 0: goto L66;
                case 1: goto L63;
                case 2: goto L60;
                case 3: goto L5d;
                default: goto L5c;
            }
        L5c:
            goto L69
        L5d:
            java.lang.String r1 = "AL"
            goto L69
        L60:
            java.lang.String r1 = "TZ"
            goto L69
        L63:
            java.lang.String r1 = "SA"
            goto L69
        L66:
            java.lang.String r1 = "DE"
        L69:
            boolean r3 = android.text.TextUtils.isEmpty(r1)
            if (r3 != 0) goto L87
            r3 = 0
            vivo.app.VivoFrameworkFactory r4 = vivo.app.VivoFrameworkFactory.getFrameworkFactoryImpl()
            if (r4 == 0) goto L7e
            vivo.app.VivoFrameworkFactory r4 = vivo.app.VivoFrameworkFactory.getFrameworkFactoryImpl()
            vivo.app.vgc.AbsVivoVgcManager r3 = r4.getVivoVgcManager()
        L7e:
            if (r3 == 0) goto L87
            java.lang.String r4 = "settings_default_region"
            java.lang.String r0 = r3.getString(r4, r1)
        L87:
            java.lang.String r3 = "UK"
            boolean r3 = r0.equalsIgnoreCase(r3)
            if (r3 == 0) goto L91
            java.lang.String r0 = "GB"
        L91:
            java.lang.StringBuilder r3 = new java.lang.StringBuilder
            r3.<init>()
            java.lang.String r4 = "adjustedCode == "
            java.lang.StringBuilder r3 = r3.append(r4)
            java.lang.StringBuilder r3 = r3.append(r0)
            java.lang.String r3 = r3.toString()
            com.vivo.common.utils.VLog.i(r2, r3)
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.networktime.VivoNetworkTimeUpdateServiceImpl.getCountryCode():java.lang.String");
    }

    private void setTime(String timeZoneId) {
        String tempString = SystemProperties.get("ro.kernel.qemu", "");
        boolean isEmulator = "1".equals(tempString);
        if (isEmulator) {
            VLog.d(TAG, "isEmulator:" + tempString);
            return;
        }
        String decryptState = SystemProperties.get("vold.decrypt", "");
        VLog.d(TAG, "decryptState:" + decryptState);
        VLog.i(TAG, "setDefaultTime Service init calendar zone");
        TimeZone zone = TimeZone.getTimeZone(timeZoneId);
        Calendar calendar = Calendar.getInstance(zone);
        String buildDate = SystemProperties.get("ro.build.date.utc", "1412771212");
        VLog.i(TAG, "setDefaultTime Service buildTime = " + buildDate);
        calendar.setTime(new Date(Long.parseLong(buildDate) * 1000));
        if (calendar.get(2) + 1 <= 6) {
            calendar.set(2, 0);
            calendar.set(5, 2);
        } else {
            calendar.set(2, 6);
            calendar.set(5, 1);
        }
        calendar.set(11, 8);
        calendar.set(12, 0);
        calendar.set(13, 0);
        calendar.set(14, 0);
        long when = calendar.getTimeInMillis();
        if ("".equals(decryptState) || DECRYPT_STATE.equals(decryptState)) {
            this.alarmManager.setTimeZone(timeZoneId);
            Time today = new Time(timeZoneId);
            today.set(when);
            VLog.d(TAG, "First boot set the clock");
            SystemClock.setCurrentTimeMillis(today.toMillis(false));
            String currentTimeZone = SystemProperties.get("persist.sys.timezone", "");
            VLog.d(TAG, "currentTimeZone == " + currentTimeZone + " ,currentTime == " + today.toString());
        }
    }

    public void showOnPollNetworkTimeEvent(String reason, Network network) {
        if (network == null) {
            VLog.d(TAG, "defaultNetwork == null when call onPollNetworkTime.");
        }
        VLog.d(TAG, "onPollNetworkTime reason == " + reason);
    }

    public void setCurrentTime(long currentTimeMills) {
        VLog.d(TAG, "set current time by network time now ! time == " + currentTimeMills);
    }

    public void enforceForceRefresh(String reason, String autoTimeEvent) {
        if (reason.equals(autoTimeEvent)) {
            VLog.d(TAG, "Stale NTP fix; forcing refresh");
            this.ntpTrustedTime.forceRefresh();
        }
    }

    public boolean shouldIgnoreNitzTime() {
        return true;
    }

    private void setSecureNtp() {
        if (this.mContext == null) {
            return;
        }
        ContentResolver resolver = this.mContext.getContentResolver();
        String secureServer = Settings.Global.getString(resolver, "ntp_server");
        if (TextUtils.isEmpty(secureServer)) {
            VLog.i(TAG, "Secure server is null.");
            Settings.Global.putString(resolver, "ntp_server", "0.pool.ntp.org");
        }
    }
}
