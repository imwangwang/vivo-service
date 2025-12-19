package com.android.server.media;

import android.R;
import android.app.ActivityManager;
import android.app.AppGlobals;
import android.app.KeyguardManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.IPackageManager;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.os.FtBuild;
import android.os.PowerManager;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.Vibrator;
import android.provider.Settings;
import android.telecom.TelecomManager;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.media.MediaSessionService;
import com.vivo.common.utils.VLog;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;

/* loaded from: classes.dex */
public class VivoMediaSessionServiceImpl implements IVivoMediaSessionService {
    private static final String GPT_BASE_CLIENT_PKG = "com.vivo.ai.base.copilot";
    private static final String GPT_CLIENT_PKG = "com.vivo.ai.copilot";
    static final int HEADSET_LPRESS_DEFAULT = 0;
    static final int HEADSET_LPRESS_VIVOICE = 1;
    static final String TAG = "VivoMediaSessionServiceImpl";
    Context mContext;
    private int mHeadsetLpressMode;
    private IPackageManager mIPackageManager;
    private KeyguardManager mKeyguardManager;
    private long[] mLongPressVibePattern;
    private final PowerManager.WakeLock mMediaEventWakeLock;
    protected MediaSessionService mMss;
    private Vibrator mVibrator;
    public String isOverseaVersion = SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL);
    public float osVersion = Float.parseFloat(FtBuild.getOsVersion());

    private long[] getLongIntArray(Resources r, int resid) throws Resources.NotFoundException {
        int[] ar = r.getIntArray(resid);
        if (ar == null) {
            return null;
        }
        long[] out = new long[ar.length];
        for (int i = 0; i < ar.length; i++) {
            out[i] = ar[i];
        }
        return out;
    }

    public VivoMediaSessionServiceImpl(MediaSessionService mss, Context context) {
        this.mMss = null;
        this.mMss = mss;
        this.mContext = context;
        this.mMediaEventWakeLock = this.mMss.getMediaEventWakeLockFromMediaSessionService();
        this.mKeyguardManager = (KeyguardManager) this.mContext.getSystemService("keyguard");
        if ("yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL)) || "CMCC".equals(SystemProperties.get("ro.vivo.op.entry", LcmProperty.DEFAULT_SYS_LOG_CTRL))) {
            this.mHeadsetLpressMode = 0;
        } else {
            this.mHeadsetLpressMode = 1;
        }
        this.mVibrator = (Vibrator) context.getSystemService("vibrator");
        this.mLongPressVibePattern = getLongIntArray(context.getResources(), R.array.config_lteDbmThresholds);
    }

    public void dummy() {
    }

    public void handleVoiceKeyVivoCust(MediaSessionService.SessionManagerImpl smi, boolean needWakeLock) {
        switch (this.mHeadsetLpressMode) {
            case 0:
                smi.startVoiceInput(needWakeLock);
                break;
            case 1:
                boolean isCopilotInstalled = isCopilotExist("com.vivo.ai.copilot");
                boolean isCopilotBaseInstalled = isCopilotExist(GPT_BASE_CLIENT_PKG);
                if (smartVoiceIsInstalled() || isAgentExist() || isCopilotInstalled || isCopilotBaseInstalled) {
                    VLog.d(TAG, "startCopilotOrJoviService:");
                    startCopilotOrJoviService(needWakeLock, isCopilotInstalled, isCopilotBaseInstalled);
                    break;
                } else if (isVoiceAssitantEnabled()) {
                    VLog.d(TAG, "startVivoice:");
                    startVivoice(needWakeLock);
                    break;
                } else if (!isVoiceAssitantRemind()) {
                    VLog.d(TAG, "startVivoiceAssitantRemind:");
                    startVivoiceAssitantRemind(needWakeLock);
                    break;
                }
                break;
        }
    }

    private boolean isVoiceAssitantEnabled() {
        int val = Settings.Global.getInt(this.mContext.getContentResolver(), "com.bbk.VoiceAssistant.SWITCH", -1);
        VLog.d(TAG, "isVoiceAssitantEnabled:" + val);
        return val == 1;
    }

    private boolean smartVoiceIsInstalled() {
        return Settings.System.getInt(this.mContext.getContentResolver(), "vivo_jovi_smart_voice_installed", -1) == 1;
    }

    private boolean isAgentExist() {
        this.mIPackageManager = AppGlobals.getPackageManager();
        try {
            PackageInfo packageInfo = this.mIPackageManager.getPackageInfo("com.vivo.base.agent", 0L, 0);
            if (packageInfo != null) {
                VLog.d(TAG, "packageInfo:" + packageInfo);
                return true;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    private boolean isCopilotExist(String PackageName) {
        this.mIPackageManager = AppGlobals.getPackageManager();
        try {
            PackageInfo packageInfo = this.mIPackageManager.getPackageInfo(PackageName, 0L, 0);
            if (packageInfo != null) {
                VLog.d(TAG, "packageInfo:" + packageInfo);
                return true;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    private boolean isVoiceAssitantRemind() {
        int val = Settings.Global.getInt(this.mContext.getContentResolver(), "com.bbk.VoiceAssistant.TIP", -1);
        VLog.d(TAG, "isVoiceAssitantRemind :" + val);
        return val == 1;
    }

    private boolean isSuperPowerSaverMode() {
        return SystemProperties.getBoolean("sys.super_power_save", false);
    }

    private boolean isVivoiceLaunchable() {
        return Settings.System.getInt(this.mContext.getContentResolver(), "vivo_vivoice_launchable", 1) > 0;
    }

    private TelecomManager getTelecommService() {
        return (TelecomManager) this.mContext.getSystemService("telecom");
    }

    private boolean isTelephonyIdle() {
        try {
            TelecomManager telecomManager = getTelecommService();
            if (telecomManager != null) {
                if (telecomManager.getCallState() != 0) {
                    return false;
                }
                return true;
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return true;
        }
    }

    private boolean isSecureLocked() {
        if (this.mKeyguardManager != null && this.mKeyguardManager.isKeyguardSecure() && this.mKeyguardManager.isKeyguardLocked()) {
            return true;
        }
        return false;
    }

    private boolean performHapticFeedback() {
        if (!this.mVibrator.hasVibrator()) {
            return false;
        }
        boolean hapticsDisabled = Settings.System.getIntForUser(this.mContext.getContentResolver(), "haptic_feedback_enabled", 0, -2) == 0;
        if (hapticsDisabled) {
            return false;
        }
        this.mVibrator.vibrate(this.mLongPressVibePattern, -1);
        return true;
    }

    private void startVivoice(boolean needWakeLock) {
        if (isSuperPowerSaverMode() || !isTelephonyIdle() || isSecureLocked() || !isVivoiceLaunchable()) {
            return;
        }
        if (needWakeLock) {
            this.mMediaEventWakeLock.acquire();
        }
        try {
            try {
                Intent intent = new Intent("vivo.intent.action.HEADSETHOOK_KEY_LONG_PRESS");
                intent.setPackage("com.bbk.VoiceAssistant");
                intent.setFlags(268435456);
                this.mContext.startActivityAsUser(intent, UserHandle.CURRENT);
                performHapticFeedback();
                if (!needWakeLock) {
                    return;
                }
            } catch (ActivityNotFoundException e) {
                VLog.w(TAG, "No activity... for search: " + e);
                if (!needWakeLock) {
                    return;
                }
            }
            this.mMediaEventWakeLock.release();
        } catch (Throwable th) {
            if (needWakeLock) {
                this.mMediaEventWakeLock.release();
            }
            throw th;
        }
    }

    public boolean getBooleanMetaData(String pkg, String key) {
        boolean value = false;
        PackageManager mPackageManager = this.mContext.getPackageManager();
        try {
            value = mPackageManager.getApplicationInfo(pkg, 128).metaData.getBoolean(key);
        } catch (PackageManager.NameNotFoundException e) {
            VLog.e(TAG, "NameNotFound", e);
        } catch (NullPointerException e2) {
            VLog.e(TAG, "NullPointer", e2);
        }
        VLog.d(TAG, "getMetaData:pkg:" + pkg + ";key:" + key + ";value:" + value);
        return value;
    }

    private void startCopilotOrJoviService(boolean needWakeLock, boolean isCopilotInstalled, boolean isCopilotBaseInstalled) {
        boolean isCopilotSupportJoviAction = getBooleanMetaData(GPT_BASE_CLIENT_PKG, "copilot_support_jovi_action");
        int isCopilotSupportJoviVersion = SystemProperties.getInt("persist.vivo.jovi_in_copilot", 0);
        VLog.d(TAG, "startCopilotOrJoviService:osVersion=" + this.osVersion + "isOverseaVersion=" + this.isOverseaVersion);
        if (!this.isOverseaVersion.equals(LcmProperty.DEFAULT_SYS_LOG_CTRL) || this.osVersion < 15.0d || (!(isCopilotInstalled || isCopilotBaseInstalled) || (!isCopilotSupportJoviAction && isCopilotSupportJoviVersion <= 0))) {
            VLog.d(TAG, "start jovi:");
            startAgent(needWakeLock);
            return;
        }
        if (needWakeLock) {
            this.mMediaEventWakeLock.acquire();
        }
        Intent intent = new Intent("vivo.intent.action.HEADSETHOOK_KEY_LONG_PRESS");
        try {
            if (isCopilotInstalled) {
                intent.setPackage("com.vivo.ai.copilot");
            } else {
                intent.setPackage(GPT_BASE_CLIENT_PKG);
            }
            VLog.d(TAG, "start Copilot:");
            this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
        } catch (Exception e) {
            VLog.w(TAG, "startServiceAsUser erro: " + e);
        }
        try {
            try {
                performHapticFeedback();
                if (!needWakeLock) {
                    return;
                }
            } catch (RuntimeException e2) {
                VLog.w(TAG, "startServiceAsUser erro: " + e2);
                if (!needWakeLock) {
                    return;
                }
            }
            this.mMediaEventWakeLock.release();
        } catch (Throwable th) {
            if (needWakeLock) {
                this.mMediaEventWakeLock.release();
            }
            throw th;
        }
    }

    private void startAgent(boolean needWakeLock) {
        if (needWakeLock) {
            this.mMediaEventWakeLock.acquire();
        }
        try {
            Intent intent = new Intent("vivo.intent.action.HEADSETHOOK_KEY_LONG_PRESS");
            intent.setPackage(QoSConstants.PKG_AGENT);
            this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
        } catch (Exception e) {
            VLog.w(TAG, "startServiceAsUser erro: " + e);
        }
        try {
            Intent intent2 = new Intent("vivo.intent.action.HEADSETHOOK_KEY_LONG_PRESS");
            intent2.setPackage("com.vivo.base.agent");
            this.mContext.startServiceAsUser(intent2, UserHandle.CURRENT);
        } catch (Exception e2) {
            VLog.w(TAG, "startServiceAsUser erro: " + e2);
        }
        try {
            try {
                performHapticFeedback();
                if (!needWakeLock) {
                    return;
                }
            } catch (RuntimeException e3) {
                VLog.w(TAG, "startServiceAsUser erro: " + e3);
                if (!needWakeLock) {
                    return;
                }
            }
            this.mMediaEventWakeLock.release();
        } catch (Throwable th) {
            if (needWakeLock) {
                this.mMediaEventWakeLock.release();
            }
            throw th;
        }
    }

    private void startVivoiceAssitantRemind(boolean needWakeLock) {
        if (isSuperPowerSaverMode() || !isTelephonyIdle() || isSecureLocked() || !isVivoiceLaunchable()) {
            return;
        }
        if (needWakeLock) {
            this.mMediaEventWakeLock.acquire();
        }
        try {
            try {
                Intent intent = new Intent();
                intent.addFlags(268435456);
                intent.setClassName("com.bbk.VoiceAssistant", "com.bbk.VoiceAssistant.LauchTipActivity");
                this.mContext.startActivityAsUser(intent, UserHandle.CURRENT);
                performHapticFeedback();
                if (!needWakeLock) {
                    return;
                }
            } catch (ActivityNotFoundException e) {
                VLog.w(TAG, "No activity... for search: " + e);
                if (!needWakeLock) {
                    return;
                }
            }
            this.mMediaEventWakeLock.release();
        } catch (Throwable th) {
            if (needWakeLock) {
                this.mMediaEventWakeLock.release();
            }
            throw th;
        }
    }

    public boolean isPackRunning(String packageName) {
        ActivityManager activityManager = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        if (activityManager == null || packageName == null || activityManager.getPackageImportance(packageName) == 1000) {
            return false;
        }
        return true;
    }

    public boolean isGoogleCtsPackage(String packageName) {
        if (packageName == null || "".equals(packageName)) {
            return false;
        }
        if (!packageName.toLowerCase().contains("google") && !packageName.toLowerCase().contains(".cts") && !packageName.toLowerCase().contains(".gts")) {
            return false;
        }
        return true;
    }
}
