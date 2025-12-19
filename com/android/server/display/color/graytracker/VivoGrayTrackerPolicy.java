package com.android.server.display.color.graytracker;

import android.app.KeyguardManager;
import android.app.WallpaperManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import com.android.server.display.common.callback.IVivoDisplayStateCallback;
import com.android.server.display.common.callback.PackageActivityListener;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.VivoWindowGrayState;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoGrayTrackerPolicy implements IVivoDisplayStateCallback, PackageActivityListener, VivoWindowGrayState.GrayStateRegisterChangeLinstener {
    private static final String CAMERA_APP = "com.android.camera";
    public static final byte GRAY_TRACKING_POLICY_APP_VISIBLE = 4;
    public static final byte GRAY_TRACKING_POLICY_BLACK_GRAY_WATCHER_MODE = 64;
    public static final byte GRAY_TRACKING_POLICY_ENERGY_SAVING_MODE = 32;
    public static final byte GRAY_TRACKING_POLICY_HIGHTEST = 16;
    public static final byte GRAY_TRACKING_POLICY_LOCK_IN_LVING_WALLPAPER = 8;
    public static final byte GRAY_TRACKING_POLICY_NONE = 0;
    public static final byte GRAY_TRACKING_POLICY_NO_REGISTER = 2;
    public static final byte GRAY_TRACKING_POLICY_SCREEN_OFF = 1;
    private static final byte STATE_DISPLAY0_DISPLAY1_OFF = 0;
    private static final byte STATE_DISPLAY0_ON = 1;
    private static final byte STATE_DISPLAY1_ON = 2;
    private static final String TAG = "VivoGrayTrackerPolicy";
    private static final String VIVO_SYS_LIVE_WALLPAPER_INFO = "com.vivo.livewallpaper.box.wallpaper.FlipAngle";
    private static final boolean mIsSupportPartialUpdate = LcmProperty.getBoolean(LcmProperty.DISPLAYIC_PARTIAL_UPDATE);
    private Context mContext;
    private VivoGrayTrackerManager mVivoGrayTrackerManager;
    private byte mScreenStatus = 0;
    private byte mRealtimeScreenStatus = 0;
    private byte mGrayTrackingPolicy = 0;
    private byte mGrayTrackingRealtimePolicy = 0;
    private boolean mIsSystemOk = false;
    private boolean mUseAppPolciy = false;
    private String mCurrentPkg = null;
    private BroadcastReceiver mKeyGuardReciever = new BroadcastReceiver() { // from class: com.android.server.display.color.graytracker.VivoGrayTrackerPolicy.1
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if ("android.intent.action.USER_PRESENT".equals(action)) {
                if (VivoGrayTrackerPolicy.this.mVivoGrayTrackerManager.isLogEnable()) {
                    VSlog.d(VivoGrayTrackerPolicy.TAG, "onReceive keyguard dissmiss!!");
                }
                VivoGrayTrackerPolicy.this.mVivoGrayTrackerManager.updatePolicyStatus(false, (byte) 8);
            }
        }
    };

    public VivoGrayTrackerPolicy(VivoGrayTrackerManager trackerManager, Context c) {
        this.mVivoGrayTrackerManager = null;
        this.mContext = null;
        this.mContext = c;
        this.mVivoGrayTrackerManager = trackerManager;
        initPolicy();
    }

    private void initPolicy() {
        VivoWindowGrayState.getInstance().setRegisterCallback(this);
        if (this.mVivoGrayTrackerManager.isEnergySavingMode()) {
            this.mGrayTrackingRealtimePolicy = (byte) (this.mGrayTrackingRealtimePolicy | 32);
            this.mGrayTrackingPolicy = this.mGrayTrackingRealtimePolicy;
        }
        int registerCount = VivoWindowGrayState.getInstance().getGrayTrackerListCount();
        if (registerCount == 0) {
            this.mGrayTrackingRealtimePolicy = (byte) (this.mGrayTrackingRealtimePolicy | 2);
            this.mGrayTrackingPolicy = this.mGrayTrackingRealtimePolicy;
        }
    }

    @Override // com.android.server.display.common.utils.VivoWindowGrayState.GrayStateRegisterChangeLinstener
    public void onGrayStateRegisterChanged() {
        if (hasGrayRegister()) {
            if ((this.mGrayTrackingPolicy & 2) != 0) {
                this.mVivoGrayTrackerManager.updatePolicyStatus(false, (byte) 2);
            }
        } else {
            this.mVivoGrayTrackerManager.updatePolicyStatus(true, (byte) 2);
        }
        VSlog.d(TAG, "onGrayStateRegisterChanged == " + hasGrayRegister());
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundPackageChanged(String name) {
        if (!this.mIsSystemOk) {
            this.mIsSystemOk = true;
        }
        this.mCurrentPkg = name;
        if (this.mVivoGrayTrackerManager.isLogEnable()) {
            VSlog.d(TAG, "onForegroundPackageChanged name == " + name);
        }
        if (this.mUseAppPolciy) {
            if (isStopApp(this.mCurrentPkg)) {
                this.mVivoGrayTrackerManager.updatePolicyStatus(true, (byte) 4);
            } else if ((this.mGrayTrackingPolicy & 4) == 4) {
                this.mVivoGrayTrackerManager.updatePolicyStatus(false, (byte) 4);
            }
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundActivityChanged(String name, int state) {
        if (!this.mIsSystemOk) {
            this.mIsSystemOk = true;
        }
        if (this.mVivoGrayTrackerManager.isLogEnable()) {
            VSlog.d(TAG, "onForegroundActivityChanged name == " + name + " state = " + state);
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onSplitModeChanged(boolean isSplitMode) {
        if (this.mVivoGrayTrackerManager.isLogEnable()) {
            VSlog.d(TAG, "onSplitModeChanged isSplitMode == " + isSplitMode);
        }
    }

    @Override // com.android.server.display.common.callback.IVivoDisplayStateCallback
    public void onDisplayStateChanged(int displayId, int state) {
        notifyDisplayStateChange(displayId, state);
    }

    public void notifyDisplayStateChange(int displayId, int state) {
        if (displayId == 0) {
            if (state == 2) {
                this.mRealtimeScreenStatus = (byte) (this.mRealtimeScreenStatus | 1);
            } else if (state == 1) {
                this.mRealtimeScreenStatus = (byte) (this.mRealtimeScreenStatus & (-2));
            }
        } else if (state == 2) {
            this.mRealtimeScreenStatus = (byte) (this.mRealtimeScreenStatus | 2);
        } else if (state == 1) {
            this.mRealtimeScreenStatus = (byte) (this.mRealtimeScreenStatus & (-3));
        }
        if (this.mVivoGrayTrackerManager.isLogEnable()) {
            VSlog.d(TAG, "mRealtimeScreenStatus = " + ((int) this.mRealtimeScreenStatus) + " displayId == " + displayId + " state = " + state + (state == 2 ? " ON " : " OFF"));
        }
        if (this.mScreenStatus != this.mRealtimeScreenStatus) {
            if (this.mVivoGrayTrackerManager.isLogEnable()) {
                VSlog.d(TAG, "Change screen status from: " + ((int) this.mScreenStatus) + " to => " + ((int) this.mRealtimeScreenStatus) + " displayId == " + displayId + " mIsSystemOk = " + this.mIsSystemOk);
            }
            this.mScreenStatus = this.mRealtimeScreenStatus;
            if (this.mScreenStatus == 0) {
                if (LcmFeature.mSupportBlackGrayWatcher && VivoGrayWatcherManager.getInstance() != null) {
                    VivoGrayWatcherManager.getInstance().cleanFlag(true);
                }
                this.mVivoGrayTrackerManager.updatePolicyStatus(true, (byte) 1);
                return;
            }
            this.mVivoGrayTrackerManager.updatePolicyStatus(false, (byte) 1);
            if (this.mIsSystemOk) {
                if (isKeyguardAndLivingWallpaer()) {
                    this.mVivoGrayTrackerManager.updatePolicyStatus(true, (byte) 8);
                } else {
                    this.mVivoGrayTrackerManager.updatePolicyStatus(false, (byte) 8);
                }
            }
        }
    }

    public void registerKeyGuardDissMissBroadCast() {
        IntentFilter filter = new IntentFilter("android.intent.action.USER_PRESENT");
        filter.setPriority(1000);
        this.mContext.registerReceiver(this.mKeyGuardReciever, filter, 2);
    }

    public void unRegisterKeyGuardDissMissBroadCast() {
        this.mContext.unregisterReceiver(this.mKeyGuardReciever);
    }

    public boolean isPolicyStopTracking() {
        if ((this.mGrayTrackingPolicy & 1) == 0 && (this.mGrayTrackingPolicy & 2) == 0) {
            return ((this.mGrayTrackingPolicy & 16) != 0 || isEnergySavingMode() || this.mGrayTrackingPolicy == 0) ? false : true;
        }
        return true;
    }

    public boolean isEnergySavingMode() {
        if ((this.mGrayTrackingPolicy & 32) != 0 || (this.mGrayTrackingPolicy & 64) != 0) {
            return true;
        }
        return false;
    }

    public boolean isBlackGrayWatcherMode() {
        if ((this.mGrayTrackingPolicy & 64) != 0) {
            return true;
        }
        return false;
    }

    public byte getGrayTrackingPolicy() {
        return this.mGrayTrackingPolicy;
    }

    public boolean isScreenOn(int displayId) {
        return displayId == 0 ? (this.mScreenStatus & 1) != 0 : (this.mScreenStatus & 2) != 0;
    }

    public void updateGrayTrackingPolicy(boolean bitOn, byte policy) {
        if (bitOn) {
            this.mGrayTrackingRealtimePolicy = (byte) (this.mGrayTrackingRealtimePolicy | policy);
        } else {
            this.mGrayTrackingRealtimePolicy = (byte) (this.mGrayTrackingRealtimePolicy & (~policy));
        }
        if (this.mVivoGrayTrackerManager.isLogEnable()) {
            VSlog.d(TAG, "mGrayTrackingPolicy = " + ((int) this.mGrayTrackingPolicy) + " mGrayTrackingRealtimePolicy = " + ((int) this.mGrayTrackingRealtimePolicy));
        }
        if (this.mGrayTrackingPolicy != this.mGrayTrackingRealtimePolicy) {
            VSlog.d(TAG, "update gray tracking policy from: " + ((int) this.mGrayTrackingPolicy) + " to " + ((int) this.mGrayTrackingRealtimePolicy));
            this.mGrayTrackingPolicy = this.mGrayTrackingRealtimePolicy;
            this.mVivoGrayTrackerManager.notifyPolicyChange();
        } else if (!isPolicyStopTracking() && !this.mVivoGrayTrackerManager.isGrayTrackingEnable()) {
            VSlog.d(TAG, "Notify once no policy working tell the gray tracking start!");
            this.mVivoGrayTrackerManager.notifyPolicyChange();
        }
    }

    private boolean hasGrayRegister() {
        int registerCount = VivoWindowGrayState.getInstance().getGrayTrackerListCount();
        return registerCount > 0;
    }

    private boolean isStopApp(String pkg) {
        if (!mIsSupportPartialUpdate || pkg == null) {
            return false;
        }
        if (!pkg.equals("com.android.camera") && !pkg.startsWith("com.android.camera")) {
            return false;
        }
        return true;
    }

    private boolean isKeyguardAndLivingWallpaer() {
        boolean hasLivingWallpaper = false;
        boolean isKeyGuard = false;
        WallpaperManager wap = WallpaperManager.getInstance(this.mContext);
        String wapInfo = null;
        if (wap != null) {
            if (wap.getWallpaperInfo() != null) {
                wapInfo = wap.getWallpaperInfo().getServiceName();
                if (wapInfo != null && wapInfo.equals(VIVO_SYS_LIVE_WALLPAPER_INFO)) {
                    hasLivingWallpaper = true;
                }
            } else {
                hasLivingWallpaper = false;
            }
        }
        KeyguardManager keyguardManager = (KeyguardManager) this.mContext.getSystemService(KeyguardManager.class);
        if (keyguardManager != null) {
            isKeyGuard = keyguardManager.isKeyguardLocked();
        }
        if (this.mVivoGrayTrackerManager.isLogEnable()) {
            VSlog.d(TAG, "hasLivingWallpaper == " + hasLivingWallpaper + " isKeyGuard = " + isKeyGuard + " wapInfo = " + wapInfo);
        }
        return hasLivingWallpaper && isKeyGuard;
    }

    public void dump(PrintWriter pw) {
        pw.println("");
        pw.println(" --------- VivoGrayTrackerPolicy -------- ");
        pw.println("");
        pw.println(" ---- VivoGrayTrackerPolicy mIsSystemOk : " + this.mIsSystemOk);
        pw.println("");
        pw.println(" ---- VivoGrayTrackerPolicy mCurrentPkg : " + this.mCurrentPkg);
        pw.println("");
        pw.println(" ---- VivoGrayTrackerPolicy mScreenStatus : " + ((int) this.mScreenStatus));
        pw.println("");
        pw.println(" ---- VivoGrayTrackerPolicy mRealtimeScreenStatus : " + ((int) this.mRealtimeScreenStatus));
        pw.println("");
        pw.println(" ---- VivoGrayTrackerPolicy mGrayTrackingPolicy : " + ((int) this.mGrayTrackingPolicy));
        pw.println("");
        pw.println(" ---- VivoGrayTrackerPolicy mGrayTrackingRealtimePolicy : " + ((int) this.mGrayTrackingRealtimePolicy));
        if (this.mGrayTrackingPolicy == 0) {
            pw.println("");
            pw.println(" ---- VivoGrayTrackerPolicy : No policy working");
        } else {
            pw.println("");
            if ((this.mGrayTrackingPolicy & 1) != 0) {
                pw.println(" ---- VivoGrayTrackerPolicy : Stop Gray Tracking by screen off");
            } else if ((this.mGrayTrackingPolicy & 2) != 0) {
                pw.println(" ---- VivoGrayTrackerPolicy : Stop Gray Tracking by no register");
            } else if ((this.mGrayTrackingPolicy & 4) != 0) {
                pw.println(" ---- VivoGrayTrackerPolicy : Stop Gray Tracking by APP: com.android.camera vivsible");
            } else if ((this.mGrayTrackingPolicy & 8) != 0) {
                pw.println(" ---- VivoGrayTrackerPolicy : Stop Gray Tracking by Lockscreen and Living Wappaper");
            } else if ((this.mGrayTrackingPolicy & 16) != 0) {
                pw.println(" ---- VivoGrayTrackerPolicy : Hightest policy had set");
            } else if (isEnergySavingMode()) {
                pw.println(" ---- VivoGrayTrackerPolicy : Energy saving mode is on" + (isBlackGrayWatcherMode() ? " has black gray wathcer" : ""));
            }
        }
        pw.println("");
        pw.println(" --------- VivoWindowGrayState -------- ");
        if (hasGrayRegister()) {
            pw.println("");
            pw.println(" ---- VivoWindowGrayState register count : " + VivoWindowGrayState.getInstance().getRegisterList().size());
            for (int i = 0; i < VivoWindowGrayState.getInstance().getRegisterList().size(); i++) {
                pw.println("");
                pw.println(" ---- VivoWindowGrayState register " + i + " : " + VivoWindowGrayState.getInstance().getRegisterList().get(i));
            }
            return;
        }
        pw.println("");
        pw.println(" ---- VivoWindowGrayState : No register!");
    }
}
