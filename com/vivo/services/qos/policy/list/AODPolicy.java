package com.vivo.services.qos.policy.list;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.provider.Settings;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.util.QoSUtils;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public class AODPolicy extends BasePolicy {
    private static final long DEFAULT_SPEEDUP_TIMEOUT = 5000;
    private static final String SETTINGS_KEY_SCREEN_OFF_REMIND = "screen_off_remind";
    private boolean mAODEnable;
    private int mAODPid;
    private AppManager mAppManager;
    private boolean mHasSpeedUp;
    private int mScreenState;
    private SettingsObserver mSettingsObserver;
    private final Runnable mSpeedUpTimeout;

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        speedUpAOD(false);
    }

    public AODPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mScreenState = 2;
        this.mAODPid = -1;
        this.mSpeedUpTimeout = new Runnable() { // from class: com.vivo.services.qos.policy.list.AODPolicy$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$new$0();
            }
        };
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        if (this.mAppManager == null) {
            this.mAppManager = AppManager.getInstance();
        }
        if (this.mSettingsObserver == null) {
            this.mSettingsObserver = new SettingsObserver(this.mScheduler);
        }
        updateSettings();
        ContentResolver cr = this.mContext.getContentResolver();
        if (cr != null) {
            cr.registerContentObserver(Settings.System.getUriFor("screen_off_remind"), false, this.mSettingsObserver);
        }
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        if (this.mSettingsObserver != null) {
            ContentResolver cr = this.mContext.getContentResolver();
            if (cr != null) {
                cr.unregisterContentObserver(this.mSettingsObserver);
            }
            this.mSettingsObserver = null;
        }
        this.mAppManager = null;
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    public void notifyScreenChange(int screenState) {
        if (this.mScreenState == screenState) {
            return;
        }
        int oldState = this.mScreenState;
        this.mScreenState = screenState;
        if (!QoSUtils.SUPPORT_QOS || !this.mAODEnable) {
            return;
        }
        boolean z = true;
        if ((oldState != 2 || screenState != 1) && (oldState == 3 || screenState != 3)) {
            z = false;
        }
        boolean shouldSpeedUp = z;
        speedUpAOD(shouldSpeedUp);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSettings() {
        this.mAODEnable = Settings.System.getInt(this.mContext.getContentResolver(), "screen_off_remind", 0) == 1;
    }

    private void speedUpAOD(boolean shouldSpeedUp) {
        if (shouldSpeedUp) {
            if (!this.mHasSpeedUp) {
                ProcessInfo processInfo = this.mAppManager.getProcessInfo(1000, QoSConstants.PKG_VIVO_NIGHT_PEARL);
                this.mAODPid = processInfo != null ? processInfo.mPid : -1;
                if (this.mAODPid > 0) {
                    this.mHasSpeedUp = true;
                    scheduleSpeedUpTimeout();
                    QoSUtils.setProcessQoS(this.mAODPid, 32, true);
                    return;
                }
                return;
            }
            return;
        }
        if (this.mHasSpeedUp) {
            this.mHasSpeedUp = false;
            this.mScheduler.removeCallbacks(this.mSpeedUpTimeout);
            ProcessInfo processInfo2 = this.mAppManager.getProcessInfo(this.mAODPid);
            if (processInfo2 != null && QoSConstants.PKG_VIVO_NIGHT_PEARL.equals(processInfo2.mProcName)) {
                QoSUtils.setProcessQoS(this.mAODPid, 32, false);
            }
        }
    }

    private void scheduleSpeedUpTimeout() {
        this.mScheduler.removeCallbacks(this.mSpeedUpTimeout);
        this.mScheduler.postDelayed(this.mSpeedUpTimeout, 5000L);
    }

    private class SettingsObserver extends ContentObserver {
        public SettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            AODPolicy.this.updateSettings();
        }
    }
}
