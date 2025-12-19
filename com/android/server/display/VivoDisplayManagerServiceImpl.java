package com.android.server.display;

import android.content.Context;
import android.os.Binder;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.IRemoteCallback;
import android.os.Parcel;
import android.os.PowerManager;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.view.SurfaceControl;
import com.android.internal.os.PerfThread;
import com.android.server.display.brightness.VivoLcmBrightnessManager;
import com.android.server.display.color.AppHdrController;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.VivoLcmConfigManager;
import com.android.server.display.common.policy.VivoColorDisplayPolicyPushManager;
import com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService;
import com.android.server.policy.DeviceStateProviderImpl;
import com.vivo.services.rms.display.RefreshRateAdjuster;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.NoSuchElementException;
import java.util.Objects;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoDisplayManagerServiceImpl implements IVivoDisplayManagerService {
    private static final String SURFACE_FLINGER = "SurfaceFlinger";
    private static final int SURFACE_FLINGER_TRANSACTION_SET_SIX_ZONE = 31016;
    static final String TAG = "VivoDisplayManagerServiceImpl";
    private static final boolean mSupportDisplayPolicyPush = LcmFeature.mSupportDisplayPolicyPush;
    private int DISPLAY_ID_SECONDARY;
    private DisplayManagerService mDisplayManagerService;
    private boolean mFpRequestDraw;
    private Handler mHandler;
    private PowerManager mPowerManager;
    private PowerManager.WakeLock mWakeLock;
    private HashMap<String, Boolean> mForceStateOnMap = new HashMap<>();
    private final Object mStateLock = new Object();
    private VivoLcmBrightnessManager mLcmBrightnessManager = null;
    private VivoLcmConfigManager mLcmConfigManager = null;
    private VivoRefreshRatePolicyService mVivoRefreshRatePolicyService = null;
    public AbsVivoPerfManager mPerfFold = null;
    private final ArrayList<ColorLock> mColorLocks = new ArrayList<>();
    private boolean mShouldSetColorMode = false;

    public VivoDisplayManagerServiceImpl(DisplayManagerService displayMgrService) {
        this.DISPLAY_ID_SECONDARY = 4096;
        if (displayMgrService == null) {
            VSlog.i(TAG, "container is " + displayMgrService);
        }
        this.mDisplayManagerService = displayMgrService;
        if (DeviceStateProviderImpl.mIsFlipPhone) {
            this.DISPLAY_ID_SECONDARY = DeviceStateProviderImpl.mFlipOuterDisplayId;
        }
    }

    public void dummy() {
    }

    public void systemReady(Context context) {
        this.mPowerManager = (PowerManager) this.mDisplayManagerService.getContext().getSystemService("power");
        this.mWakeLock = this.mPowerManager.newWakeLock(1, "VivoBaseDisplayManagerService.mWakeLock");
        HandlerThread thread = new HandlerThread("VivoBaseDisplay");
        thread.start();
        this.mHandler = thread.getThreadHandler();
        this.mLcmBrightnessManager = VivoLcmBrightnessManager.getInstance(context);
        if (this.mLcmBrightnessManager != null) {
            this.mLcmBrightnessManager.systemReady();
        }
        this.mLcmConfigManager = VivoLcmConfigManager.getInstance(context);
        if (this.mLcmConfigManager != null) {
            this.mLcmConfigManager.systemReady();
        }
        this.mVivoRefreshRatePolicyService = VivoRefreshRatePolicyService.getInstance(context);
        RefreshRateAdjuster.getInstance().initialize(this.mDisplayManagerService.getContext(), this);
        if (mSupportDisplayPolicyPush) {
            VivoColorDisplayPolicyPushManager.getInstance(context);
        }
    }

    public IBinder getDisplayToken(int displayId) {
        return this.mDisplayManagerService.getDisplayToken(displayId);
    }

    public boolean hasVirtualDisplay(String packageName, VirtualDisplayAdapter virtualDisplayAdapter) {
        long token = Binder.clearCallingIdentity();
        try {
            return hasVirtualDisplayInternal(packageName, virtualDisplayAdapter);
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private boolean hasVirtualDisplayInternal(String packageName, VirtualDisplayAdapter virtualDisplayAdapter) {
        DisplayManagerTracedLock displayManagerTracedLock = this.mDisplayManagerService.mSyncRoot;
        DisplayManagerService.boostPriorityForLockedSection();
        synchronized (displayManagerTracedLock) {
            try {
                if (virtualDisplayAdapter == null) {
                    DisplayManagerService.resetPriorityAfterLockedSection();
                    return false;
                }
                boolean zHasVirtualDisplayLocked = virtualDisplayAdapter.hasVirtualDisplayLocked(packageName);
                DisplayManagerService.resetPriorityAfterLockedSection();
                return zHasVirtualDisplayLocked;
            } catch (Throwable th) {
                DisplayManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public int modifyAssignDisplayId(boolean isDefault) {
        boolean z = !isDefault;
        return 0;
    }

    public void configureDisplayLocked(DisplayDevice device, LogicalDisplay display, SurfaceControl.Transaction transaction, int state) {
        if (this.mFpRequestDraw) {
            if (state != 1) {
                this.mFpRequestDraw = false;
            }
            display.configureDisplayLocked(transaction, device, false);
            return;
        }
        display.configureDisplayLocked(transaction, device, state == 1);
    }

    public void requestDraw(boolean requestDraw) {
        this.mFpRequestDraw = requestDraw;
        if (!requestDraw) {
            return;
        }
        DisplayManagerTracedLock displayManagerTracedLock = this.mDisplayManagerService.mSyncRoot;
        DisplayManagerService.boostPriorityForLockedSection();
        synchronized (displayManagerTracedLock) {
            try {
                this.mDisplayManagerService.scheduleTraversalLocked(false);
            } catch (Throwable th) {
                DisplayManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        DisplayManagerService.resetPriorityAfterLockedSection();
    }

    /* JADX INFO: Access modifiers changed from: private */
    final class ColorLock implements IBinder.DeathRecipient {
        public final IBinder mLock;
        public final String mPackageName;
        public String mTag;

        private ColorLock(IBinder lock, String tag, String packageName) {
            this.mLock = lock;
            this.mTag = tag;
            this.mPackageName = packageName;
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            VivoDisplayManagerServiceImpl.this.handleColorLockDeath(this);
        }
    }

    public void acquireColorLock(final IBinder lock, final String tag, final String packageName, final int uid, final int pid) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.display.VivoDisplayManagerServiceImpl$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() throws RemoteException {
                this.f$0.lambda$acquireColorLock$0(lock, tag, uid, pid, packageName);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$acquireColorLock$0(IBinder lock, String tag, int uid, int pid, String packageName) throws RemoteException {
        VSlog.d(TAG, "acquireColorLockInternal: lock = " + Objects.hashCode(lock) + ", tag= " + tag + ", uid = " + uid + ", pid = " + pid);
        int index = findColorLockIndexLocked(lock);
        if (index < 0) {
            ColorLock colorLock = new ColorLock(lock, tag, packageName);
            try {
                lock.linkToDeath(colorLock, 0);
            } catch (RemoteException ex) {
                VSlog.d(TAG, "acquireColorLock cause exception: " + ex.fillInStackTrace());
            }
            this.mColorLocks.add(colorLock);
        } else {
            VSlog.d(TAG, "acquireColorLockInternal: lock = " + Objects.hashCode(lock) + " already here");
        }
        updataColorLock();
    }

    public void releaseColorLock(final IBinder lock, final String tag, final String packageName) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.display.VivoDisplayManagerServiceImpl$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$releaseColorLock$1(lock, tag, packageName);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$releaseColorLock$1(IBinder lock, String tag, String packageName) {
        int index = findColorLockIndexLocked(lock);
        if (index < 0) {
            VSlog.d(TAG, "releaseColorLockInternal: lock = " + Objects.hashCode(lock) + " tag = " + tag + ", packageName = " + packageName + " [not found] !");
            return;
        }
        ColorLock colorLock = this.mColorLocks.get(index);
        VSlog.d(TAG, "releaseColorLockInternal: lock= " + Objects.hashCode(lock) + " [" + colorLock.mTag + "], packageName = " + packageName);
        try {
            colorLock.mLock.unlinkToDeath(colorLock, 0);
        } catch (NoSuchElementException ex) {
            VSlog.d(TAG, "releaseColorLock cause exception lock= " + Objects.hashCode(lock) + " [" + colorLock.mTag + "], packageName = " + packageName + ", exception = " + ex);
        }
        this.mColorLocks.remove(index);
        updataColorLock();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleColorLockDeath(final ColorLock colorLock) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.display.VivoDisplayManagerServiceImpl$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$handleColorLockDeath$2(colorLock);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleColorLockDeath$2(ColorLock colorLock) {
        VSlog.d(TAG, "handleColorLockDeath: lock= " + Objects.hashCode(colorLock.mLock) + " [" + colorLock.mTag + "] ");
        int index = this.mColorLocks.indexOf(colorLock);
        if (index < 0) {
            return;
        }
        colorLock.mLock.unlinkToDeath(colorLock, 0);
        this.mColorLocks.remove(index);
        updataColorLock();
    }

    private int findColorLockIndexLocked(IBinder lock) {
        int count = this.mColorLocks.size();
        for (int i = 0; i < count; i++) {
            if (this.mColorLocks.get(i).mLock == lock) {
                return i;
            }
        }
        return -1;
    }

    private void updataColorLock() {
        boolean shouldSetColorMode;
        if (!this.mColorLocks.isEmpty()) {
            VSlog.d(TAG, "shouldSetColorMode : true");
            for (int i = 0; i < this.mColorLocks.size(); i++) {
                ColorLock colorLock = this.mColorLocks.get(i);
                VSlog.d(TAG, "colorLock NO." + i + ": " + colorLock.mTag + " packagename = " + colorLock.mPackageName);
            }
            shouldSetColorMode = true;
        } else {
            VSlog.d(TAG, "shouldSetColorMode : false");
            shouldSetColorMode = false;
        }
        boolean shouldSetChanged = shouldSetColorMode != this.mShouldSetColorMode;
        if (shouldSetChanged) {
            this.mShouldSetColorMode = shouldSetColorMode;
            if (this.mShouldSetColorMode) {
                setSixZone(1);
            } else {
                setSixZone(0);
            }
        }
    }

    private static void setSixZone(int state) {
        IBinder flinger = ServiceManager.getService("SurfaceFlinger");
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeInt(state);
            try {
                try {
                    flinger.transact(SURFACE_FLINGER_TRANSACTION_SET_SIX_ZONE, data, null, 0);
                } catch (Exception ex) {
                    VSlog.e(TAG, "Failed to setSixZone transform" + ex.fillInStackTrace());
                }
            } finally {
                data.recycle();
            }
        }
    }

    public void setAppHdrStatus(int value) {
        AppHdrController appHdrController = AppHdrController.getInstance();
        if (appHdrController != null) {
            appHdrController.setAppHdrStatus(value);
        }
    }

    public boolean isSupportAppHdr() {
        AppHdrController appHdrController = AppHdrController.getInstance();
        if (appHdrController != null) {
            return appHdrController.isSupportAppHdr();
        }
        return false;
    }

    public void registerAppHdrCallBack(String packageName, IRemoteCallback callBack) {
        AppHdrController appHdrController = AppHdrController.getInstance();
        if (appHdrController != null) {
            appHdrController.registerAppHdrCallBack(packageName, callBack);
        }
    }

    public void unregisterAppHdrCallBack(String packageName, IRemoteCallback callBack) {
        AppHdrController appHdrController = AppHdrController.getInstance();
        if (appHdrController != null) {
            appHdrController.unregisterAppHdrCallBack(packageName, callBack);
        }
    }

    public void onStateChangedBoost() {
        PerfThread.getHandler().post(new Runnable() { // from class: com.android.server.display.VivoDisplayManagerServiceImpl$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onStateChangedBoost$3();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onStateChangedBoost$3() {
        if (this.mPerfFold == null) {
            this.mPerfFold = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
        }
        if (this.mPerfFold != null) {
            VSlog.i(TAG, "onStateChangedBoost for fold");
            this.mPerfFold.perfHintAsync(4253, "", 500, 1);
        }
    }
}
