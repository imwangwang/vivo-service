package com.android.server.pm.permission;

import android.app.ActivityManager;
import android.app.ActivityManagerInternal;
import android.app.AlarmManager;
import android.app.IActivityManager;
import android.app.IUidObserver;
import android.app.UidObserver;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManagerInternal;
import android.os.FtBuild;
import android.os.Handler;
import android.os.RemoteException;
import android.provider.DeviceConfig;
import android.util.Log;
import android.util.SparseArray;
import com.android.server.LocalServices;
import com.vivo.services.security.server.VivoPermissionService;

/* loaded from: classes.dex */
public class VivoOneTimePermissionUserManager {
    private static final boolean DEBUG = true;
    private static final long DEFAULT_KILLED_DELAY_MILLIS = 5000;
    private static final long DEFAULT_KILLED_DELAY_MILLIS_TAIER = 0;
    private static final String LOG_TAG = "VPS";
    public static final String PROPERTY_KILLED_DELAY_CONFIG_KEY = "one_time_permissions_killed_delay_millis";
    private final AlarmManager mAlarmManager;
    private final Context mContext;
    private final Handler mHandler;
    private PackageManagerInternal mPackageManagerInternal;
    private VivoPermissionService mVPS;
    private final Object mLock = new Object();
    private int mTypeId = 51;
    private int mUserId = 0;
    private final BroadcastReceiver mUninstallListener = new BroadcastReceiver() { // from class: com.android.server.pm.permission.VivoOneTimePermissionUserManager.1
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if ("android.intent.action.UID_REMOVED".equals(intent.getAction())) {
                int uid = intent.getIntExtra("android.intent.extra.UID", -1);
                PackageInactivityListener listener = (PackageInactivityListener) VivoOneTimePermissionUserManager.this.mListeners.get(uid);
                if (listener != null) {
                    VivoPermissionService.printfDebug("Removing  the inactivity listener for " + uid);
                    listener.cancel();
                    VivoOneTimePermissionUserManager.this.mListeners.remove(uid);
                }
            }
        }
    };
    private final SparseArray<PackageInactivityListener> mListeners = new SparseArray<>();
    private final IActivityManager mIActivityManager = ActivityManager.getService();
    private final ActivityManagerInternal mActivityManagerInternal = (ActivityManagerInternal) LocalServices.getService(ActivityManagerInternal.class);

    public VivoOneTimePermissionUserManager(Context context, VivoPermissionService vps) {
        this.mPackageManagerInternal = null;
        this.mVPS = null;
        this.mContext = context;
        this.mAlarmManager = (AlarmManager) context.getSystemService(AlarmManager.class);
        this.mVPS = vps;
        this.mHandler = context.getMainThreadHandler();
        this.mPackageManagerInternal = (PackageManagerInternal) LocalServices.getService(PackageManagerInternal.class);
    }

    public void startPackageOneTimeSession(String packageName, long timeoutMillis, long revokeAfterKilledDelayMillis, int typeId, int userId, int uid) {
        this.mUserId = userId;
        this.mTypeId = typeId;
        synchronized (this.mLock) {
            PackageInactivityListener listener = this.mListeners.get(uid);
            if (listener != null) {
                listener.updateSessionParameters(timeoutMillis, revokeAfterKilledDelayMillis);
            } else {
                this.mListeners.put(uid, new PackageInactivityListener(uid, packageName, timeoutMillis, revokeAfterKilledDelayMillis));
            }
        }
    }

    public void stopPackageOneTimeSession(String packageName, int uid) {
        synchronized (this.mLock) {
            PackageInactivityListener listener = this.mListeners.get(uid);
            if (listener != null) {
                this.mListeners.remove(uid);
                listener.cancel();
            }
        }
    }

    public void registerUninstallListener() {
        this.mContext.registerReceiver(this.mUninstallListener, new IntentFilter("android.intent.action.UID_REMOVED"));
    }

    /* JADX INFO: Access modifiers changed from: private */
    class PackageInactivityListener implements AlarmManager.OnAlarmListener {
        private static final int STATE_ACTIVE = 2;
        private static final int STATE_GONE = 0;
        private static final int STATE_TIMER = 1;
        private static final long TIMER_INACTIVE = -1;
        private final Object mInnerLock;
        private boolean mIsAlarmSet;
        private boolean mIsFinished;
        private final IUidObserver mObserver;
        private final String mPackageName;
        private long mRevokeAfterKilledDelay;
        private long mTimeout;
        private long mTimerStart;
        private final Object mToken;
        private final int mUid;

        private PackageInactivityListener(int uid, String packageName, long timeout, long revokeAfterkilledDelay) {
            long j;
            this.mTimerStart = -1L;
            this.mInnerLock = new Object();
            this.mToken = new Object();
            this.mObserver = new UidObserver() { // from class: com.android.server.pm.permission.VivoOneTimePermissionUserManager.PackageInactivityListener.1
                public void onUidGone(int uid2, boolean disabled) {
                    if (uid2 == PackageInactivityListener.this.mUid) {
                        PackageInactivityListener.this.updateUidState(0);
                    }
                }

                public void onUidStateChanged(int uid2, int procState, long procStateSeq, int capability) {
                    if (uid2 == PackageInactivityListener.this.mUid) {
                        if (procState > 4 && procState != 20) {
                            PackageInactivityListener.this.updateUidState(1);
                        } else {
                            PackageInactivityListener.this.updateUidState(2);
                        }
                    }
                }
            };
            VivoPermissionService.printfInfo("Start tracking " + packageName + ". uid=" + uid + " timeout=" + timeout + " killedDelay=" + revokeAfterkilledDelay);
            this.mUid = uid;
            this.mPackageName = packageName;
            this.mTimeout = timeout;
            if (revokeAfterkilledDelay == -1) {
                j = DeviceConfig.getLong("permissions", "one_time_permissions_killed_delay_millis", 5000L);
            } else {
                j = revokeAfterkilledDelay;
            }
            this.mRevokeAfterKilledDelay = j;
            try {
                VivoOneTimePermissionUserManager.this.mIActivityManager.registerUidObserver(this.mObserver, 3, 4, (String) null);
            } catch (RemoteException e) {
                Log.e(VivoOneTimePermissionUserManager.LOG_TAG, "Couldn't check uid proc state", e);
                synchronized (this.mInnerLock) {
                    onPackageInactiveLocked();
                }
            }
            updateUidState();
        }

        public void updateSessionParameters(long timeoutMillis, long revokeAfterKilledDelayMillis) {
            long j;
            synchronized (this.mInnerLock) {
                this.mTimeout = Math.min(this.mTimeout, timeoutMillis);
                long j2 = this.mRevokeAfterKilledDelay;
                if (revokeAfterKilledDelayMillis == -1) {
                    j = DeviceConfig.getLong("permissions", "one_time_permissions_killed_delay_millis", 5000L);
                } else {
                    j = revokeAfterKilledDelayMillis;
                }
                this.mRevokeAfterKilledDelay = Math.min(j2, j);
                VivoPermissionService.printfInfo("Updated params for " + this.mPackageName + ". timeout=" + this.mTimeout + " killedDelay=" + this.mRevokeAfterKilledDelay);
                updateUidState();
            }
        }

        private int getCurrentState() {
            return getStateFromProcState(VivoOneTimePermissionUserManager.this.mActivityManagerInternal.getUidProcessState(this.mUid));
        }

        private int getStateFromProcState(int procState) {
            if (procState == 20) {
                return 0;
            }
            if (procState > 4) {
                return 1;
            }
            return 2;
        }

        private void updateUidState() {
            updateUidState(getCurrentState());
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void updateUidState(int state) {
            VivoPermissionService.printfInfo("Updating state for " + this.mPackageName + " (" + this.mUid + "). state=" + state);
            synchronized (this.mInnerLock) {
                VivoOneTimePermissionUserManager.this.mHandler.removeCallbacksAndMessages(this.mToken);
                if (state == 0) {
                    if (this.mRevokeAfterKilledDelay == 0) {
                        onPackageInactiveLocked();
                        return;
                    } else {
                        VivoOneTimePermissionUserManager.this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.pm.permission.VivoOneTimePermissionUserManager$PackageInactivityListener$$ExternalSyntheticLambda0
                            @Override // java.lang.Runnable
                            public final void run() {
                                this.f$0.lambda$updateUidState$0();
                            }
                        }, this.mToken, this.mRevokeAfterKilledDelay);
                        return;
                    }
                }
                if (state == 1) {
                    if (this.mTimerStart == -1) {
                        VivoPermissionService.printfInfo("Start the timer for " + this.mPackageName + " (" + this.mUid + ").");
                        this.mTimerStart = System.currentTimeMillis();
                        setAlarmLocked();
                    }
                } else if (state == 2) {
                    this.mTimerStart = -1L;
                    cancelAlarmLocked();
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$updateUidState$0() {
            synchronized (this.mInnerLock) {
                int currentState = getCurrentState();
                if (currentState == 0) {
                    onPackageInactiveLocked();
                } else {
                    VivoPermissionService.printfInfo("No longer gone after delayed revocation. Rechecking for " + this.mPackageName + " (" + this.mUid + ").");
                    updateUidState(currentState);
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void cancel() {
            synchronized (this.mInnerLock) {
                this.mIsFinished = true;
                cancelAlarmLocked();
                try {
                    VivoOneTimePermissionUserManager.this.mIActivityManager.unregisterUidObserver(this.mObserver);
                } catch (RemoteException e) {
                    Log.e(VivoOneTimePermissionUserManager.LOG_TAG, "Unable to unregister uid observer.", e);
                }
            }
        }

        public long getKilledDelayMillis(String pkg) {
            try {
                if (!FtBuild.isOverSeas()) {
                    return DeviceConfig.getLong("permissions", "one_time_permissions_killed_delay_millis", 0L);
                }
            } catch (Exception e) {
            }
            return DeviceConfig.getLong("permissions", "one_time_permissions_killed_delay_millis", 5000L);
        }

        private void setAlarmLocked() {
            if (this.mIsAlarmSet) {
                return;
            }
            VivoPermissionService.printfDebug("Scheduling alarm for " + this.mPackageName + " (" + this.mUid + ").");
            long revokeTime = this.mTimerStart + this.mTimeout;
            if (revokeTime > System.currentTimeMillis()) {
                VivoOneTimePermissionUserManager.this.mAlarmManager.setExact(0, revokeTime, VivoOneTimePermissionUserManager.LOG_TAG, this, VivoOneTimePermissionUserManager.this.mHandler);
                this.mIsAlarmSet = true;
            } else {
                this.mIsAlarmSet = true;
                onAlarm();
            }
        }

        private void cancelAlarmLocked() {
            if (this.mIsAlarmSet) {
                VivoPermissionService.printfDebug("Canceling alarm for " + this.mPackageName + " (" + this.mUid + ").");
                VivoOneTimePermissionUserManager.this.mAlarmManager.cancel(this);
                this.mIsAlarmSet = false;
            }
        }

        private void onPackageInactiveLocked() {
            if (this.mIsFinished) {
                return;
            }
            Log.e(VivoOneTimePermissionUserManager.LOG_TAG, "onPackageInactiveLocked stack trace for " + this.mPackageName + " (" + this.mUid + ").", new RuntimeException());
            this.mIsFinished = true;
            cancelAlarmLocked();
            VivoOneTimePermissionUserManager.this.mHandler.post(new Runnable() { // from class: com.android.server.pm.permission.VivoOneTimePermissionUserManager$PackageInactivityListener$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onPackageInactiveLocked$1();
                }
            });
            try {
                VivoOneTimePermissionUserManager.this.mIActivityManager.unregisterUidObserver(this.mObserver);
            } catch (RemoteException e) {
                Log.e(VivoOneTimePermissionUserManager.LOG_TAG, "Unable to unregister uid observer.", e);
            }
            synchronized (VivoOneTimePermissionUserManager.this.mLock) {
                VivoOneTimePermissionUserManager.this.mListeners.remove(this.mUid);
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onPackageInactiveLocked$1() {
            VivoPermissionService.printfInfo("One time session expired for " + this.mPackageName + " (" + this.mUid + ").");
            VivoOneTimePermissionUserManager.this.mVPS.notifyOneTimePermissionSessionTimeout(this.mPackageName, this.mUid, VivoOneTimePermissionUserManager.this.mTypeId, VivoOneTimePermissionUserManager.this.mUserId);
        }

        @Override // android.app.AlarmManager.OnAlarmListener
        public void onAlarm() {
            VivoPermissionService.printfDebug("Alarm received for " + this.mPackageName + " (" + this.mUid + ").");
            synchronized (this.mInnerLock) {
                if (this.mIsAlarmSet) {
                    this.mIsAlarmSet = false;
                    onPackageInactiveLocked();
                }
            }
        }
    }
}
