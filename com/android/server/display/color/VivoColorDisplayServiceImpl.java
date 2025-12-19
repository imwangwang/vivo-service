package com.android.server.display.color;

import android.content.Context;
import android.content.Intent;
import android.content.pm.UserInfo;
import android.os.Binder;
import android.os.FtBuild;
import android.os.IBinder;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.os.UserManager;
import com.android.server.display.brightness.dc.VivoLcmDcManager;
import com.android.server.display.color.colormanager.VivoAutoColorTempController;
import com.android.server.display.color.colormanager.VivoColorManagerService;
import com.android.server.display.color.displayenhance.VivoDisplayEnhanceManagerService;
import com.android.server.display.color.dither.VivoDitherManager;
import com.android.server.display.color.graytracker.VivoGrayTrackerManager;
import com.android.server.display.color.graytracker.VivoGrayWatcherManager;
import com.android.server.display.common.callback.IDemoStateCallback;
import com.android.server.display.common.callback.IPowerStateCallback;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.utils.VivoDemoState;
import com.android.server.display.common.utils.VivoPowerState;
import com.android.server.display.common.utils.VivoWindowGrayState;
import com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoColorDisplayServiceImpl implements IVivoColorDisplayService, IPowerStateCallback, IDemoStateCallback {
    static final String TAG = "VivoColorDisplayServiceImpl";
    private VivoAutoColorTempController mAutoColorTempController;
    private final Context mContext;
    private VivoLcmDcManager mDcManager;
    private ExynosDisplaySolutionManagerService mExynosDisplay;
    private final UserManager mUserManager;
    public VivoColorManagerService mVivoColorManagerService;
    private VivoDisplayEnhanceManagerService mVivoDisplayEnhanceService;

    public VivoColorDisplayServiceImpl(ColorDisplayService colorDisplayService, Context context) {
        this.mVivoColorManagerService = null;
        this.mVivoDisplayEnhanceService = null;
        this.mExynosDisplay = null;
        this.mDcManager = null;
        this.mAutoColorTempController = null;
        this.mContext = context;
        this.mVivoColorManagerService = VivoColorManagerService.getInstance(colorDisplayService, context);
        this.mVivoDisplayEnhanceService = VivoDisplayEnhanceManagerService.getInstance(this.mVivoColorManagerService, context);
        if (FtBuild.isSamsungPlatform()) {
            this.mExynosDisplay = new ExynosDisplaySolutionManagerService(context);
        }
        VivoPowerState.getInstance(context);
        VivoPowerState.registerPowerListener(this);
        VivoDemoState vivoDemoState = VivoDemoState.getInstance(context);
        if (vivoDemoState != null && vivoDemoState.isDemoEnable()) {
            VivoDemoState.registerDemoListener(this);
        }
        this.mDcManager = VivoLcmDcManager.getInstance(this.mVivoColorManagerService, colorDisplayService, context);
        if (LcmFeature.SUPPORT_AUTO_EYE_CCT.booleanValue()) {
            this.mAutoColorTempController = VivoAutoColorTempController.getInstance(colorDisplayService, context);
        }
        this.mUserManager = (UserManager) this.mContext.getSystemService("user");
    }

    @Override // com.android.server.display.common.callback.IDemoStateCallback
    public void onDemoVideoReset() {
        VSlog.d(TAG, "onDemoVideoReset");
        this.mVivoColorManagerService.onDemoVideoReset();
    }

    @Override // com.android.server.display.common.callback.IDemoStateCallback
    public void onColorManageReset(int flag) {
        VSlog.d(TAG, "onColorManageReset flag = " + flag);
        this.mVivoColorManagerService.onColorManageReset(flag);
    }

    @Override // com.android.server.display.common.callback.IPowerStateCallback
    public void onPowerOn() {
    }

    @Override // com.android.server.display.common.callback.IPowerStateCallback
    public void onPowerOff() {
    }

    @Override // com.android.server.display.common.callback.IPowerStateCallback
    public void onScreenStatusChanged(Context context, Intent intent) throws IOException {
        this.mVivoDisplayEnhanceService.onScreenStatusChanged(context, intent);
        if (this.mExynosDisplay != null) {
            this.mExynosDisplay.onScreenStatusChanged(context, intent);
        }
        if (this.mVivoColorManagerService != null) {
            this.mVivoColorManagerService.onScreenStatusChanged(context, intent);
        }
    }

    private void registerBinderService(String name, IBinder service) {
        if (service != null) {
            try {
                ServiceManager.addService(name, service);
                VSlog.d(TAG, "register " + name + " service ok");
            } catch (Throwable e) {
                VSlog.e(TAG, "Failure add " + name + " service:" + e);
            }
        }
    }

    private void onBootGrayTracker(int phase) {
        if (phase >= 1000) {
            VivoWindowGrayState grayState = VivoWindowGrayState.getInstance();
            if (grayState != null) {
                grayState.setBootCompleted(this.mContext, true);
            }
            if (LcmFeature.mSupportDitherTracker) {
                VivoDitherManager.getInstance(this.mContext);
            }
            if (LcmFeature.mSupportBlackGrayWatcher) {
                VivoGrayWatcherManager.getInstance(this.mContext);
            }
        }
    }

    public void onBootPhase(int phase) {
        if (phase == 500) {
            registerBinderService(VivoColorManagerService.serviceName, this.mVivoColorManagerService);
            VivoDisplayEnhanceManagerService.BinderService binderService = this.mVivoDisplayEnhanceService.mBinderService;
            registerBinderService(VivoDisplayEnhanceManagerService.BinderService.serviceName, this.mVivoDisplayEnhanceService.mBinderService);
            if (FtBuild.isSamsungPlatform()) {
                registerBinderService(ExynosDisplaySolutionManagerService.serviceName, this.mExynosDisplay);
            }
        }
        onBootGrayTracker(phase);
    }

    public void setUp(int userHandle) {
        this.mVivoColorManagerService.setUp(userHandle);
        this.mVivoDisplayEnhanceService.setUp(userHandle);
        if (this.mDcManager != null) {
            this.mDcManager.setUp(userHandle);
        }
        if (this.mAutoColorTempController != null) {
            this.mAutoColorTempController.onSetUser(userHandle);
            this.mAutoColorTempController.setUp(this.mContext, false);
        }
    }

    public void tearDown() {
        this.mVivoColorManagerService.tearDown();
        this.mVivoDisplayEnhanceService.tearDown();
        if (this.mDcManager != null) {
            this.mDcManager.tearDown();
        }
        if (this.mAutoColorTempController != null) {
            this.mAutoColorTempController.tearDown();
        }
    }

    public void onStartUser(int userHandle, DisplayTransformManager dtm) {
        VSlog.d(TAG, "onStartUser: userHandle=" + userHandle);
        UserInfo userInfo = this.mUserManager.getUserInfo(userHandle);
        if (userInfo.isProfile()) {
            VSlog.d(TAG, "onStartUser: isProfile " + userHandle);
            return;
        }
        this.mVivoColorManagerService.onStartUser(userHandle, dtm);
        this.mVivoDisplayEnhanceService.onStartUser(userHandle);
        if (this.mDcManager != null) {
            this.mDcManager.onStartUser(userHandle);
        }
        if (this.mAutoColorTempController != null) {
            this.mAutoColorTempController.onStartUser(userHandle);
        }
    }

    public TintController getLightTintController(int level) {
        if (this.mDcManager != null) {
            return this.mDcManager.getLightTintController(level);
        }
        VSlog.e(TAG, "getLightTintController: mDcManager is null");
        return null;
    }

    public boolean onInversionChanged() {
        boolean result = false;
        if (this.mDcManager != null) {
            result = this.mDcManager.onInversionChanged();
        }
        if (this.mAutoColorTempController != null) {
            this.mAutoColorTempController.onInversionChanged();
        }
        return result;
    }

    public void dump(PrintWriter pw) {
        long token = Binder.clearCallingIdentity();
        try {
            dumpInternal(pw);
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (isAllowDump()) {
            long token = Binder.clearCallingIdentity();
            try {
                if (args.length >= 1) {
                    VivoGrayTrackerManager grayTrackerManager = VivoGrayTrackerManager.getInstance();
                    if (grayTrackerManager != null) {
                        if ("--graytracker".equals(args[0])) {
                            grayTrackerManager.dumpGrayTracker(pw);
                        } else if ("--dither".equals(args[0])) {
                            grayTrackerManager.dumpDither(pw);
                        } else if ("--gtdall".equals(args[0])) {
                            grayTrackerManager.dumpAll(pw);
                        }
                    }
                    if (VivoRefreshRatePolicyService.getExistInstance() != null && "--ltpo_rrp_status".equals(args[0])) {
                        VivoRefreshRatePolicyService.getExistInstance().dump(pw);
                    }
                }
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }
    }

    public int handleShellCommand(FileDescriptor in, FileDescriptor out, FileDescriptor err, String[] args) {
        if (this.mDcManager == null) {
            return -1;
        }
        int result = this.mDcManager.handleShellCommand(in, out, err, args);
        return result;
    }

    private boolean isAllowDump() {
        return SystemProperties.getBoolean("persist.vivo.color.display.allow_dump", false);
    }

    private void dumpInternal(PrintWriter pw) {
        pw.println("********************* VIVO COLOR DISPLAY SERVICE *********************");
        if (this.mDcManager != null) {
            this.mDcManager.dump(pw);
        }
    }

    public TintController getAutoColorTempTintController() {
        return this.mAutoColorTempController;
    }

    public boolean setColorMode(int colorMode) {
        return this.mVivoColorManagerService.setColorMode(colorMode, 0);
    }

    public int getColorMode() {
        return this.mVivoColorManagerService.getColorMode();
    }

    public void setNightDisplayColorMatrix(int cct) {
        this.mVivoColorManagerService.setNightDisplayColorMatrix(cct);
    }

    public float[] getNightDisplayColorMatrix() {
        return this.mVivoColorManagerService.getNightDisplayColorMatrix();
    }

    public int getColorTemperature() {
        return this.mVivoColorManagerService.getNightDisplayColorTemperature();
    }

    public boolean setColorTemperature(int temperature) {
        return this.mVivoColorManagerService.setColorTemperature(temperature);
    }

    public void setNightDisplayNotificationEnable(Boolean enable) {
        this.mVivoColorManagerService.setNightDisplayNotificationEnable(enable);
    }

    public boolean updateActivatedForAutoMode(Boolean activated) {
        return this.mVivoColorManagerService.updateActivatedForAutoMode(activated);
    }

    public boolean setNightDisplayActivated(Boolean activated) {
        return this.mVivoColorManagerService.setNightDisplayActivated(activated);
    }

    public boolean isNightDisplayActivated() {
        return this.mVivoColorManagerService.isNightDisplayActivated();
    }

    public float getReduceBrightFactor(int level) {
        return this.mVivoColorManagerService.getReduceBrightFactor(level);
    }
}
